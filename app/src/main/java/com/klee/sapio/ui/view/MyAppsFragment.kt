package com.klee.sapio.ui.view

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.klee.sapio.databinding.FragmentMyAppsBinding
import com.klee.sapio.ui.model.toMyAppsListItems
import com.klee.sapio.ui.viewmodel.MyAppsViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MyAppsFragment : Fragment() {

    private lateinit var mBinding: FragmentMyAppsBinding
    private lateinit var mAdapter: MyAppsAdapter
    private val mEntranceAnimation = ListEntranceAnimation()
    private lateinit var mRefreshIndicator: DelayedRefreshIndicator
    private val mViewModel by activityViewModels<MyAppsViewModel>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        mBinding = FragmentMyAppsBinding.inflate(inflater, container, false)
        mBinding.recyclerView.layoutManager = LinearLayoutManager(context)

        mAdapter = MyAppsAdapter(
            onAppSelected = { packageName, appName, card ->
                (requireActivity() as MainActivity).navigateToEvaluations(packageName, appName, card)
            },
            onEvaluate = { packageName, appName ->
                (requireActivity() as MainActivity).navigateToEvaluate(packageName, appName)
            }
        )
        mBinding.recyclerView.adapter = mAdapter

        mBinding.swipeRefreshLayout.useThemeColors()
        mRefreshIndicator = DelayedRefreshIndicator(mBinding.swipeRefreshLayout)
        mBinding.swipeRefreshLayout.setOnRefreshListener {
            mViewModel.loadApps(forceRefresh = true)
        }

        collectState()

        return mBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        postponeTransitionUntilDrawn(view)
    }

    override fun onStart() {
        super.onStart()
        mViewModel.loadApps()
    }

    private fun collectState() {
        mViewModel.uiState.collectWhenStarted(viewLifecycleOwner) { state ->
            if (state.isLoading) {
                mAdapter.submitList(emptyList())
            } else {
                mEntranceAnimation.submit(mAdapter, mBinding.recyclerView, state.items.toMyAppsListItems())
            }
            mBinding.recyclerView.visibility =
                if (state.isLoading) View.GONE else View.VISIBLE
            mRefreshIndicator.render(state.isLoading, state.isRefreshing)
        }
    }
}
