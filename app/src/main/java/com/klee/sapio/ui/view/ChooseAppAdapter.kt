package com.klee.sapio.ui.view

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.klee.sapio.databinding.ChooseAppCardBinding
import com.klee.sapio.domain.model.InstalledApplication
import com.klee.sapio.ui.glide.loadInstalledAppIcon

class ChooseAppAdapter(
    private val onAppClicked: (InstalledApplication) -> Unit
) : ListAdapter<InstalledApplication, ChooseAppAdapter.ViewHolder>(DIFF_CALLBACK) {

    inner class ViewHolder(val binding: ChooseAppCardBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(app: InstalledApplication) {
            binding.appName.text = app.name
            Glide.with(binding.appIcon)
                .loadInstalledAppIcon(app.packageName)
                .into(binding.appIcon)

            binding.root.setOnClickListener { onAppClicked(app) }
            binding.appIcon.setOnClickListener { onAppClicked(app) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ChooseAppCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<InstalledApplication>() {
            override fun areItemsTheSame(old: InstalledApplication, new: InstalledApplication) =
                old.packageName == new.packageName
            override fun areContentsTheSame(old: InstalledApplication, new: InstalledApplication) =
                old == new
        }
    }
}
