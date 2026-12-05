package com.afaneca.myfin.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class InstanceInfoDto(val info: String, val version: String)
