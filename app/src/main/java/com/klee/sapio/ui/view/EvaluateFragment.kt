package com.klee.sapio.ui.view

import android.content.res.ColorStateList
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.annotation.StringRes
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.withStarted
import androidx.navigation.fragment.findNavController
import com.google.android.material.chip.Chip
import com.klee.sapio.R
import com.klee.sapio.databinding.FragmentEvaluateBinding
import com.klee.sapio.domain.model.BrokenFeature
import com.klee.sapio.ui.model.Label
import com.klee.sapio.ui.model.Rating
import com.klee.sapio.ui.state.EvaluateEvent
import com.klee.sapio.ui.viewmodel.AppEvaluationsViewModel
import com.klee.sapio.ui.viewmodel.EvaluateViewModel
import com.klee.sapio.ui.viewmodel.SubmitEvaluationViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@AndroidEntryPoint
class EvaluateFragment : Fragment() {

    companion object {
        const val NOT_EXISTING = -1
    }

    private val mViewModel by viewModels<EvaluateViewModel>()
    private lateinit var mBinding: FragmentEvaluateBinding
    private lateinit var mBrokenFeaturesAnimator: RatingSectionAnimator
    private lateinit var mValidateProgress: ButtonProgress
    private val mSubmitViewModel by viewModels<SubmitEvaluationViewModel>()
    private val mEvaluationsViewModel by activityViewModels<AppEvaluationsViewModel>()

    @RequiresApi(Build.VERSION_CODES.M)
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        mBinding = FragmentEvaluateBinding.inflate(inflater, container, false)
        mBrokenFeaturesAnimator = RatingSectionAnimator(mBinding.note, mBinding.brokenFeaturesSection)
        mValidateProgress = ButtonProgress(mBinding.validateButton)

        val packageName = arguments?.getString("package").orEmpty()
        val appName = arguments?.getString("name").orEmpty()

        mViewModel.uiState.collectWhenStarted(viewLifecycleOwner) { state ->
            showGmsType(state.gmsType)
            showUserType(state.userType)
        }

        mBinding.validateButton.isEnabled = false
        mBinding.note.setOnCheckedChangeListener { _, checkedId ->
            updateButtonState()
            updateBrokenFeaturesVisibility(checkedId)
        }

        setupBrokenFeaturesChips()
        mBinding.brokenFeaturesChips.setOnCheckedStateChangeListener { _, _ -> updateButtonState() }

        mBinding.validateButton.setOnClickListener {
            submit(packageName, appName)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            mSubmitViewModel.events.collect { event ->
                handleSubmitEvent(event)
            }
        }

        mBinding.backButton.setOnClickListener {
            findNavController().navigate(R.id.action_evaluateFragment_to_chooseAppFragment)
        }

        return mBinding.root
    }

    private fun submit(packageName: String, appName: String) {
        val rating = getRatingFromRadioId(mBinding.note.checkedRadioButtonId)
        val brokenFeatures = if (rating == Rating.AVERAGE) getSelectedBrokenFeatures() else null
        showSubmitting(true)
        mSubmitViewModel.submit(packageName, appName, rating, brokenFeatures)
    }

    private suspend fun handleSubmitEvent(event: EvaluateEvent) {
        when (event) {
            is EvaluateEvent.NavigateToSuccess -> navigateToSuccess(event)
            is EvaluateEvent.ShowError -> showSubmitError()
        }
    }

    private suspend fun navigateToSuccess(event: EvaluateEvent.NavigateToSuccess) {
        mEvaluationsViewModel.listEvaluations(event.packageName)
        mEvaluationsViewModel.uiState.first { it.evaluationsLoaded }
        val bundle = bundleOf(
            "package" to event.packageName,
            "name" to event.appName
        )

        viewLifecycleOwner.withStarted {
            findNavController().navigate(R.id.action_evaluateFragment_to_successFragment, bundle)
        }
    }

    private suspend fun showSubmitError() {
        viewLifecycleOwner.withStarted {
            Toast.makeText(context, getString(R.string.upload_error), Toast.LENGTH_LONG).show()
            showSubmitting(false)
        }
    }

    private fun showSubmitting(submitting: Boolean) {
        if (submitting) {
            mValidateProgress.show()
        } else {
            mValidateProgress.hide()
        }

        mBinding.backButton.isEnabled = !submitting
    }

    private fun showGmsType(gmsType: Int) {
        val label = Label.create(requireContext(), gmsType)
        mBinding.microgConfiguration.text = label.text
        mBinding.microgConfiguration.backgroundTintList = ColorStateList.valueOf(label.color)
    }

    private fun showUserType(userType: Int?) {
        if (userType == null) {
            mBinding.secureConfiguration.visibility = View.INVISIBLE
            return
        }

        val label = Label.create(requireContext(), userType)
        mBinding.secureConfiguration.text = label.text
        mBinding.secureConfiguration.backgroundTintList = ColorStateList.valueOf(label.color)
        mBinding.secureConfiguration.visibility = View.VISIBLE
    }

    private fun updateButtonState() {
        val checkedId = mBinding.note.checkedRadioButtonId
        val radioSelected = checkedId != -1
        val isPartial = checkedId == R.id.orangeRadioButton
        val brokenFeatureSelected = mBinding.brokenFeaturesChips.checkedChipIds.isNotEmpty()
        mBinding.validateButton.isEnabled = radioSelected && (!isPartial || brokenFeatureSelected)
    }

    private fun updateBrokenFeaturesVisibility(checkedId: Int) {
        val isPartial = checkedId == R.id.orangeRadioButton
        mBrokenFeaturesAnimator.show(isPartial)
        if (!isPartial) {
            mBinding.brokenFeaturesChips.clearCheck()
        }
    }

    private fun setupBrokenFeaturesChips() {
        BrokenFeature.entries.forEach { feature ->
            val chip = Chip(requireContext()).apply {
                text = getString(feature.labelResId())
                isCheckable = true
                tag = feature.key
            }
            mBinding.brokenFeaturesChips.addView(chip)
        }
    }

    private fun getSelectedBrokenFeatures(): List<String> {
        return (0 until mBinding.brokenFeaturesChips.childCount)
            .map { mBinding.brokenFeaturesChips.getChildAt(it) as Chip }
            .filter { it.isChecked }
            .map { it.tag as String }
    }

    private fun getRatingFromRadioId(id: Int): Int = when (id) {
        R.id.greenRadioButton -> Rating.GOOD
        R.id.orangeRadioButton -> Rating.AVERAGE
        R.id.redRadioButton -> Rating.BAD
        else -> 0
    }

    @StringRes
    private fun BrokenFeature.labelResId(): Int = when (this) {
        BrokenFeature.NOTIFICATIONS -> R.string.broken_feature_notifications
        BrokenFeature.IN_APP_PURCHASE -> R.string.broken_feature_in_app_purchase
        BrokenFeature.LOGIN -> R.string.broken_feature_login
        BrokenFeature.MAPS -> R.string.broken_feature_maps
        BrokenFeature.LOCATION -> R.string.broken_feature_location
        BrokenFeature.PAYMENTS -> R.string.broken_feature_payments
        BrokenFeature.CAST -> R.string.broken_feature_cast
        BrokenFeature.AUGMENTED_REALITY -> R.string.broken_feature_augmented_reality
        BrokenFeature.GOOGLE_ACCOUNT_REQUIRED -> R.string.broken_feature_google_account_required
    }
}
