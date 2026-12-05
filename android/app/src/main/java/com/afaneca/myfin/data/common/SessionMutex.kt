package com.afaneca.myfin.data.common

import kotlinx.coroutines.sync.Mutex
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionMutex @Inject constructor() {
    val mutex = Mutex()
}
