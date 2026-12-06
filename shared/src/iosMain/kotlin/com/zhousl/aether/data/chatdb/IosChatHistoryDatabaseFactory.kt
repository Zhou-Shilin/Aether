package com.zhousl.aether.data.chatdb

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO as ioDispatcher

fun createIosChatHistoryDatabase(path: String): ChatHistoryDatabase =
    Room.databaseBuilder<ChatHistoryDatabase>(name = path)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.ioDispatcher)
        .addMigrations(*ChatHistoryMigrations)
        .build()
