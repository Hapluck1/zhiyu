package com.hapluck.zhiyu.di

import com.hapluck.zhiyu.data.repository.CityRepository
import com.hapluck.zhiyu.data.repository.CityRepositoryImpl
import com.hapluck.zhiyu.data.repository.WeatherRepository
import com.hapluck.zhiyu.data.repository.WeatherRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * @Binds：把接口绑定到实现类。
 * 好处是 ViewModel 只依赖 CityRepository 接口，测试时可以把实现换成 Fake。
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindWeatherRepository(impl: WeatherRepositoryImpl): WeatherRepository

    @Binds
    @Singleton
    abstract fun bindCityRepository(impl: CityRepositoryImpl): CityRepository
}
