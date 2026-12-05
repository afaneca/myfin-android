package com.afaneca.myfin.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class UserAccountTest {
    @Test
    fun mapsEveryApiAccountType() {
        assertEquals(AccountType.CHECKING, AccountType.fromString("CHEAC"))
        assertEquals(AccountType.SAVINGS, AccountType.fromString("SAVAC"))
        assertEquals(AccountType.CREDIT, AccountType.fromString("CREAC"))
        assertEquals(AccountType.INVESTMENT, AccountType.fromString("INVAC"))
        assertEquals(AccountType.OTHER, AccountType.fromString("OTHAC"))
        assertEquals(AccountType.WALLET, AccountType.fromString("WALLET"))
        assertEquals(AccountType.MEAL, AccountType.fromString("MEALAC"))
    }
}

