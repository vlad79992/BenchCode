package org.codebench.composewebapp.di

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import org.codebench.composewebapp.core.storage.createDataStore
import org.koin.core.module.Module
import org.koin.dsl.module

actual fun createPlatformHttpClient(): HttpClient = HttpClient(CIO)

@Composable
actual fun rememberPlatformModules(): List<Module> {
    val context = LocalContext.current.applicationContext
    return remember(context) {
        listOf(
            module {
                single<DataStore<Preferences>> {
                    createDataStore(context = context)
                }
            }
        )
    }
}
