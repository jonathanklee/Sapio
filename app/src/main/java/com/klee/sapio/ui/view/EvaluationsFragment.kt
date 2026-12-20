package com.klee.sapio.ui.view

import android.app.NotificationManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore.Images.Media
import android.util.Log
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import androidx.core.view.ViewCompat
import androidx.core.view.doOnPreDraw
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.withResumed
import androidx.lifecycle.withStarted
import com.bumptech.glide.Glide
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.target.Target
import com.bumptech.glide.request.transition.Transition
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.ChipGroup
import com.klee.sapio.R
import com.klee.sapio.databinding.FragmentEvaluationsBinding
import com.klee.sapio.domain.AppSettings
import com.klee.sapio.domain.model.EvaluationHistory
import com.klee.sapio.ui.model.OperatingSystemLabel
import com.klee.sapio.ui.model.Rating
import com.klee.sapio.ui.model.SharedEvaluation
import com.klee.sapio.ui.model.absoluteDate
import com.klee.sapio.ui.model.relativeDate
import com.klee.sapio.ui.state.AppEvaluationsUiState
import com.klee.sapio.ui.viewmodel.AppEvaluationsViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.IOException
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import androidx.compose.ui.graphics.Color as ComposeColor

@AndroidEntryPoint
class EvaluationsFragment : Fragment() {

    @Inject
    lateinit var settings: AppSettings

    private var _binding: FragmentEvaluationsBinding? = null
    private val mBinding get() = _binding!!
    private val mViewModel by activityViewModels<AppEvaluationsViewModel>()

    private lateinit var shareLauncher: ActivityResultLauncher<Intent>

    private var shareImage: Uri? = null
    private var iconReady = false
    private lateinit var mLoadingIndicator: DelayedRefreshIndicator
    private var mSlowLoadingJob: Job? = null

