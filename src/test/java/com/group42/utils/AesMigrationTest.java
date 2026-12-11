package com.group42.utils;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class AesMigrationTest {
    @Test
    void preservesCbcRoundTripsWithStandardAndUrlSafeBase64() {
        String key = "0123456789abcdef";
        String message = "Migration round trip: café";
        String encrypted = AESUtil.encryptCBC(message, key);
        assertEquals(message, AESUtil.decryptCBC(encrypted, key));
        assertEquals(message, AESUtil.decryptCBC(encrypted.replace('+', '-').replace('/', '_'), key));
        assertEquals(message, AESUtil.decryptCBC(encrypted.substring(0, 8) + "\n" + encrypted.substring(8), key));
    }
}
