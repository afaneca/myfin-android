package com.afaneca.myfin.domain.model

data class SessionData(
    val username: String,
    val sessionKey: String,
    val currency: String,
    val baseApiUrl: String? = null,
    /** Null when the instance does not support annual planning. */
    val annualPlanningEnabled: Boolean? = null,
)