    companion object {
        const val TAG = "EvaluationsFragment"
        const val COMPRESSION_QUALITY = 100
        const val SCREENSHOT_WIDTH_DP = 200
        const val SCREENSHOT_HEIGHT_DP = 115
        private const val ARG_PACKAGE_NAME = "packageName"
        private const val ARG_APP_NAME = "appName"
        private const val ARG_SHARE_IMMEDIATELY = "shareImmediately"
        private const val ARG_NOTIFICATION_ID = "notificationId"
        private const val BROKEN_FEATURE_TEXT_SIZE_SP = 10f
        private const val LOADING_TRANSITION_TIMEOUT_MS = 500L

        fun newInstance(
            packageName: String,
            appName: String,
            shareImmediately: Boolean = false,
            notificationId: Int = -1
        ) = EvaluationsFragment().apply {
            arguments = Bundle().apply {
                putString(ARG_PACKAGE_NAME, packageName)
                putString(ARG_APP_NAME, appName)
                putBoolean(ARG_SHARE_IMMEDIATELY, shareImmediately)
                putInt(ARG_NOTIFICATION_ID, notificationId)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        shareLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            shareImage?.let { requireContext().contentResolver.delete(it, null, null) }
            shareImage = null
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentEvaluationsBinding.inflate(inflater, container, false)
        return mBinding.root
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        ViewCompat.setTransitionName(view, SharedCard.EVALUATIONS_SCREEN)
        postponeEnterTransition()

        val packageName = arguments?.getString(ARG_PACKAGE_NAME).orEmpty()
        val appName = arguments?.getString(ARG_APP_NAME).orEmpty()
        val shareImmediately = arguments?.getBoolean(ARG_SHARE_IMMEDIATELY) ?: false
        val notificationId = arguments?.getInt(ARG_NOTIFICATION_ID) ?: -1

        mBinding.packageName.text = packageName
        mBinding.applicationName.text = appName

        mBinding.shareButton.setOnClickListener {
            startTakingScreenshot(appName, packageName)
        }

        mBinding.evaluateButton.setOnClickListener {
            (requireActivity() as MainActivity).navigateToEvaluate(packageName, appName)
        }

        mBinding.loadingIndicator.isEnabled = false
        mBinding.loadingIndicator.useThemeColors()
        mLoadingIndicator = DelayedRefreshIndicator(mBinding.loadingIndicator)
        hideCard()
        showPageWhenLoadingIsSlow()

        if (shareImmediately) {
            if (notificationId != -1) {
                val notificationManager =
                    requireContext().getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                notificationManager.cancel(notificationId)
            }
            onElementsLoaded {
                startTakingScreenshot(appName, packageName)
            }
        }

        onElementsLoaded {
            mSlowLoadingJob?.cancel()
            showCard()
            startTransitionWhenDrawn()
        }

        observeEvaluations()
    }

    private fun hideCard() {
        mBinding.card.visibility = View.INVISIBLE
        mBinding.actionBar.visibility = View.INVISIBLE
    }

    private fun showPageWhenLoadingIsSlow() {
        mSlowLoadingJob = viewLifecycleOwner.lifecycleScope.launch {
            delay(LOADING_TRANSITION_TIMEOUT_MS)
            startPostponedEnterTransition()
            viewLifecycleOwner.withResumed { showSavedEvaluationsOrLoadingIndicator() }
        }
    }

    private fun showSavedEvaluationsOrLoadingIndicator() {
        val state = mViewModel.uiState.value
        if (state.hasSavedEvaluations && !state.isFullyLoaded) {
            showSavedEvaluations(state)
            return
        }

        mLoadingIndicator.showNow()
    }

    private fun showSavedEvaluations(state: AppEvaluationsUiState) {
        renderEvaluations(state)
        renderIcon(state.iconUrl.orEmpty(), needsCount = false)
        showCard()
    }

    private fun showCard() {
        mLoadingIndicator.render(isLoading = false, isRefreshing = false)
        mBinding.card.visibility = View.VISIBLE
        mBinding.actionBar.visibility = View.VISIBLE
    }

    private fun startTransitionWhenDrawn() {
        mBinding.root.doOnPreDraw {
            startPostponedEnterTransition()
        }
    }

    private fun onElementsLoaded(callback: () -> Unit) {
        viewLifecycleOwner.lifecycleScope.launch {
            mViewModel.uiState.first { it.isFullyLoaded }
            viewLifecycleOwner.withStarted { callback() }
        }
    }

    private fun observeEvaluations() {
        mViewModel.uiState.collectWhenStarted(viewLifecycleOwner) { state ->
            if (state.isFullyLoaded) {
                renderEvaluations(state)
            }

            if (state.evaluationsLoaded && !iconReady) {
                iconReady = true
                renderIcon(state.iconUrl.orEmpty(), needsCount = !state.isFullyLoaded)
            }
        }
    }

    private fun renderEvaluations(state: AppEvaluationsUiState) {
        val unsafeEnabled = settings.isUnsafeConfigurationEnabled()
        val showMicrogUser = state.microgUser != null
        val showMicrogRoot = unsafeEnabled && state.microgRoot != null
        val showBareAospUser = state.bareAospUser != null
        val showBareAospRoot = unsafeEnabled && state.bareAospRoot != null

        mBinding.microgSecureBadge.isVisible = unsafeEnabled
        mBinding.bareAospSecureBadge.isVisible = unsafeEnabled
        mBinding.microgCard.isVisible = showMicrogUser || showMicrogRoot
        mBinding.bareAospCard.isVisible = showBareAospUser || showBareAospRoot

        renderCellPair(mBinding.microgUserCell, mBinding.microgRootCell, showMicrogUser, showMicrogRoot)
        renderCellPair(mBinding.bareAospUserCell, mBinding.bareAospRootCell, showBareAospUser, showBareAospRoot)
        renderChips(state)
        renderHistories(
            state,
            microgSharesRow = showMicrogUser && showMicrogRoot,
            bareAospSharesRow = showBareAospUser && showBareAospRoot
        )

        mBinding.shareButton.isVisible = showMicrogUser || showBareAospUser
        mBinding.evaluateButton.isVisible = state.canEvaluate
    }

    private fun renderCellPair(
        userCell: MaterialCardView,
        rootCell: MaterialCardView,
        showUser: Boolean,
        showRoot: Boolean
    ) {
        userCell.isVisible = showUser
        rootCell.isVisible = showRoot
        adjustChipMargins(userCell, rootCell, showUser, showRoot)
    }

    private fun renderChips(state: AppEvaluationsUiState) {
        renderChip(
            EvaluationCellViews(
                mBinding.microgUser,
                mBinding.microgUserRating,
                mBinding.microgUserVersion,
                mBinding.microgUserDate,
                mBinding.microgUserBrokenFeatures
            ),
            state.microgUser?.current
        )
        renderChip(
            EvaluationCellViews(
                mBinding.bareAospUser,
                mBinding.bareAospUserRating,
                mBinding.bareAospUserVersion,
                mBinding.bareAospUserDate,
                mBinding.bareAospUserBrokenFeatures
            ),
            state.bareAospUser?.current
        )
        renderChip(
            EvaluationCellViews(
                mBinding.microgRoot,
                mBinding.microgRootRating,
                mBinding.microgRootVersion,
                mBinding.microgRootDate,
                mBinding.microgRootBrokenFeatures
            ),
            state.microgRoot?.current
        )
        renderChip(
            EvaluationCellViews(
                mBinding.bareAospRoot,
                mBinding.bareAospRootRating,
                mBinding.bareAospRootVersion,
                mBinding.bareAospRootDate,
                mBinding.bareAospRootBrokenFeatures
            ),
            state.bareAospRoot?.current
        )
    }

    private fun renderHistories(state: AppEvaluationsUiState, microgSharesRow: Boolean, bareAospSharesRow: Boolean) {
        renderHistory(
            mBinding.microgUserCell,
            mBinding.microgUserHistoryInline,
            mBinding.microgUserHistory,
            state.microgUser,
            sharesRow = microgSharesRow
        )
        renderHistory(
            mBinding.bareAospUserCell,
            mBinding.bareAospUserHistoryInline,
            mBinding.bareAospUserHistory,
            state.bareAospUser,
            sharesRow = bareAospSharesRow
        )
        renderHistory(
            mBinding.microgRootCell,
            mBinding.microgRootHistoryInline,
            mBinding.microgRootHistory,
            state.microgRoot,
            sharesRow = microgSharesRow
        )
        renderHistory(
            mBinding.bareAospRootCell,
            mBinding.bareAospRootHistoryInline,
            mBinding.bareAospRootHistory,
            state.bareAospRoot,
            sharesRow = bareAospSharesRow
        )
    }

    private fun renderIcon(iconUrl: String, needsCount: Boolean) {
        if (iconUrl.isEmpty()) {
            notifyIconDisplayed(needsCount)
            return
        }

        Glide.with(requireContext().applicationContext)
            .load(iconUrl)
            .listener(object : RequestListener<Drawable> {
                override fun onResourceReady(
                    resource: Drawable,
                    model: Any,
                    target: Target<Drawable>?,
                    dataSource: DataSource,
                    isFirstResource: Boolean
                ): Boolean {
                    notifyIconDisplayed(needsCount)
                    return false
                }

                override fun onLoadFailed(
                    e: GlideException?,
                    model: Any?,
                    target: Target<Drawable>,
                    isFirstResource: Boolean
                ): Boolean {
                    notifyIconDisplayed(needsCount)
                    return false
                }
            })
            .into(mBinding.image)
    }

    private fun notifyIconDisplayed(needsCount: Boolean) {
        if (needsCount) {
            mViewModel.onIconDisplayed()
        }
    }

    private fun adjustChipMargins(
        userCell: MaterialCardView,
        rootCell: MaterialCardView,
        showUser: Boolean,
        showRoot: Boolean
    ) {
        val gap = resources.getDimensionPixelSize(R.dimen.chip_gap)
        val bothVisible = showUser && showRoot

        (userCell.layoutParams as? android.widget.LinearLayout.LayoutParams)?.let { params ->
            params.marginEnd = if (bothVisible) gap else 0
            userCell.layoutParams = params
        }
        (rootCell.layoutParams as? android.widget.LinearLayout.LayoutParams)?.let { params ->
            params.marginStart = if (bothVisible) gap else 0
            rootCell.layoutParams = params
        }
    }

    private fun renderChip(views: EvaluationCellViews, evaluation: com.klee.sapio.domain.model.Evaluation?) {
        if (evaluation != null) {
            views.icon.setImageResource(Rating.create(evaluation.rating).drawable)
            views.icon.isVisible = true
            views.rating.text = getRatingShortLabel(evaluation.rating)

            if (evaluation.versionName != null) {
                views.version.visibility = View.VISIBLE
                views.version.text = "v${evaluation.versionName}"
            } else {
                views.version.visibility = View.GONE
            }

            views.date.text = relativeDate(evaluation.updatedAt, resources)
            renderBrokenFeatures(views.brokenFeatures, evaluation)
        } else {
            views.icon.isVisible = false
            views.rating.text = "–"
            views.version.visibility = View.GONE
            views.date.text = ""
            (views.brokenFeatures.parent as? ViewGroup)?.isVisible = false
        }
    }

    private fun renderHistory(
        cell: MaterialCardView,
        inlineChart: ComposeView,
        stackedChart: ComposeView,
        history: EvaluationHistory?,
        sharesRow: Boolean
    ) {
        renderHistoryChart(inlineChart, history.takeUnless { sharesRow })
        renderHistoryChart(stackedChart, history.takeIf { sharesRow })
        openHistoryOnTap(cell, history)
    }

    private fun openHistoryOnTap(cell: MaterialCardView, history: EvaluationHistory?) {
        if (history == null) {
            cell.setOnClickListener(null)
            cell.isClickable = false
            return
        }

        cell.setOnClickListener { showHistorySheet(history) }
    }

    private fun renderHistoryChart(chartView: ComposeView, history: EvaluationHistory?) {
        if (history == null || !history.hasTrend) {
            chartView.isVisible = false
            chartView.disposeComposition()
            return
        }

        chartView.isVisible = true
        chartView.setContent {
            EvaluationHistoryChart(history.evaluations.map { it.rating }, Modifier.fillMaxSize())
        }
    }

    private fun showHistorySheet(history: EvaluationHistory) {
        val rows = history.evaluations.reversed().map { evaluation ->
            EvaluationHistoryRow(
                rating = evaluation.rating,
                label = getRatingShortLabel(evaluation.rating),
                version = evaluation.versionName,
                date = absoluteDate(evaluation.updatedAt),
                operatingSystem = evaluation.operatingSystem?.let { OperatingSystemLabel.format(it) },
                brokenFeatures = brokenFeatureLabels(evaluation)
            )
        }

        val content = ComposeView(requireContext()).apply {
            setContent {
                EvaluationHistorySheet(
                    title = getString(R.string.history_title),
                    rows = rows,
                    textColor = themeColor(android.R.attr.textColorPrimary),
                    secondaryTextColor = themeColor(android.R.attr.textColorSecondary)
                )
            }
        }

        BottomSheetDialog(requireContext()).apply {
            setContentView(content)
            show()
        }
    }

    private fun themeColor(attribute: Int): ComposeColor {
        val value = TypedValue()
        requireContext().theme.resolveAttribute(attribute, value, true)

        return ComposeColor(ContextCompat.getColor(requireContext(), value.resourceId))
    }

    private fun brokenFeatureLabels(evaluation: com.klee.sapio.domain.model.Evaluation): List<String> {
        if (evaluation.rating != Rating.AVERAGE) {
            return emptyList()
        }

        return evaluation.brokenFeatures.orEmpty().mapNotNull { brokenFeatureLabelForKey(it) }
    }

    private fun renderBrokenFeatures(
        chipGroup: ChipGroup,
        evaluation: com.klee.sapio.domain.model.Evaluation
    ) {
        val container = chipGroup.parent as? ViewGroup
        val features = evaluation.brokenFeatures

        if (evaluation.rating != Rating.AVERAGE || features.isNullOrEmpty()) {
            container?.isVisible = false
            return
        }

        chipGroup.removeAllViews()
        features.forEach { key ->
            val label = brokenFeatureLabelForKey(key) ?: return@forEach
            val pill = TextView(requireContext()).apply {
                text = label
                textSize = BROKEN_FEATURE_TEXT_SIZE_SP
                setTextColor(ContextCompat.getColor(requireContext(), R.color.white))
                background = ContextCompat.getDrawable(requireContext(), R.drawable.bg_label_rounded)
                backgroundTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(requireContext(), R.color.red_600)
                )
                val h = resources.getDimensionPixelSize(R.dimen.chip_horizontal_padding)
                val v = resources.getDimensionPixelSize(R.dimen.chip_vertical_padding)
                setPadding(h, v, h, v)
            }
            chipGroup.addView(pill)
        }
        container?.isVisible = true
    }

    private fun brokenFeatureLabelForKey(key: String): String? = when (key) {
        "notifications" -> getString(R.string.broken_feature_notifications)
        "in_app_purchase" -> getString(R.string.broken_feature_in_app_purchase)
        "login" -> getString(R.string.broken_feature_login)
        "maps" -> getString(R.string.broken_feature_maps)
        "location" -> getString(R.string.broken_feature_location)
        "payments" -> getString(R.string.broken_feature_payments)
        "cast" -> getString(R.string.broken_feature_cast)
        "augmented_reality" -> getString(R.string.broken_feature_augmented_reality)
        "google_account_required" -> getString(R.string.broken_feature_google_account_required)
        else -> null
    }

    private fun getRatingShortLabel(rating: Int): String {
        return when (rating) {
            Rating.GOOD -> getString(R.string.good_short)
            Rating.AVERAGE -> getString(R.string.average_short)
            Rating.BAD -> getString(R.string.bad_short)
            else -> ""
        }
    }

    private fun startTakingScreenshot(appName: String, packageName: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            val state = mViewModel.uiState.value
            val icon = saveImageToFile(
                requireContext(),
                state.iconUrl.orEmpty()
            )
            val sharedEvaluation = SharedEvaluation(
                appName,
                packageName,
                icon,
                state.microgUser?.current?.rating ?: 0,
                state.bareAospUser?.current?.rating ?: 0,
                state.microgUser?.current?.brokenFeatures,
                state.bareAospUser?.current?.brokenFeatures,
            )
            share(takeScreenshot(sharedEvaluation), sharedEvaluation)
        }
    }

