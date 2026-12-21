package com.hapluck.zhiyu.di

import javax.inject.Qualifier

/**
 * 自定义限定符：同一个类型（CoroutineDispatcher）可能有多个提供方式，
 * 用 @IoDispatcher 标明「这个是 IO 调度器」。
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher
