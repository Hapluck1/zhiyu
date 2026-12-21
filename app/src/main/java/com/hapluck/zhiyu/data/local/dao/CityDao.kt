package com.hapluck.zhiyu.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.hapluck.zhiyu.data.local.entity.CityEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CityDao {

    /** 观察所有已添加城市；数据一变，Room 会自动重新发射 */
    @Query("SELECT * FROM cities ORDER BY addedAt ASC")
    fun observeAll(): Flow<List<CityEntity>>

    @Query("SELECT * FROM cities ORDER BY addedAt ASC")
    suspend fun getAll(): List<CityEntity>

    @Query("SELECT * FROM cities WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CityEntity?

    /** IGNORE：重复添加同一个城市时直接忽略，不报错 */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(city: CityEntity)

    @Query("DELETE FROM cities WHERE id = :id")
    suspend fun deleteById(id: String)
}
