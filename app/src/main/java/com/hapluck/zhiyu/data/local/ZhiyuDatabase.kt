package com.hapluck.zhiyu.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.hapluck.zhiyu.data.local.dao.CityDao
import com.hapluck.zhiyu.data.local.dao.WeatherDao
import com.hapluck.zhiyu.data.local.entity.CityEntity
import com.hapluck.zhiyu.data.local.entity.CurrentWeatherEntity
import com.hapluck.zhiyu.data.local.entity.DailyWeatherEntity
import com.hapluck.zhiyu.data.local.entity.HourlyWeatherEntity

/**
 * Room 数据库：整个 App 唯一的本地数据源。
 * version = 1：表结构变了才需要升级版本号并写 Migration（见 DatabaseModule 的 fallbackToDestructiveMigration 说明）。
 */
@Database(
    entities = [
        CityEntity::class,
        CurrentWeatherEntity::class,
        HourlyWeatherEntity::class,
        DailyWeatherEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class ZhiyuDatabase : RoomDatabase() {
    abstract fun cityDao(): CityDao
    abstract fun weatherDao(): WeatherDao

    companion object {
        const val NAME = "zhiyu.db"
    }
}
