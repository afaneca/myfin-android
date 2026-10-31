package com.afaneca.myfin.data.network

import com.afaneca.myfin.domain.model.SessionData

internal data class ApiSession(val version: Long, val credentials: SessionData?) {
    companion object {
        // Retrofit creates its OkHttp call synchronously inside the requesting coroutine.
        val current = ThreadLocal<ApiSession?>()
    }
}
