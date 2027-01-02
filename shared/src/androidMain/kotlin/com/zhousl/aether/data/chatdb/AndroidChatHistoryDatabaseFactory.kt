package com.zhousl.aether.data.chatdb

import android.content.Context
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers

object AndroidChatHistoryDatabaseFactory {
    @Volatile
    private var instance: ChatHistoryDatabase? = null

    fun getInstance(context: Context): ChatHistoryDatabase = instance ?: synchronized(this) {
        instance ?: Room.databaseBuilder(
            context.applicationContext,
            ChatHistoryDatabase::class.java,
            "aether_chat_history.db",
        ).setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .addMigrations(*ChatHistoryMigrations)
            .build()
            .also { instance = it }
    }
}