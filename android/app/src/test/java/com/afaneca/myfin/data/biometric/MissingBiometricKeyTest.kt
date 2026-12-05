package com.afaneca.myfin.data.biometric

import java.security.KeyStore
import org.junit.Assert.*
import org.junit.Test

class MissingBiometricKeyTest {
    @Test fun missingDeviceKeyRequiresPasswordLoginInsteadOfCreatingAReplacementKey() {
        val store = KeyStore.getInstance("JCEKS").apply { load(null, null) }
        val crypto = CryptoManager { store }
        try {
            crypto.getDecryptCipher(ByteArray(12))
            fail("Missing device key must invalidate saved biometric login")
        } catch (_: BiometricKeyInvalidatedException) { }
        assertEquals(0, store.size())
    }
}
