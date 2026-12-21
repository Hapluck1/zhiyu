package com.hapluck.zhiyu.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.hapluck.zhiyu.domain.BuiltinCities
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** DataStore 文件放在应用私有目录 files/datastore/user_prefs.preferences_pb */
private val Context.userPrefs by preferencesDataStore(name = "user_prefs")

/**
 * 轻量偏好：只存一个「当前城市 id」，所以用 DataStore 就够了，不用建表。
 * 当前城市的天气缓存仍然在 Room 里；这里只记「用户选了哪个城市」。
 */
@Singleton
class UserPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val currentCityKey = stringPreferencesKey("current_city_id")

    /** 没存过时默认深圳 */
    val currentCityId: Flow<String> = context.userPrefs.data.map { prefs ->
        prefs[currentCityKey] ?: BuiltinCities.DEFAULT_CITY_ID
    }

    suspend fun getCurrentCityId(): String = currentCityId.first()

    suspend fun setCurrentCityId(cityId: String) {
        context.userPrefs.edit { prefs -> prefs[currentCityKey] = cityId }
    }
}
