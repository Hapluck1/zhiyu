package com.hapluck.zhiyu.ui.common

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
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
            binding.tvMin.text = item.minLabel
            binding.tvMax.text = item.maxLabel

            // 温度区间条：三段都是 0dp 宽 + layout_weight，按 Ui 里算好的权重（和为 100）分配宽度
            setWeight(binding.barStart, item.barStart)
            setWeight(binding.barFill, item.barLen)
            setWeight(binding.barEnd, item.barEnd)
        }

        private fun setWeight(view: View, weight: Int) {
            val lp = view.layoutParams as LinearLayout.LayoutParams
            val w = weight.toFloat()
            if (lp.weight != w) {
                lp.weight = w
                view.layoutParams = lp
            }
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
