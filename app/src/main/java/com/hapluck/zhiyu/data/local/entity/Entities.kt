package com.hapluck.zhiyu.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

/** 城市表：用户添加过的城市（内置 20 个城市只是「候选」，添加后才落库） */
@Entity(tableName = "cities")
data class CityEntity(
    @PrimaryKey val id: String,
    val name: String,
    val province: String,
    val latitude: Double,
    val longitude: Double,
    val addedAt: Long,
)

/** 当前天气：每个城市一行（cityId 直接做主键） */
@Entity(tableName = "current_weather")
data class CurrentWeatherEntity(
    @PrimaryKey val cityId: String,
    val tempC: Double,
    val feelsLikeC: Double,
    val humidity: Int,
    val windKmh: Double,
    val weatherCode: Int,
    val fetchedAt: Long,
)

/** 逐小时天气：每个城市 24 行；每次刷新先删后插，保证不残留旧数据 */
@Entity(tableName = "hourly_weather", indices = [Index("cityId")])
data class HourlyWeatherEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cityId: String,
    val time: String,
    val tempC: Double,
    val precipProb: Int,
    val weatherCode: Int,
)

/** 7 天天气：每个城市 7 行 */
@Entity(tableName = "daily_weather", indices = [Index("cityId")])
data class DailyWeatherEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cityId: String,
    val date: String,
    val weatherCode: Int,
    val maxC: Double,
    val minC: Double,
    val precipProbMax: Int,
    val sunrise: String,
    val sunset: String,
)

/**
 * 一次查询把「当前天气 + 24 小时 + 7 天」拼成一个对象。
 * @Embedded 表示把 current_weather 的列直接展开；@Relation 表示按 cityId 去另外两张表里捞。
 */
data class ReportWithDetails(
    @Embedded val current: CurrentWeatherEntity,
    @Relation(parentColumn = "cityId", entityColumn = "cityId")
    val hourly: List<HourlyWeatherEntity>,
    @Relation(parentColumn = "cityId", entityColumn = "cityId")
    val daily: List<DailyWeatherEntity>,
)
