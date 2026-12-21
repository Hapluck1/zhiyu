package com.hapluck.zhiyu.ui.detail

import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.hapluck.zhiyu.R
import com.hapluck.zhiyu.databinding.ItemHourlyRowBinding
import com.hapluck.zhiyu.ui.common.HourlyUi

/** 详情页的逐小时行（每行一条，展示 24 条；第一条「现在」白色加粗 + 半透明高亮底） */
class DetailHourlyAdapter : ListAdapter<HourlyUi, DetailHourlyAdapter.VH>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemHourlyRowBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(getItem(position))

    class VH(private val binding: ItemHourlyRowBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: HourlyUi) {
            val context = binding.root.context
            binding.tvHour.text = item.timeLabel
            binding.tvEmoji.text = item.emoji
            binding.tvCondition.text = item.condition
            binding.tvProb.text = item.probLabel
            binding.tvTemp.text = item.tempLabel

            // 「现在」那一行加半透明圆角高亮底
            binding.root.setBackgroundResource(if (item.isNow) R.drawable.bg_row_now else 0)

            binding.tvHour.setTextColor(
                ContextCompat.getColor(
                    context,
                    if (item.isNow) R.color.sky_text_primary else R.color.sky_text_secondary,
                )
            )
            binding.tvHour.setTypeface(null, if (item.isNow) Typeface.BOLD else Typeface.NORMAL)
            binding.tvCondition.setTypeface(
                null,
                if (item.isNow) Typeface.BOLD else Typeface.NORMAL,
            )

            // 降水概率条：prob_fill 是 0dp 宽 + weight，weight 从 0 到 100 就是填充比例
            val lp = binding.probFill.layoutParams as LinearLayout.LayoutParams
            val w = item.probWeight.coerceIn(0, 100).toFloat()
            if (lp.weight != w) {
                lp.weight = w
                binding.probFill.layoutParams = lp
            }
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
