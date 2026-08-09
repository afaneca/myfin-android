package com.afaneca.myfin.ui.common

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.LocalGroceryStore
import org.junit.Assert.assertEquals
import org.junit.Test

class CategoryIconComponentsTest {
    @Test
    fun mapsKnownServerKeyToItsComposeIcon() {
        assertEquals(Icons.Filled.LocalGroceryStore, categoryIconForKey("groceries"))
    }

    @Test
    fun fallsBackForMissingOrUnknownServerKey() {
        assertEquals(Icons.Filled.Category, categoryIconForKey(null))
        assertEquals(Icons.Filled.Category, categoryIconForKey("not-a-real-category"))
    }
}
