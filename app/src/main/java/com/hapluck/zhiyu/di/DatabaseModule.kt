package com.hapluck.zhiyu.di

import android.content.Context
import androidx.room.Room
import com.hapluck.zhiyu.data.local.ZhiyuDatabase
import com.hapluck.zhiyu.data.local.dao.CityDao
import com.hapluck.zhiyu.data.local.dao.WeatherDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): ZhiyuDatabase =
        Room.databaseBuilder(context, ZhiyuDatabase::class.java, ZhiyuDatabase.NAME)
            // 第一版版本号还是 1，这里只是兜底：以后改了表结构又没写 Migration 时，
            // 重建空库而不是让 App 直接崩（代价是本地缓存丢失）。
            .fallbackToDestructiveMigration(true)
            .build()

    @Provides
    fun provideCityDao(db: ZhiyuDatabase): CityDao = db.cityDao()

    @Provides
    fun provideWeatherDao(db: ZhiyuDatabase): WeatherDao = db.weatherDao()
}
