package com.klee.sapio.ui.view

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.klee.sapio.databinding.FragmentMainBinding
import com.klee.sapio.domain.AppSettings
import com.klee.sapio.ui.viewmodel.FeedViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Job
import javax.inject.Inject

@AndroidEntryPoint
class FeedFragment : Fragment() {

    companion object {
        private const val LOAD_MORE_THRESHOLD = 10
    }

    @Inject
    lateinit var mSettings: AppSettings

    private lateinit var mBinding: FragmentMainBinding
    private lateinit var mFeedAppAdapter: FeedAppAdapter
    private val mEntranceAnimation = ListEntranceAnimation()
    private lateinit var mLoadingFooterAdapter: FeedLoadingFooterAdapter
    private lateinit var mRefreshIndicator: DelayedRefreshIndicator
    private val mViewModel by activityViewModels<FeedViewModel>()
    private var fetchJob: Job? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        mBinding = FragmentMainBinding.inflate(inflater, container, false)
        mBinding.recyclerView.layoutManager = LinearLayoutManager(context)
        setupAdapter()
        collectFeed()

        mBinding.refreshView.useThemeColors()
        mRefreshIndicator = DelayedRefreshIndicator(mBinding.refreshView)
        mBinding.refreshView.setOnRefreshListener {
            mViewModel.refresh()
        }

        setupScrollListener()

        return mBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        postponeTransitionUntilDrawn(view)
    }

    override fun onResume() {
        super.onResume()
        mViewModel.syncUnsafeConfiguration(mSettings.getUnsafeConfigurationLevel())
    }

    private fun setupAdapter() {
        mFeedAppAdapter = FeedAppAdapter(requireContext(), mSettings) { packageName, appName, card ->
            (requireActivity() as MainActivity).navigateToEvaluations(packageName, appName, card)
        }
        mFeedAppAdapter.registerAdapterDataObserver(scrollToTopOnNewEvaluations())
        mLoadingFooterAdapter = FeedLoadingFooterAdapter()
        mBinding.recyclerView.adapter = ConcatAdapter(mFeedAppAdapter, mLoadingFooterAdapter)
    }

    private fun scrollToTopOnNewEvaluations() = object : RecyclerView.AdapterDataObserver() {
        override fun onItemRangeInserted(positionStart: Int, itemCount: Int) {
            if (positionStart == 0 && isAtTop()) {
                mBinding.recyclerView.scrollToPosition(0)
            }
        }
    }

    private fun isAtTop(): Boolean {
        val layoutManager = mBinding.recyclerView.layoutManager as? LinearLayoutManager ?: return false
        return layoutManager.findFirstCompletelyVisibleItemPosition() == 0
    }

    private fun setupScrollListener() {
        mBinding.recyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                if (dy <= 0) return
                val layoutManager = recyclerView.layoutManager as? LinearLayoutManager ?: return
                val lastVisible = layoutManager.findLastVisibleItemPosition()
                val total = layoutManager.itemCount
                if (total > 0 && lastVisible >= total - LOAD_MORE_THRESHOLD) {
                    mViewModel.loadNextPage()
                }
            }
        })
    }

    private fun collectFeed() {
        fetchJob?.cancel()
        fetchJob = mViewModel.uiState.collectWhenStarted(viewLifecycleOwner) { state ->
            mEntranceAnimation.submit(mFeedAppAdapter, mBinding.recyclerView, state.items) {
                if (!state.isLoading && !state.isLoadingMore) {
                    loadMoreIfNeeded()
                }
            }
            showLoadingFooter(state.isLoadingMore)
            val isInitialLoad = state.isLoading && state.items.isEmpty()
            mRefreshIndicator.render(isInitialLoad, state.isRefreshing)
        }
    }

    private fun showLoadingFooter(isLoadingMore: Boolean) {
        mBinding.recyclerView.post {
            mLoadingFooterAdapter.isLoading = isLoadingMore
        }
    }

    private fun loadMoreIfNeeded() {
        mBinding.recyclerView.post {
            val layoutManager = mBinding.recyclerView.layoutManager as? LinearLayoutManager ?: return@post
            val lastVisible = layoutManager.findLastVisibleItemPosition()
            val total = layoutManager.itemCount
            if (total > 0 && lastVisible >= total - LOAD_MORE_THRESHOLD) {
                mViewModel.loadNextPage()
            }
        }
    }
}
