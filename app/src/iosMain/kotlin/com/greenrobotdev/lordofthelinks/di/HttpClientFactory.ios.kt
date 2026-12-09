package com.greenrobotdev.lordofthelinks.di

import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/** iOS HTTP client on the Darwin (NSURLSession) engine. */
actual fun createHttpClient(): HttpClient = HttpClient(Darwin) {
    engine {
        configureRequest { setTimeoutInterval(30.0) }
    }
    install(ContentNegotiation) {
        json(Json {
            ignoreUnknownKeys = true
            isLenient = true
        })
    }
    install(Logging) {
        level = LogLevel.INFO
        logger = object : Logger {
            override fun log(message: String) = println("KTOR: $message")
        }
    }
}
