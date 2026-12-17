package com.klee.sapio.ui.view

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.klee.sapio.databinding.FeedLoadingFooterBinding

class FeedLoadingFooterAdapter : RecyclerView.Adapter<FeedLoadingFooterAdapter.ViewHolder>() {

    class ViewHolder(binding: FeedLoadingFooterBinding) : RecyclerView.ViewHolder(binding.root)

    var isLoading = false
        set(value) {
            if (field == value) {
                return
            }

            field = value
            if (value) {
                notifyItemInserted(0)
            } else {
                notifyItemRemoved(0)
            }
        }

    override fun getItemCount(): Int {
        return if (isLoading) 1 else 0
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(FeedLoadingFooterBinding.inflate(LayoutInflater.from(parent.context), parent, false))
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = Unit
}
