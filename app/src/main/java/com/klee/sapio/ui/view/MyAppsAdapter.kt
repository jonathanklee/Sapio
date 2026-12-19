package com.klee.sapio.ui.view

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.widget.ImageViewCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.google.android.material.color.MaterialColors
import com.klee.sapio.databinding.MyAppCardBinding
import com.klee.sapio.databinding.MyAppsHeaderBinding
import com.klee.sapio.databinding.MyAppsSummaryBinding
import com.klee.sapio.databinding.MyAppsSummaryCellBinding
import com.klee.sapio.ui.glide.loadInstalledAppIcon
import com.klee.sapio.ui.model.InstalledAppWithRating
import com.klee.sapio.ui.model.MyAppsListItem
import com.klee.sapio.ui.model.Rating
import com.klee.sapio.ui.model.RatingGroup
import com.klee.sapio.ui.model.ratingSubtitle

class MyAppsAdapter(
    private val onAppSelected: (packageName: String, appName: String, card: View) -> Unit,
    private val onEvaluate: (packageName: String, appName: String) -> Unit
) : ListAdapter<MyAppsListItem, RecyclerView.ViewHolder>(DiffCallback) {

    companion object {
        private const val SUMMARY = 0
        private const val HEADER = 1
        private const val APP = 2

        private val DiffCallback = object : DiffUtil.ItemCallback<MyAppsListItem>() {
            override fun areItemsTheSame(oldItem: MyAppsListItem, newItem: MyAppsListItem): Boolean {
                return when {
                    oldItem is MyAppsListItem.App && newItem is MyAppsListItem.App ->
                        oldItem.app.installedApp.packageName == newItem.app.installedApp.packageName
                    oldItem is MyAppsListItem.Header && newItem is MyAppsListItem.Header ->
                        oldItem.group == newItem.group
                    else -> oldItem is MyAppsListItem.Summary && newItem is MyAppsListItem.Summary
                }
            }

            override fun areContentsTheSame(oldItem: MyAppsListItem, newItem: MyAppsListItem): Boolean {
                return oldItem == newItem
            }
        }
    }

    class SummaryViewHolder(val binding: MyAppsSummaryBinding) : RecyclerView.ViewHolder(binding.root)

    class HeaderViewHolder(val binding: MyAppsHeaderBinding) : RecyclerView.ViewHolder(binding.root)

    class AppViewHolder(val binding: MyAppCardBinding) : RecyclerView.ViewHolder(binding.root)

    override fun getItemViewType(position: Int): Int {
        return when (getItem(position)) {
            is MyAppsListItem.Summary -> SUMMARY
            is MyAppsListItem.Header -> HEADER
            is MyAppsListItem.App -> APP
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            SUMMARY -> SummaryViewHolder(MyAppsSummaryBinding.inflate(inflater, parent, false))
            HEADER -> HeaderViewHolder(MyAppsHeaderBinding.inflate(inflater, parent, false))
            else -> AppViewHolder(MyAppCardBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = getItem(position)) {
            is MyAppsListItem.Summary -> bindSummary((holder as SummaryViewHolder).binding, item)
            is MyAppsListItem.Header -> bindHeader((holder as HeaderViewHolder).binding, item)
            is MyAppsListItem.App -> bindApp(holder as AppViewHolder, item.app)
        }
    }

    private fun bindSummary(binding: MyAppsSummaryBinding, summary: MyAppsListItem.Summary) {
        bindSummaryCell(binding.unusable, RatingGroup.UNUSABLE, summary)
        bindSummaryCell(binding.partial, RatingGroup.PARTIAL, summary)
        bindSummaryCell(binding.perfect, RatingGroup.PERFECT, summary)
        bindSummaryCell(binding.notRated, RatingGroup.NOT_RATED, summary)
    }

    private fun bindSummaryCell(
        cell: MyAppsSummaryCellBinding,
        group: RatingGroup,
        summary: MyAppsListItem.Summary
    ) {
        cell.icon.setImageResource(group.icon)
        ImageViewCompat.setImageTintList(cell.icon, tintOf(cell.icon, group))
        cell.count.text = summary.counts[group]?.toString().orEmpty()
        cell.label.setText(group.title)
    }

    private fun tintOf(view: View, group: RatingGroup): ColorStateList? {
        if (group != RatingGroup.NOT_RATED) {
            return null
        }

        val onSurface = MaterialColors.getColor(view, com.google.android.material.R.attr.colorOnSurface)
        return ColorStateList.valueOf(onSurface)
    }

    private fun bindHeader(binding: MyAppsHeaderBinding, header: MyAppsListItem.Header) {
        binding.title.setText(header.group.title)
    }

    private fun bindApp(holder: AppViewHolder, item: InstalledAppWithRating) {
        val element = holder.binding

        element.appName.text = item.installedApp.name
        element.subtitle.text = ratingSubtitle(
            holder.itemView.resources,
            item.evaluation?.rating,
            item.evaluation?.updatedAt
        )
        Glide.with(element.image)
            .loadInstalledAppIcon(item.installedApp.packageName)
            .into(element.image)

        val rating = item.evaluation?.rating
        if (rating != null) {
            element.emoji.setImageResource(Rating.create(rating).drawable)
            element.emoji.visibility = View.VISIBLE
            element.noRatingIcon.visibility = View.GONE
        } else {
            element.emoji.visibility = View.GONE
            element.noRatingIcon.visibility = View.VISIBLE
        }

        ViewCompat.setTransitionName(element.card, SharedCard.transitionName(item.installedApp.packageName))
        holder.itemView.setOnClickListener {
            if (item.evaluation != null) {
                onAppSelected(item.installedApp.packageName, item.installedApp.name, element.card)
            } else {
                onEvaluate(item.installedApp.packageName, item.installedApp.name)
            }
        }
    }

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        super.onViewRecycled(holder)
        if (holder is AppViewHolder) {
            Glide.with(holder.binding.image).clear(holder.binding.image)
        }
    }
}
