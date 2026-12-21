package com.hapluck.zhiyu.util

import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * 把各种异常翻译成能给用户看的一句话。
 * 注意顺序：UnknownHostException / SocketTimeoutException 都是 IOException 的子类，
 * 所以要先判断子类、再判断父类。
 */
fun Throwable.toUserMessage(): String = when (this) {
    is UnknownHostException -> "连不上网络，请检查网络后重试"
    is SocketTimeoutException -> "连接超时，请稍后重试"
    is HttpException -> "服务暂时不可用（HTTP ${code()}），请稍后重试"
    is IOException -> "网络异常，请检查网络后重试"
    else -> message?.takeIf { it.isNotBlank() } ?: "加载失败，请稍后重试"
}
