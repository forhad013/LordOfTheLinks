package com.greenrobotdev.lordofthelinks.database.room

import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

/** iOS database builder: the database file lives in the app's Documents directory. */
@OptIn(ExperimentalForeignApi::class)
class IosDatabaseBuilder : DatabaseBuilder {
    override fun getDatabaseBuilder(): RoomDatabase.Builder<LinkDatabase> {
        val documents = NSFileManager.defaultManager
            .URLForDirectory(NSDocumentDirectory, NSUserDomainMask, null, false, null)
            ?.path ?: error("No Documents directory")
        return Room.databaseBuilder<LinkDatabase>(name = "$documents/${LinkDatabase.DATABASE_NAME}")
            .setDriver(BundledSQLiteDriver())
            .addMigrations(*ALL_MIGRATIONS)
            .fallbackToDestructiveMigration(dropAllTables = true) // only for versions before the first migration
    }
}