    private fun takeScreenshot(sharedEvaluation: SharedEvaluation): Bitmap {
        return composeToBitmap(requireContext(), SCREENSHOT_WIDTH_DP, SCREENSHOT_HEIGHT_DP) {
            ShareScreenshot(sharedEvaluation)
        }
    }

    private suspend fun saveImageToFile(
        context: Context,
        url: String
    ): Bitmap = suspendCancellableCoroutine { continuation ->
        val target = object : CustomTarget<Bitmap>() {
            override fun onResourceReady(
                resource: Bitmap,
                transition: Transition<in Bitmap>?
            ) {
                continuation.resume(resource)
            }

            override fun onLoadCleared(placeholder: Drawable?) {
                continuation.resumeWithException(Exception("Failed to load image"))
            }
        }

        Glide.with(requireContext().applicationContext)
            .asBitmap()
            .load(url)
            .into(target)

        continuation.invokeOnCancellation {
            Glide.with(context).clear(target)
        }
    }

    private fun composeToBitmap(
        context: Context,
        widthDp: Int,
        heightDp: Int,
        scaleFactor: Float = 3f,
        composable: @Composable () -> Unit,
    ): Bitmap {
        val displayMetrics = context.resources.displayMetrics
        val scaledDensity = displayMetrics.density * scaleFactor
        val widthPx = (widthDp * scaledDensity).toInt()
        val heightPx = (heightDp * scaledDensity).toInt()

        val composeView = ComposeView(context).apply {
            setLayerType(View.LAYER_TYPE_SOFTWARE, null)
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(scaledDensity)) {
                    composable()
                }
            }
            layoutParams = ViewGroup.LayoutParams(widthPx, heightPx)
        }

        mBinding.bitmapContainer.addView(composeView)

        composeView.measure(
            View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(heightPx, View.MeasureSpec.EXACTLY)
        )
        composeView.layout(0, 0, composeView.measuredWidth, composeView.measuredHeight)

        val bitmap = createBitmap(widthPx, heightPx)
        val canvas = Canvas(bitmap)
        composeView.draw(canvas)

        mBinding.bitmapContainer.removeView(composeView)

        return bitmap
    }

    private fun share(bitmap: Bitmap, sharedEvaluation: SharedEvaluation) {
        val contentValues = ContentValues().apply {
            put(Media.DISPLAY_NAME, "screenshot_${System.currentTimeMillis()}")
            put(Media.DESCRIPTION, getString(R.string.share_android_compatibility, sharedEvaluation.name))
            put(Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(
                    Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_PICTURES}/${Environment.DIRECTORY_SCREENSHOTS}"
                )
            }
        }

        shareImage =
            requireContext().contentResolver.insert(Media.EXTERNAL_CONTENT_URI, contentValues)
                ?: return

        try {
            requireContext().contentResolver.openOutputStream(shareImage!!)?.use { outputStream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, COMPRESSION_QUALITY, outputStream)
            }
        } catch (exception: IOException) {
            Log.e(TAG, "Failed to share matrix", exception)
        }

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_STREAM, shareImage)
            putExtra(Intent.EXTRA_TEXT, buildShareText(sharedEvaluation))
        }

        shareLauncher.launch(Intent.createChooser(shareIntent, "Share"))
    }

    private fun buildShareText(sharedEvaluation: SharedEvaluation): String {
        val header = getString(
            R.string.share_compatibility_report,
            sharedEvaluation.name
        )
        val ratingParts = buildList {
            if (isKnownRating(sharedEvaluation.ratingMicrog)) {
                add(
                    formatRatingPart(
                        R.string.microg_label,
                        sharedEvaluation.ratingMicrog,
                        sharedEvaluation.brokenFeaturesMicrog
                    )
                )
            }
            if (isKnownRating(sharedEvaluation.ratingBareAOSP)) {
                add(
                    formatRatingPart(
                        R.string.bare_aosp_label,
                        sharedEvaluation.ratingBareAOSP,
                        sharedEvaluation.brokenFeaturesBareAOSP
                    )
                )
            }
        }
        val ratingSuffix = if (ratingParts.isNotEmpty()) ": ${ratingParts.joinToString(", ")}" else ""
        return "$header$ratingSuffix\n\n${getString(
            R.string.website_url
        )}/app/${sharedEvaluation.packageName} #degoogle #privacy #android #sapio"
    }

    private fun formatRatingPart(labelRes: Int, rating: Int, brokenFeatures: List<String>?): String {
        val base = "${getString(labelRes)} ${ratingToSymbol(rating)}"
        val brokenSuffix = brokenFeaturesSuffix(rating, brokenFeatures)
        return if (brokenSuffix != null) "$base $brokenSuffix" else base
    }

    private fun brokenFeaturesSuffix(rating: Int, brokenFeatures: List<String>?): String? {
        if (rating != Rating.AVERAGE || brokenFeatures.isNullOrEmpty()) {
            return null
        }
        val labels = brokenFeatures.mapNotNull { brokenFeatureLabelForKey(it) }
        if (labels.isEmpty()) {
            return null
        }
        return "(${getString(R.string.feature_negation)} ${labels.joinToString(", ")})"
    }

    private fun ratingToSymbol(rating: Int): String {
        return when (rating) {
            Rating.GOOD -> "✓"
            Rating.AVERAGE -> "~"
            Rating.BAD -> "✗"
            else -> "?"
        }
    }

    private fun isKnownRating(rating: Int): Boolean {
        return rating == Rating.GOOD || rating == Rating.AVERAGE || rating == Rating.BAD
    }

    override fun onDestroyView() {
        super.onDestroyView()
        iconReady = false
        shareImage?.let {
            requireContext().contentResolver.delete(it, null, null)
            shareImage = null
        }
        _binding = null
    }
}
