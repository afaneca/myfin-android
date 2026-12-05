package com.afaneca.myfin.ui.accounts

import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.AccountType
import org.junit.Assert.assertEquals
import org.junit.Test

class AccountIconResourceTest {
    @Test
    fun mapsEachAccountTypeToItsListIcon() {
        assertEquals(R.drawable.account_balance_24, accountIconResource(AccountType.CHECKING))
        assertEquals(R.drawable.savings_24, accountIconResource(AccountType.SAVINGS))
        assertEquals(R.drawable.trending_up_24, accountIconResource(AccountType.INVESTMENT))
        assertEquals(R.drawable.credit_card_24, accountIconResource(AccountType.CREDIT))
        assertEquals(R.drawable.restaurant_24, accountIconResource(AccountType.MEAL))
        assertEquals(R.drawable.wallet_24, accountIconResource(AccountType.WALLET))
        assertEquals(R.drawable.account_balance_wallet_24, accountIconResource(AccountType.OTHER))
        assertEquals(R.drawable.account_balance_wallet_24, accountIconResource(AccountType.UNKNOWN))
    }
}
