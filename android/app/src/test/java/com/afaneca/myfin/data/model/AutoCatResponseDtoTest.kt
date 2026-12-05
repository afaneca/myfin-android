package com.afaneca.myfin.data.model

import com.squareup.moshi.Moshi
import org.junit.Assert.assertEquals
import org.junit.Test

class AutoCatResponseDtoTest {
    @Test
    fun mapsApiSelectedIdsToDomainFields() {
        val json = """{"selectedCategoryID":12,"selectedEntityID":34}"""
        val dto = Moshi.Builder()
            .build()
            .adapter(AutoCatResponseDto::class.java)
            .fromJson(json)

        assertEquals(12, dto?.categoryId)
        assertEquals(34, dto?.entityId)
    }
}

