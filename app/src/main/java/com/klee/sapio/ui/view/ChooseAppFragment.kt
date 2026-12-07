package com.klee.sapio.ui.view

import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.klee.sapio.R
import com.klee.sapio.databinding.FragmentChooseAppBinding
import com.klee.sapio.domain.model.InstalledApplication
import com.klee.sapio.ui.viewmodel.ChooseAppViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ChooseAppFragment : Fragment() {

    private lateinit var mBinding: FragmentChooseAppBinding
    val viewModel: ChooseAppViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        mBinding = FragmentChooseAppBinding.inflate(inflater, container, false)

        if (savedInstanceState == null) {
            viewModel.clearSelection()
        }

        mBinding.chooseAppButton.setOnClickListener { onChooseButtonClicked() }
        mBinding.nextButton.setOnClickListener { onNextButtonClicked() }
        mBinding.backButton.setOnClickListener {
            findNavController().navigate(R.id.action_chooseAppFragment_to_warningFragment)
        }

        viewModel.uiState.collectWhenStarted(viewLifecycleOwner) { state ->
            showSelectedApp(state.selectedApp)
        }

        return mBinding.root
    }

    private fun onChooseButtonClicked() {
        if (isChooseAppDialogShown()) {
            return
        }

        ChooseAppDialog().showNow(parentFragmentManager, ChooseAppDialog.TAG)
    }

    private fun isChooseAppDialogShown(): Boolean {
        return parentFragmentManager.findFragmentByTag(ChooseAppDialog.TAG) != null
    }

    private fun showSelectedApp(app: InstalledApplication?) {
        mBinding.nextButton.isEnabled = app != null
        if (app == null) {
            return
        }

        showAppDetails(app)
    }

    private fun showAppDetails(app: InstalledApplication) {
        mBinding.defaultContent.isVisible = false
        mBinding.selectedContent.isVisible = true
        mBinding.selectedAppName.text = app.name
        mBinding.appName.text = app.packageName
        try {
            val icon = requireContext().packageManager.getApplicationIcon(app.packageName)
            mBinding.selectedAppIcon.setImageDrawable(icon)
        } catch (ignored: PackageManager.NameNotFoundException) {
            mBinding.selectedAppIcon.setImageResource(android.R.drawable.sym_def_app_icon)
        }
    }

    private fun onNextButtonClicked() {
        val app = viewModel.uiState.value.selectedApp
        val bundle = bundleOf(
            "package" to app?.packageName,
            "name" to app?.name
        )

        findNavController().navigate(R.id.action_chooseAppFragment_to_evaluateFragment, bundle)
    }
}
