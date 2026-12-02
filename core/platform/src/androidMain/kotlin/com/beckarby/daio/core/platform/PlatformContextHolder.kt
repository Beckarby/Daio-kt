package com.beckarby.daio.core.platform

import android.content.Context

object PlatformContextHolder {
    @Volatile
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    internal fun contextOrNull(): Context? = appContext

    fun requireContext(): Context =
        checkNotNull(appContext) { "PlatformContextHolder.init(context) must be called before using platform services." }
}
