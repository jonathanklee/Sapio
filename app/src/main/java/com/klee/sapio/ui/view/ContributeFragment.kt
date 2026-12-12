package com.klee.sapio.ui.view

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.navOptions
import com.klee.sapio.R
import com.klee.sapio.databinding.FragmentContributeBinding

class ContributeFragment : Fragment() {

    private lateinit var mBinding: FragmentContributeBinding

    companion object {
        private const val ARG_PACKAGE_NAME = "packageName"
        private const val ARG_APP_NAME = "appName"

        fun newEvaluationInstance(packageName: String, appName: String): ContributeFragment {
            return ContributeFragment().apply {
                arguments = bundleOf(ARG_PACKAGE_NAME to packageName, ARG_APP_NAME to appName)
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        mBinding = FragmentContributeBinding.inflate(inflater, container, false)
        return mBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val packageName = arguments?.getString(ARG_PACKAGE_NAME)
        if (savedInstanceState == null && packageName != null) {
            startWithApp(packageName, arguments?.getString(ARG_APP_NAME).orEmpty())
        }
    }

    private fun startWithApp(packageName: String, appName: String) {
        val navHostFragment =
            childFragmentManager.findFragmentById(R.id.fragment_container_view) as NavHostFragment
        navHostFragment.navController.navigate(
            R.id.warningFragment,
            bundleOf("package" to packageName, "name" to appName),
            navOptions { popUpTo(R.id.navigation) { inclusive = true } }
        )
    }
}
