package com.example.majangrill;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import org.junit.Test;

/** Confirms that the password hash behaves the way login depends on. */
public class PasswordUtilTest {

    @Test
    public void theSamePasswordAlwaysGivesTheSameHash() {
        assertEquals(PasswordUtil.hash("Astabraq2026"),
                PasswordUtil.hash("Astabraq2026"));
    }

    @Test
    public void differentPasswordsGiveDifferentHashes() {
        assertNotEquals(PasswordUtil.hash("Astabraq2026"),
                PasswordUtil.hash("Astabraq2027"));
    }

    @Test
    public void theHashIsSixtyFourHexCharacters() {
        String hash = PasswordUtil.hash("Karak2026");
        assertEquals(64, hash.length());
        assertEquals(hash, hash.toLowerCase());
    }

    @Test
    public void theHashDoesNotContainThePassword() {
        assertEquals(-1, PasswordUtil.hash("Karak2026").indexOf("Karak"));
    }
}
