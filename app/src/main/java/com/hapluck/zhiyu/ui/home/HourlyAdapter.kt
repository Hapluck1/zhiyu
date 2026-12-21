package com.hapluck.zhiyu.ui.home

import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.hapluck.zhiyu.R
import com.hapluck.zhiyu.databinding.ItemHourlyBinding
import com.hapluck.zhiyu.ui.common.HourlyUi

/** 首页横向小时卡片（每项 64dp 宽；当前小时「现在」带半透明白色高亮底） */
class HourlyAdapter : ListAdapter<HourlyUi, HourlyAdapter.VH>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemHourlyBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(getItem(position))

    class VH(private val binding: ItemHourlyBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: HourlyUi) {
            val context = binding.root.context
            binding.tvHour.text = item.timeLabel
            binding.tvEmoji.text = item.emoji
            binding.tvTemp.text = item.tempLabel
            binding.tvProb.text = item.probLabel

            // 「现在」这一项：半透明白底 + 白色加粗时间；其它项恢复成默认样式（ViewHolder 会复用）
            binding.root.setBackgroundResource(if (item.isNow) R.drawable.bg_hour_now else 0)
            binding.tvHour.setTextColor(
                ContextCompat.getColor(
                    context,
                    if (item.isNow) R.color.sky_text_primary else R.color.sky_text_secondary,
                )
            )
            binding.tvHour.setTypeface(null, if (item.isNow) Typeface.BOLD else Typeface.NORMAL)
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
