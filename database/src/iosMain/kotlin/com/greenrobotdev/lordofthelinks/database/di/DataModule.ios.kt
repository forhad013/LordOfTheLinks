package com.greenrobotdev.lordofthelinks.database.di

import com.greenrobotdev.lordofthelinks.database.room.DatabaseBuilder
import com.greenrobotdev.lordofthelinks.database.room.IosDatabaseBuilder
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module = module {
    single<DatabaseBuilder> { IosDatabaseBuilder() }
}
