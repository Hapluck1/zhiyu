package com.hapluck.zhiyu.ui.detail

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.hapluck.zhiyu.R
import com.hapluck.zhiyu.databinding.FragmentDetailBinding
import com.hapluck.zhiyu.ui.common.DailyAdapter
import com.hapluck.zhiyu.ui.common.DetailUiState
import com.hapluck.zhiyu.ui.common.SkyTheme
import com.hapluck.zhiyu.ui.common.WeatherContentUi
import com.hapluck.zhiyu.ui.common.applySkySystemBars
import com.hapluck.zhiyu.ui.common.backgroundRes
import com.hapluck.zhiyu.ui.common.statusBarColorRes
import com.hapluck.zhiyu.work.NotificationHelper
import com.hapluck.zhiyu.work.WorkScheduler
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * 详情页：与首页同一套天空背景 + 玻璃卡片，展示 24 小时逐条、7 天全部、日出日落，
 * 外加「后台提醒」的验证入口。
 */
@AndroidEntryPoint
class DetailFragment : Fragment() {

    private var _binding: FragmentDetailBinding? = null
    private val binding get() = _binding!!

    private val viewModel: DetailViewModel by viewModels()
    private val hourlyAdapter = DetailHourlyAdapter()
    private val dailyAdapter = DailyAdapter()

    private var appliedSky: SkyTheme? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        applySkySystemBars(R.color.sky_clear_day_top)

        binding.rvHourly.layoutManager = LinearLayoutManager(requireContext())
        binding.rvHourly.adapter = hourlyAdapter
        binding.rvHourly.isNestedScrollingEnabled = false

        binding.rvDaily.layoutManager = LinearLayoutManager(requireContext())
        binding.rvDaily.adapter = dailyAdapter
        binding.rvDaily.isNestedScrollingEnabled = false

        binding.btnBack.setOnClickListener { findNavController().navigateUp() }

        // 「立即检查」：手动入队一次 RainCheckWorker，验证 WorkManager + 通知整条链路
        binding.btnCheckNow.setOnClickListener {
            WorkScheduler.enqueueCheckNow(requireContext())
            Toast.makeText(requireContext(), R.string.detail_check_submitted, Toast.LENGTH_SHORT).show()
        }

        // 「发送测试通知」：绕开天气条件，直接验证通知渠道和权限
        binding.btnTestNotification.setOnClickListener {
            val sent = NotificationHelper.showTestNotification(requireContext())
            val message = if (sent) R.string.detail_test_notification_sent else R.string.detail_notification_blocked
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state -> render(state) }
            }
        }
    }

    private fun render(state: DetailUiState) {
        when (state) {
            DetailUiState.Loading -> {
                binding.progress.isVisible = true
                binding.scrollContent.isVisible = false
            }

            is DetailUiState.Content -> {
                applySkyTheme(state.ui.skyTheme)
                binding.progress.isVisible = false
                binding.scrollContent.isVisible = true
                bindContent(state.ui)
            }
        }
    }

    /** 换天空背景 + 状态栏底色；主题没变就不重复设置 */
    private fun applySkyTheme(theme: SkyTheme) {
        if (appliedSky == theme) return
        appliedSky = theme
        binding.root.setBackgroundResource(theme.backgroundRes())
        applySkySystemBars(theme.statusBarColorRes())
    }

    private fun bindContent(ui: WeatherContentUi) {
        binding.tvTitle.text = getString(R.string.detail_title_format, ui.cityName)

        binding.tvSummaryCity.text = ui.cityName
        binding.tvSummaryTemp.text = ui.tempLabel
        binding.tvSummaryCondition.text = ui.condition
        binding.tvSummaryEmoji.text = ui.emoji
        binding.tvSummaryMeta.text = "${ui.feelsLikeLabel} · ${ui.humidityLabel} · ${ui.windLabel}"
        binding.tvSummaryRange.text = ui.rangeLabel

        binding.detailAlertContainer.isVisible = ui.alerts.isNotEmpty()
        binding.tvDetailAlertMessage.text = ui.alerts.joinToString("\n") { it.message }

        hourlyAdapter.submitList(ui.hourly)
        dailyAdapter.submitList(ui.daily)

        binding.tvSunrise.text = ui.sunriseLabel
        binding.tvSunset.text = ui.sunsetLabel

        binding.tvFetchedLatest.text = "${ui.updatedLabel} · ${getString(R.string.data_source)}"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
        appliedSky = null
    }
}
