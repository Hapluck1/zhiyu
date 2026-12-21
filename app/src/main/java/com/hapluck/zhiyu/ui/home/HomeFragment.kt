package com.hapluck.zhiyu.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.hapluck.zhiyu.R
import com.hapluck.zhiyu.databinding.FragmentHomeBinding
import com.hapluck.zhiyu.domain.TravelTip
import com.hapluck.zhiyu.ui.common.DailyAdapter
import com.hapluck.zhiyu.ui.common.HomeUiState
import com.hapluck.zhiyu.ui.common.SkyTheme
import com.hapluck.zhiyu.ui.common.WeatherContentUi
import com.hapluck.zhiyu.ui.common.applySkySystemBars
import com.hapluck.zhiyu.ui.common.backgroundRes
import com.hapluck.zhiyu.ui.common.statusBarColorRes
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * 首页：
 *  - 订阅 viewModel.uiState，按状态渲染（Loading / Error / Content）
 *  - 只做「把 Ui 模型塞进控件」和「把用户操作转给 ViewModel」，不写业务逻辑
 *  - 整屏渐变背景随当前天气 / 昼夜切换（SkyTheme），状态栏底色跟着背景顶部走
 */
@AndroidEntryPoint
class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private val viewModel: HomeViewModel by viewModels()
    private val hourlyAdapter = HourlyAdapter()
    private val dailyAdapter = DailyAdapter()

    private var appliedSky: SkyTheme? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 还没拿到数据前先用晴天背景 + 对应的状态栏颜色
        applySkySystemBars(R.color.sky_clear_day_top)

        binding.rvHourly.layoutManager =
            LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        binding.rvHourly.adapter = hourlyAdapter

        binding.rvDailyPreview.layoutManager = LinearLayoutManager(requireContext())
        binding.rvDailyPreview.adapter = dailyAdapter
        binding.rvDailyPreview.isNestedScrollingEnabled = false

        binding.swipeRefresh.setColorSchemeResources(R.color.brand_blue)
        binding.swipeRefresh.setProgressBackgroundColorSchemeResource(R.color.surface_card)
        binding.swipeRefresh.setOnRefreshListener { viewModel.refresh() }

        binding.btnRetry.setOnClickListener { viewModel.refresh() }
        binding.btnManageCities.setOnClickListener {
            findNavController().navigate(R.id.action_home_to_cities)
        }
        binding.tvSeeDetail.setOnClickListener {
            findNavController().navigate(R.id.action_home_to_detail)
        }

        // 只在界面处于 STARTED 时收集状态；进入后台自动停，避免浪费和内存泄漏
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state -> render(state) }
            }
        }
    }

    private fun render(state: HomeUiState) {
        when (state) {
            HomeUiState.Loading -> {
                binding.loadingView.isVisible = true
                binding.errorView.isVisible = false
                binding.swipeRefresh.isVisible = false
                binding.swipeRefresh.isRefreshing = false
            }

            is HomeUiState.Error -> {
                binding.loadingView.isVisible = false
                binding.errorView.isVisible = true
                binding.swipeRefresh.isVisible = false
                binding.swipeRefresh.isRefreshing = false
                binding.tvErrorMessage.text = state.message
            }

            is HomeUiState.Content -> {
                applySkyTheme(state.ui.skyTheme)
                binding.loadingView.isVisible = false
                binding.errorView.isVisible = false
                binding.swipeRefresh.isVisible = true
                binding.swipeRefresh.isRefreshing = state.ui.refreshing
                bindContent(state.ui)
            }
        }
    }

    /** 换天空背景 + 状态栏底色；主题没变就不重复设置，避免每次刷新都重绘背景 */
    private fun applySkyTheme(theme: SkyTheme) {
        if (appliedSky == theme) return
        appliedSky = theme
        binding.root.setBackgroundResource(theme.backgroundRes())
        applySkySystemBars(theme.statusBarColorRes())
    }

    private fun bindContent(ui: WeatherContentUi) {
        binding.tvCityName.text = ui.cityName
        binding.tvTemp.text = ui.tempLabel
        binding.tvCondition.text = ui.condition
        binding.tvRange.text = ui.rangeLabel
        binding.tvHeroEmoji.text = ui.emoji
        binding.tvUpdated.text = ui.updatedLabel
        binding.tvOfflineChip.isVisible = ui.offline
        binding.tvChipSunrise.text = getString(R.string.home_chip_sunrise, ui.sunriseLabel)
        binding.tvChipSunset.text = getString(R.string.home_chip_sunset, ui.sunsetLabel)

        binding.tvStatFeels.text = ui.feelsLikeValue
        binding.tvStatHumidity.text = ui.humidityValue
        binding.tvStatWind.text = ui.windValue

        binding.alertContainer.isVisible = ui.alerts.isNotEmpty()
        binding.tvAlertTitle.text = ui.alerts.firstOrNull()?.title.orEmpty()
        binding.tvAlertMessage.text = ui.alerts.joinToString("\n") { it.message }

        hourlyAdapter.submitList(ui.hourly)
        // 首页只预览 3 天，详情页看全部 7 天
        dailyAdapter.submitList(ui.daily.take(3))
        bindTips(ui.tips)
    }

    /** 出行建议有 2~3 条：布局里固定三行，多的隐藏 */
    private fun bindTips(tips: List<TravelTip>) {
        val rows = listOf(
            Triple(binding.tipRow1, binding.tvTipEmoji1, binding.tvTipText1),
            Triple(binding.tipRow2, binding.tvTipEmoji2, binding.tvTipText2),
            Triple(binding.tipRow3, binding.tvTipEmoji3, binding.tvTipText3),
        )
        rows.forEachIndexed { index, (row, emoji, text) ->
            val tip = tips.getOrNull(index)
            row.isVisible = tip != null
            if (tip != null) {
                emoji.text = tip.emoji
                text.text = tip.text
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // Fragment 的 View 销毁了，Binding 还持有它就会泄漏，必须置空
        _binding = null
        appliedSky = null
    }
}
