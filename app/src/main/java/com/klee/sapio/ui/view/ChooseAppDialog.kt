package com.klee.sapio.ui.view

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.klee.sapio.databinding.DialogChooseAppBinding
import com.klee.sapio.domain.model.InstalledApplication
import com.klee.sapio.ui.viewmodel.ChooseAppViewModel

class ChooseAppDialog : DialogFragment() {

    private lateinit var mBinding: DialogChooseAppBinding
    private val viewModel: ChooseAppViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        mBinding = DialogChooseAppBinding.inflate(layoutInflater)
        return mBinding.root
    }

    override fun onStart() {
        super.onStart()
        val width = (resources.displayMetrics.widthPixels * DIALOG_WIDTH_RATIO).toInt()
        dialog?.window?.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        dialog?.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val recyclerView = mBinding.recyclerView
        recyclerView.layoutManager = LinearLayoutManager(requireActivity(), RecyclerView.VERTICAL, false)

        val adapter = ChooseAppAdapter { app -> onAppSelected(app) }
        recyclerView.adapter = adapter
        mBinding.progressBar.show()

        viewModel.uiState.collectWhenStarted(viewLifecycleOwner) { state ->
            if (state.apps.isNotEmpty()) {
                mBinding.progressBar.hide()
                recyclerView.visibility = View.VISIBLE
            }

            adapter.submitList(state.apps)
        }
    }

    private fun onAppSelected(app: InstalledApplication) {
        viewModel.selectApp(app)
        dismiss()
    }

    companion object {
        const val TAG = "ChooseAppDialog"
        private const val DIALOG_WIDTH_RATIO = 0.75
    }
}
