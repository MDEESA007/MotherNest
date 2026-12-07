package com.servlet;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PasswordUtilsTest {

	@Test
	public void hashesAndVerifiesPasswordsWithBcrypt() {
		String password = "PregnancyCare123";
		String hash = PasswordUtils.hashPassword(password);

		assertNotEquals(password, hash);
		assertTrue(PasswordUtils.isBcryptHash(hash));
		assertTrue(hash.startsWith("$2a$12$"));
		assertTrue(PasswordUtils.verifyPassword(password, hash));
		assertFalse(PasswordUtils.verifyPassword("incorrect-password", hash));
	}

	@Test
	public void verifiesLegacyPlaintextOnlyForTemporaryLoginMigration() {
		assertTrue(PasswordUtils.verifyPassword("LegacyPass123", "LegacyPass123"));
		assertFalse(PasswordUtils.verifyPassword("wrong-password", "LegacyPass123"));
	}
}
