package com.example.lifemanager.data.local.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

class GrowthMigration : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS growth_tools (id INTEGER NOT NULL PRIMARY KEY, content TEXT NOT NULL)")
    }
}
