package com.servlet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ServletUtilsTest {

	@Test
	public void acceptsCommonEmailProviders() {
		assertTrue(ServletUtils.isValidEmail("example@gmail.com"));
		assertTrue(ServletUtils.isValidEmail("user123@gmail.com"));
		assertTrue(ServletUtils.isValidEmail("example@yahoo.com"));
		assertTrue(ServletUtils.isValidEmail("example@outlook.com"));
		assertTrue(ServletUtils.isValidEmail(repeat('a', 64) + "@"
				+ repeat('b', 63) + "." + repeat('c', 63) + "." + repeat('d', 61)));
	}

	@Test
	public void rejectsMalformedOrOversizedEmailAddresses() {
		assertFalse(ServletUtils.isValidEmail("example"));
		assertFalse(ServletUtils.isValidEmail("example@"));
		assertFalse(ServletUtils.isValidEmail("example@localhost"));
		assertFalse(ServletUtils.isValidEmail("first..last@example.com"));
		assertFalse(ServletUtils.isValidEmail(repeat('a', 65) + "@example.com"));
		assertFalse(ServletUtils.isValidEmail(repeat('a', 246) + "@example.com"));
	}

	@Test
	public void normalizesEmailByTrimmingAndLowercasing() {
		assertEquals("user@example.com", ServletUtils.normalizeEmail("  User@Example.COM  "));
	}

	private static String repeat(char value, int count) {
		StringBuilder result = new StringBuilder(count);
		for (int i = 0; i < count; i++) {
			result.append(value);
		}
		return result.toString();
	}
}
