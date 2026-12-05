package com.afaneca.myfin.domain.model

/** Single-use, memory-only handoff; never save this model in navigation or saved state. */
class BiometricSetupCredentials(val username: String, val password: String, val sessionVersion: Long)
