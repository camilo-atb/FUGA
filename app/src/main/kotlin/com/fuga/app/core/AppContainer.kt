package com.fuga.app.core

import app.fuga.domain.model.Clock
import com.fuga.app.core.theme.ThemeModeHolder
import com.fuga.app.platform.locale.LocaleProvider
import com.fuga.app.platform.time.DeviceClock

/**
 * Manual dependency injection (DD4): one container created in [FugaApplication.onCreate].
 * It grows with each increment; nothing here talks to the network.
 */
class AppContainer {
    val clock: Clock = DeviceClock()
    val themeModeHolder: ThemeModeHolder = ThemeModeHolder()
    val localeProvider: LocaleProvider = LocaleProvider()
}
