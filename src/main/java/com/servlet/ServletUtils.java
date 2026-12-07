package com.servlet;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

public final class ServletUtils {

	private static final SecureRandom SECURE_RANDOM = new SecureRandom();
	public static final String ROLE_USER = "USER";
	public static final String ROLE_ADMIN = "ADMIN";

	private ServletUtils() {
	}

	public static boolean isBlank(String value) {
		return value == null || value.trim().isEmpty();
	}

	public static String trim(String value) {
		return value == null ? "" : value.trim();
	}

	public static boolean isValidEmail(String email) {
		if (email == null || email.length() > 254) {
			return false;
		}

		int at = email.indexOf('@');
		if (at < 1 || at != email.lastIndexOf('@') || at > 64 || at == email.length() - 1) {
			return false;
		}

		String local = email.substring(0, at);
		String domain = email.substring(at + 1);
		if (local.startsWith(".") || local.endsWith(".") || local.contains("..")
				|| domain.length() > 253) {
			return false;
		}

		for (int i = 0; i < local.length(); i++) {
			char c = local.charAt(i);
			boolean allowed = (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z')
					|| (c >= '0' && c <= '9') || "!#$%&'*+-/=?^_`{|}~.".indexOf(c) >= 0;
			if (!allowed) {
				return false;
			}
		}

		String[] labels = domain.split("\\.", -1);
		if (labels.length < 2) {
			return false;
		}
		for (String label : labels) {
			if (label.isEmpty() || label.length() > 63 || label.startsWith("-") || label.endsWith("-")) {
				return false;
			}
			for (int i = 0; i < label.length(); i++) {
				char c = label.charAt(i);
				if (!((c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z')
						|| (c >= '0' && c <= '9') || c == '-')) {
					return false;
				}
			}
		}
		return true;
	}

	public static String normalizeEmail(String email) {
		return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
	}

	public static String urlEncode(String value) {
		if (value == null) {
			return "";
		}
		try {
			return URLEncoder.encode(value, StandardCharsets.UTF_8.name());
		} catch (UnsupportedEncodingException e) {
			return value;
		}
	}

	public static String escapeHtml(String value) {
		if (value == null) {
			return "";
		}
		StringBuilder sb = new StringBuilder(value.length());
		for (int i = 0; i < value.length(); i++) {
			char c = value.charAt(i);
			switch (c) {
				case '&': sb.append("&amp;"); break;
				case '<': sb.append("&lt;"); break;
				case '>': sb.append("&gt;"); break;
				case '"': sb.append("&quot;"); break;
				case '\'': sb.append("&#39;"); break;
				default: sb.append(c);
			}
		}
		return sb.toString();
	}

	public static String escapeJson(String value) {
		if (value == null) {
			return "";
		}
		StringBuilder sb = new StringBuilder(value.length());
		for (int i = 0; i < value.length(); i++) {
			char c = value.charAt(i);
			switch (c) {
				case '"': sb.append("\\\""); break;
				case '\\': sb.append("\\\\"); break;
				case '\b': sb.append("\\b"); break;
				case '\f': sb.append("\\f"); break;
				case '\n': sb.append("\\n"); break;
				case '\r': sb.append("\\r"); break;
				case '\t': sb.append("\\t"); break;
				default:
					if (c < 0x20) {
						sb.append(String.format("\\u%04x", (int) c));
					} else {
						sb.append(c);
					}
			}
		}
		return sb.toString();
	}

	public static String resolveUsername(HttpServletRequest request) {
		HttpSession session = request.getSession(false);
		if (session != null) {
			Object sessionUser = session.getAttribute("username");
			if (sessionUser instanceof String && !((String) sessionUser).trim().isEmpty()) {
				return ((String) sessionUser).trim();
			}
		}
		return null;
	}

	public static Integer resolveUserId(HttpServletRequest request) {
		HttpSession session = request.getSession(false);
		if (session != null) {
			Object userId = session.getAttribute("userId");
			if (userId instanceof Integer) {
				return (Integer) userId;
			}
		}
		return null;
	}

	public static String resolveRole(HttpServletRequest request) {
		HttpSession session = request.getSession(false);
		if (session != null) {
			Object role = session.getAttribute("role");
			if (role instanceof String) {
				return (String) role;
			}
		}
		return null;
	}

	public static boolean isUser(HttpServletRequest request) {
		HttpSession session = request.getSession(false);
		return session != null
				&& ROLE_USER.equals(session.getAttribute("role"))
				&& resolveUserId(request) != null
				&& resolveUsername(request) != null;
	}

	public static boolean isAdmin(HttpServletRequest request) {
		HttpSession session = request.getSession(false);
		return session != null
				&& ROLE_ADMIN.equals(session.getAttribute("role"))
				&& Boolean.TRUE.equals(session.getAttribute("isAdmin"));
	}

	public static String getOrCreateCsrfToken(HttpSession session) {
		if (session == null) {
			return "";
		}
		Object existing = session.getAttribute("csrfToken");
		if (existing instanceof String && !((String) existing).isEmpty()) {
			return (String) existing;
		}
		byte[] bytes = new byte[32];
		SECURE_RANDOM.nextBytes(bytes);
		String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
		session.setAttribute("csrfToken", token);
		return token;
	}

	public static boolean isValidCsrf(HttpServletRequest request) {
		HttpSession session = request.getSession(false);
		if (session == null) {
			return false;
		}
		Object expectedObj = session.getAttribute("csrfToken");
		if (!(expectedObj instanceof String) || ((String) expectedObj).isEmpty()) {
			return false;
		}
		String expected = (String) expectedObj;
		String provided = trim(request.getHeader("X-CSRF-Token"));
		if (provided.isEmpty()) {
			provided = trim(request.getParameter("csrfToken"));
		}
		if (provided.isEmpty()) {
			return false;
		}
		return MessageDigest.isEqual(
				expected.getBytes(StandardCharsets.UTF_8),
				provided.getBytes(StandardCharsets.UTF_8)
		);
	}

	public static void applyNoCacheHeaders(HttpServletResponse response) {
		response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
		response.setHeader("Pragma", "no-cache");
		response.setDateHeader("Expires", 0);
	}

	public static boolean isHttpsRequest(HttpServletRequest request) {
		if (request.isSecure()) {
			return true;
		}
		String proto = request.getHeader("X-Forwarded-Proto");
		return proto != null && "https".equalsIgnoreCase(proto.trim());
	}

	public static void writeSessionCookie(HttpServletRequest request, HttpServletResponse response, String sessionId, int maxAgeSeconds) {
		String contextPath = request.getContextPath();
		String cookiePath = (contextPath == null || contextPath.isEmpty()) ? "/" : contextPath;
		StringBuilder sb = new StringBuilder();
		sb.append("JSESSIONID=").append(sessionId == null ? "" : sessionId);
		sb.append("; Path=").append(cookiePath);
		sb.append("; HttpOnly; SameSite=Lax");
		if (maxAgeSeconds >= 0) {
			sb.append("; Max-Age=").append(maxAgeSeconds);
		}
		if (isHttpsRequest(request)) {
			sb.append("; Secure");
		}
		response.setHeader("Set-Cookie", sb.toString());
	}
}
