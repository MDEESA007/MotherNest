package com.servlet;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.mindrot.jbcrypt.BCrypt;

public final class PasswordUtils {

	public static final int BCRYPT_WORK_FACTOR = 12;
	public static final int MIN_PASSWORD_LENGTH = 8;
	public static final int MAX_BCRYPT_BYTES = 72;

	private PasswordUtils() {
	}

	public static boolean isBcryptHash(String storedPassword) {
		if (storedPassword == null || storedPassword.length() < 59) {
			return false;
		}
		return storedPassword.startsWith("$2a$")
				|| storedPassword.startsWith("$2b$")
				|| storedPassword.startsWith("$2y$");
	}

	public static boolean isValidNewPassword(String password) {
		if (password == null || password.trim().isEmpty()) {
			return false;
		}
		if (password.length() < MIN_PASSWORD_LENGTH) {
			return false;
		}
		if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BCRYPT_BYTES) {
			return false;
		}
		boolean hasLetter = false;
		boolean hasDigit = false;
		for (int i = 0; i < password.length(); i++) {
			char c = password.charAt(i);
			if (Character.isLetter(c)) {
				hasLetter = true;
			} else if (Character.isDigit(c)) {
				hasDigit = true;
			}
		}
		return hasLetter && hasDigit;
	}

	public static String hashPassword(String plainPassword) {
		if (plainPassword == null || plainPassword.trim().isEmpty()) {
			throw new IllegalArgumentException("Password must not be blank.");
		}
		if (plainPassword.getBytes(StandardCharsets.UTF_8).length > MAX_BCRYPT_BYTES) {
			throw new IllegalArgumentException("Password exceeds maximum supported length.");
		}
		return BCrypt.hashpw(plainPassword, BCrypt.gensalt(BCRYPT_WORK_FACTOR));
	}

	public static boolean verifyPassword(String enteredPassword, String storedPassword) {
		if (enteredPassword == null || enteredPassword.isEmpty() || storedPassword == null || storedPassword.isEmpty()) {
			return false;
		}
		if (enteredPassword.getBytes(StandardCharsets.UTF_8).length > MAX_BCRYPT_BYTES) {
			return false;
		}
		if (isBcryptHash(storedPassword)) {
			try {
				return BCrypt.checkpw(enteredPassword, storedPassword);
			} catch (IllegalArgumentException ex) {
				return false;
			}
		}
		// Safe constant-time comparison for legacy plain-text passwords prior to migration
		return MessageDigest.isEqual(
				enteredPassword.getBytes(StandardCharsets.UTF_8),
				storedPassword.getBytes(StandardCharsets.UTF_8)
		);
	}
}
