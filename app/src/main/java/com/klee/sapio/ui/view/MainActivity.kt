package com.klee.sapio.ui.view

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.google.android.material.color.MaterialColors
import com.google.android.material.shape.ShapeAppearanceModel
import com.google.android.material.transition.Hold
import com.google.android.material.transition.MaterialContainerTransform
import com.google.android.material.transition.MaterialFadeThrough
import com.google.android.material.transition.MaterialSharedAxis
import com.klee.sapio.R
import com.klee.sapio.databinding.ActivityMainBinding
import com.klee.sapio.ui.viewmodel.AppEvaluationsViewModel
import com.klee.sapio.ui.viewmodel.ChooseAppViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private lateinit var mBinding: ActivityMainBinding
    private val mEvaluationsViewModel by viewModels<AppEvaluationsViewModel>()
    private val mChooseAppViewModel by viewModels<ChooseAppViewModel>()
    private val returnToMyAppsCallback = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() {
            mBinding.bottomNavigation.selectedItemId = R.id.my_apps
        }
    }
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    companion object {
        const val DONATE_URL = "https://ko-fi.com/jnthnkl"
        const val EXTRA_PACKAGE_NAME = "packageName"
        const val EXTRA_APP_NAME = "appName"
        const val EXTRA_SHARE_IMMEDIATELY = "shareImmediately"
        const val EXTRA_NOTIFICATION_ID = "notificationId"
        const val EXTRA_EVALUATE = "evaluate"
        private const val CARD_TRANSFORM_DURATION_MS = 300L
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        mBinding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(mBinding.root)

        requestNotificationPermissionIfNeeded()
        mChooseAppViewModel.uiState

        if (savedInstanceState == null) {
            displayFragment(MyAppsFragment())
            handleDeepLinkIntent(intent)
        }

        handleEdgeToEdgeInsets()

        onBackPressedDispatcher.addCallback(this, returnToMyAppsCallback)
        supportFragmentManager.addOnBackStackChangedListener { updateReturnToMyAppsCallback() }

        mBinding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.feed -> displayFragment(FeedFragment())
                R.id.search -> displayFragment(SearchFragment())
                R.id.my_apps -> displayFragment(MyAppsFragment())
                R.id.contribute -> displayFragment(ContributeFragment())
                R.id.options -> displayFragment(PreferencesFragment())
            }
            updateReturnToMyAppsCallback(item.itemId)
            return@setOnItemSelectedListener true
        }
        updateReturnToMyAppsCallback()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleDeepLinkIntent(intent)
    }

    private fun handleDeepLinkIntent(intent: Intent) {
        val packageName = intent.getStringExtra(EXTRA_PACKAGE_NAME) ?: return
        val appName = intent.getStringExtra(EXTRA_APP_NAME).orEmpty()
        val shareImmediately = intent.getBooleanExtra(EXTRA_SHARE_IMMEDIATELY, false)
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
        if (intent.getBooleanExtra(EXTRA_EVALUATE, false)) {
            NotificationManagerCompat.from(this).cancel(notificationId)
            navigateToEvaluate(packageName, appName)
            return
        }

        navigateToEvaluations(
            packageName,
            appName,
            shareImmediately = shareImmediately,
            notificationId = notificationId
        )
    }

    fun navigateToAbout() {
        pushFragment(AboutFragment())
    }

    fun navigateToEvaluate(packageName: String, appName: String) {
        displayFragment(ContributeFragment.newEvaluationInstance(packageName, appName))
        mBinding.bottomNavigation.menu.findItem(R.id.contribute).isChecked = true
        updateReturnToMyAppsCallback(R.id.contribute)
    }

    fun navigateToEvaluations(
        packageName: String,
        appName: String,
        card: View? = null,
        shareImmediately: Boolean = false,
        notificationId: Int = -1
    ) {
        mEvaluationsViewModel.listEvaluations(packageName)
        val fragment = EvaluationsFragment.newInstance(packageName, appName, shareImmediately, notificationId)
        if (card == null) {
            pushFragment(fragment)
            return
        }

        expandCard(card, fragment)
    }

    private fun displayFragment(fragment: Fragment) {
        currentFragment()?.exitTransition = MaterialFadeThrough()
        fragment.enterTransition = MaterialFadeThrough()

        supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
        supportFragmentManager.beginTransaction()
            .setReorderingAllowed(true)
            .replace(R.id.fragment_container, fragment)
            .commit()
    }

    private fun pushFragment(fragment: Fragment) {
        currentFragment()?.apply {
            exitTransition = forwardDepth()
            reenterTransition = backwardDepth()
        }
        fragment.enterTransition = forwardDepth()
        fragment.returnTransition = backwardDepth()

        supportFragmentManager.beginTransaction()
            .setReorderingAllowed(true)
            .replace(R.id.fragment_container, fragment)
            .addToBackStack(null)
            .commit()
    }

    private fun expandCard(card: View, fragment: Fragment) {
        currentFragment()?.apply {
            exitTransition = Hold().setDuration(CARD_TRANSFORM_DURATION_MS)
            reenterTransition = null
        }
        fragment.sharedElementEnterTransition = cardOpeningTransform(card)
        fragment.sharedElementReturnTransition = cardClosingTransform(card)

        supportFragmentManager.beginTransaction()
            .setReorderingAllowed(true)
            .addSharedElement(card, SharedCard.EVALUATIONS_SCREEN)
            .replace(R.id.fragment_container, fragment)
            .addToBackStack(null)
            .commit()
    }

    private fun cardOpeningTransform(card: View): MaterialContainerTransform {
        return cardTransform(card).apply {
            startShapeAppearanceModel = cardShape(card)
        }
    }

    private fun cardClosingTransform(card: View): MaterialContainerTransform {
        return cardTransform(card).apply {
            endShapeAppearanceModel = cardShape(card)
        }
    }

    private fun cardTransform(card: View): MaterialContainerTransform {
        return MaterialContainerTransform().apply {
            drawingViewId = R.id.fragment_container
            duration = CARD_TRANSFORM_DURATION_MS
            scrimColor = Color.TRANSPARENT
            fadeMode = MaterialContainerTransform.FADE_MODE_THROUGH
            setAllContainerColors(MaterialColors.getColor(card, android.R.attr.colorBackground))
        }
    }

    private fun cardShape(card: View): ShapeAppearanceModel {
        val cornerRadius = (card as? CardView)?.radius ?: 0f
        return ShapeAppearanceModel.builder().setAllCornerSizes(cornerRadius).build()
    }

    private fun forwardDepth(): MaterialSharedAxis {
        return MaterialSharedAxis(MaterialSharedAxis.Z, true)
    }

    private fun backwardDepth(): MaterialSharedAxis {
        return MaterialSharedAxis(MaterialSharedAxis.Z, false)
    }

    private fun updateReturnToMyAppsCallback(selectedTab: Int = mBinding.bottomNavigation.selectedItemId) {
        val isOnRootScreen = supportFragmentManager.backStackEntryCount == 0
        returnToMyAppsCallback.isEnabled = isOnRootScreen && selectedTab != R.id.my_apps
    }

    private fun currentFragment(): Fragment? {
        return supportFragmentManager.findFragmentById(R.id.fragment_container)
    }

    private fun handleEdgeToEdgeInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(mBinding.root) { v, windowInsets ->
            val bars = windowInsets.getInsets(
                WindowInsetsCompat.Type.systemBars()
                    or WindowInsetsCompat.Type.displayCutout()
            )
            val ime = windowInsets.getInsets(WindowInsetsCompat.Type.ime())

            v.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                bottomMargin = bars.bottom
                leftMargin = bars.left
                rightMargin = bars.right
                topMargin = bars.top
            }
            mBinding.fragmentContainer.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                bottomMargin = contentHiddenByKeyboard(ime.bottom - bars.bottom)
            }

            WindowInsetsCompat.CONSUMED
        }
    }

    private fun contentHiddenByKeyboard(keyboardHeight: Int): Int {
        return maxOf(0, keyboardHeight - mBinding.bottomNavigation.height)
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) {
            return
        }

        val permission = Manifest.permission.POST_NOTIFICATIONS
        val isGranted = ContextCompat.checkSelfPermission(this, permission) ==
            PackageManager.PERMISSION_GRANTED
        if (!isGranted) {
            notificationPermissionLauncher.launch(permission)
        }
    }
}
