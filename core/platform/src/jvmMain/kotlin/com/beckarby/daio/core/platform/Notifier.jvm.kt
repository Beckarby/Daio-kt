package com.beckarby.daio.core.platform

actual fun createPlatformNotifier(): Notifier = InMemoryNotifier()
