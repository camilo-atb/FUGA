package com.fuga.app.core

import android.app.Application
import com.fuga.app.invitations.InvitationHost
import com.fuga.app.invitations.InvitationHostProvider
import com.fuga.app.monitor.MonitorHost
import com.fuga.app.monitor.MonitorHostProvider

class FugaApplication : Application(), MonitorHostProvider, InvitationHostProvider {
    lateinit var container: AppContainer
        private set

    override val monitorHost: MonitorHost get() = container

    override val invitationHost: InvitationHost get() = container

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
