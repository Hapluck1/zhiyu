package com.hapluck.zhiyu.domain

import com.hapluck.zhiyu.domain.model.City

/**
 * 内置城市表：第一版不做定位、也不接搜索接口，添加城市时从这个表里选。
 * 坐标直接写死，刷新天气时用它去请求 Open-Meteo。
 */
object BuiltinCities {

    const val DEFAULT_CITY_ID = "shenzhen"

    val ALL: List<City> = listOf(
        City("shenzhen", "深圳", "广东", 22.5431, 114.0579),
        City("guangzhou", "广州", "广东", 23.1291, 113.2644),
        City("beijing", "北京", "北京", 39.9042, 116.4074),
        City("shanghai", "上海", "上海", 31.2304, 121.4737),
        City("hangzhou", "杭州", "浙江", 30.2741, 120.1551),
        City("chengdu", "成都", "四川", 30.5728, 104.0668),
        City("chongqing", "重庆", "重庆", 29.5630, 106.5516),
        City("wuhan", "武汉", "湖北", 30.5928, 114.3055),
        City("nanjing", "南京", "江苏", 32.0603, 118.7969),
        City("xian", "西安", "陕西", 34.3416, 108.9398),
        City("tianjin", "天津", "天津", 39.3434, 117.3616),
        City("suzhou", "苏州", "江苏", 31.2990, 120.5853),
        City("zhengzhou", "郑州", "河南", 34.7466, 113.6253),
        City("changsha", "长沙", "湖南", 28.2282, 112.9388),
        City("qingdao", "青岛", "山东", 36.0671, 120.3826),
        City("xiamen", "厦门", "福建", 24.4798, 118.0894),
        City("kunming", "昆明", "云南", 25.0389, 102.7183),
        City("shenyang", "沈阳", "辽宁", 41.8057, 123.4315),
        City("harbin", "哈尔滨", "黑龙江", 45.8038, 126.5349),
        City("urumqi", "乌鲁木齐", "新疆", 43.8256, 87.6168),
    )

    fun default(): City = ALL.first { it.id == DEFAULT_CITY_ID }

    fun findById(id: String): City? = ALL.firstOrNull { it.id == id }
}
