package com.hapluck.zhiyu.ui.cities

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.hapluck.zhiyu.R
import com.hapluck.zhiyu.databinding.FragmentCitiesBinding
import com.hapluck.zhiyu.ui.common.applySkySystemBars
import com.hapluck.zhiyu.ui.common.fitSystemBars
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * 城市管理：切换当前城市、添加内置城市、删除城市。
 * 点某个城市后直接返回首页，首页会自动刷新这个城市的天气。
 */
@AndroidEntryPoint
class CitiesFragment : Fragment() {

    private var _binding: FragmentCitiesBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CitiesViewModel by viewModels()
    private lateinit var adapter: CityAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentCitiesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 城市管理固定用晴夜渐变背景
        applySkySystemBars()
        binding.root.fitSystemBars()

        adapter = CityAdapter(
            onSelect = { city ->
                viewModel.selectCity(city.id)
                findNavController().popBackStack()
            },
            onDelete = { city -> viewModel.removeCity(city.id) },
        )
        binding.rvCities.layoutManager = LinearLayoutManager(requireContext())
        binding.rvCities.adapter = adapter

        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        binding.btnAddCity.setOnClickListener { showAddCityDialog() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.cities.collect { list -> adapter.submitList(list) }
                }
                launch {
                    viewModel.messages.collect { message ->
                        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun showAddCityDialog() {
        viewLifecycleOwner.lifecycleScope.launch {
            val candidates = viewModel.citiesNotAdded()
            if (candidates.isEmpty()) {
                Toast.makeText(requireContext(), R.string.cities_all_added, Toast.LENGTH_SHORT).show()
                return@launch
            }
            val labels = candidates.map { "${it.name} · ${it.province}" }.toTypedArray()
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.cities_add_dialog_title)
                .setItems(labels) { _, which -> viewModel.addCity(candidates[which]) }
                .setNegativeButton(R.string.common_cancel, null)
                .show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
