package com.example.drunker.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.drunker.data.local.dao.PostDao
import com.example.drunker.data.local.dao.SocialDao
import com.example.drunker.data.local.dao.UserDao
import com.example.drunker.data.local.entity.PostEntity
import com.example.drunker.data.local.entity.UserEntity
import com.example.drunker.data.local.entity.ListEntity

@Database(
    entities = [
        UserEntity::class,
        PostEntity::class,
        ListEntity::class
    ],
    version = 1,
    exportSchema = false)
abstract class AppDatabase: RoomDatabase(){
    abstract fun userDao(): UserDao
    abstract fun postDao(): PostDao
    abstract fun socialDao(): SocialDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null
        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "drunker.db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}


