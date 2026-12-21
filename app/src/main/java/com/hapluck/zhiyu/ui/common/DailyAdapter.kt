package com.hapluck.zhiyu.ui.common

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.hapluck.zhiyu.databinding.ItemDailyBinding

/** 7 天预报列表（首页只展示前 3 条，详情页展示全部 7 条，共用一个 Adapter） */
class DailyAdapter : ListAdapter<DailyUi, DailyAdapter.VH>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemDailyBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(getItem(position))

    class VH(private val binding: ItemDailyBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: DailyUi) {
            binding.tvDay.text = item.dayLabel
            binding.tvEmoji.text = item.emoji
            binding.tvCondition.text = item.condition
            binding.tvProb.text = item.probLabel
            binding.tvRange.text = item.rangeLabel
        }
    }

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<DailyUi>() {
            override fun areItemsTheSame(oldItem: DailyUi, newItem: DailyUi): Boolean =
                oldItem.dayLabel == newItem.dayLabel

            override fun areContentsTheSame(oldItem: DailyUi, newItem: DailyUi): Boolean =
                oldItem == newItem
        }
    }
}
