package org.codebench.composewebapp.core.config

import kotlinx.browser.window

actual fun getBaseUrl(): String {
    return window.location.origin
}
