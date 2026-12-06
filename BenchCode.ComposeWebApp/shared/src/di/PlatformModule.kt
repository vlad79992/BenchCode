package org.codebench.composewebapp.di

import androidx.compose.runtime.Composable
import io.ktor.client.HttpClient
import org.koin.core.module.Module

// для инициализации datastore на разных платформах
@Composable
expect fun rememberPlatformModules(): List<Module>

expect fun createPlatformHttpClient(): HttpClient
