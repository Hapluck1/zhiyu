package com.hapluck.zhiyu.ui.home

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.hapluck.zhiyu.databinding.ItemHourlyBinding
import com.hapluck.zhiyu.ui.common.HourlyUi

/** 首页横向小时卡片（每项 60dp 宽） */
class HourlyAdapter : ListAdapter<HourlyUi, HourlyAdapter.VH>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemHourlyBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(getItem(position))

    class VH(private val binding: ItemHourlyBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: HourlyUi) {
            binding.tvHour.text = item.timeLabel
            binding.tvEmoji.text = item.emoji
            binding.tvTemp.text = item.tempLabel
            binding.tvProb.text = item.probLabel
        }
    }

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<HourlyUi>() {
            override fun areItemsTheSame(oldItem: HourlyUi, newItem: HourlyUi): Boolean =
                oldItem.timeLabel == newItem.timeLabel

            override fun areContentsTheSame(oldItem: HourlyUi, newItem: HourlyUi): Boolean =
                oldItem == newItem
        }
    }
}
