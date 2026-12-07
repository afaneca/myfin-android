package com.afaneca.myfin.domain.model

data class LoginResult(
    val sessionKey: String,
    val username: String,
    val trustLimit: Int,
    val accounts: List<UserAccount>,
    val currency: String,
    val sessionVersion: Long = 0,
    /** Null when the instance does not support annual planning. */
    val annualPlanningEnabled: Boolean? = null,
)
