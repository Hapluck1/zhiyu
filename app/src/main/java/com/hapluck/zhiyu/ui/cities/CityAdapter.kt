package com.hapluck.zhiyu.ui.cities

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.hapluck.zhiyu.databinding.ItemCityBinding

/** 城市列表：点一行 = 设为当前城市；点右侧图标 = 删除 */
class CityAdapter(
    private val onSelect: (CityUi) -> Unit,
    private val onDelete: (CityUi) -> Unit,
) : ListAdapter<CityUi, CityAdapter.VH>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemCityBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        holder.bind(item)
        holder.itemView.setOnClickListener { onSelect(item) }
        holder.binding.btnDelete.setOnClickListener { onDelete(item) }
    }

    class VH(val binding: ItemCityBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: CityUi) {
            binding.tvCityAvatar.text = item.name.take(1)
            binding.tvCityName.text = item.name
            binding.tvCityProvince.text = item.province
            binding.tvCurrentBadge.isVisible = item.isCurrent
            binding.btnDelete.contentDescription = "删除${item.name}"
        }
    }

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<CityUi>() {
            override fun areItemsTheSame(oldItem: CityUi, newItem: CityUi): Boolean =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: CityUi, newItem: CityUi): Boolean =
                oldItem == newItem
        }
    }
}
