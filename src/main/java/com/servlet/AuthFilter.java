package com.servlet;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

public class AuthFilter implements Filter {

	private static final Set<String> ADMIN_PATHS = new HashSet<>(Arrays.asList(
			"/admin_dashboard.html",
			"/admin_add_wellness.html",
			"/admin_add_reminder.html",
			"/admin_view_users.html",
			"/admin_view_symptoms.html",
			"/ViewUsersServlet",
			"/AdminViewSymptomsServlet",
			"/AdminAddWellnessServlet",
			"/AdminAddReminderServlet"
	));

	private static final Set<String> USER_PATHS = new HashSet<>(Arrays.asList(
			"/user_dashboard.html",
			"/week.html",
			"/symptom.html",
			"/ai_analysis.html",
			"/user_wellness.html",
			"/user_reminders.html",
			"/PregnancyWeekServlet",
			"/UpdateWeekServlet",
			"/SymptomServlet",
			"/AIAnalysisServlet",
			"/UserViewReminderServlet",
			"/UserViewWellnessServlet",
			"/ReminderServlet"
	));

	private static final Set<String> SHARED_AUTH_PATHS = new HashSet<>(Arrays.asList(
			"/ChangePasswordServlet"
	));

	private static final Set<String> CSRF_PROTECTED_PATHS = new HashSet<>(Arrays.asList(
			"/UpdateWeekServlet",
			"/SymptomServlet",
			"/ReminderServlet",
			"/ChangePasswordServlet",
			"/AdminAddWellnessServlet",
			"/AdminAddReminderServlet"
	));

	@Override
	public void init(FilterConfig filterConfig) throws ServletException {
	}

	@Override
	public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
			throws IOException, ServletException {
		HttpServletRequest req = (HttpServletRequest) request;
		HttpServletResponse res = (HttpServletResponse) response;

		String servletPath = req.getServletPath();
		String pathInfo = req.getPathInfo();
		String path = (servletPath == null ? "" : servletPath) + (pathInfo == null ? "" : pathInfo);
		String ctx = req.getContextPath() == null ? "" : req.getContextPath();

		// Basic security response headers
		res.setHeader("X-Content-Type-Options", "nosniff");
		res.setHeader("X-Frame-Options", "SAMEORIGIN");

		boolean isAdminRoute = ADMIN_PATHS.contains(path);
		boolean isUserRoute = USER_PATHS.contains(path);
		boolean isSharedAuthRoute = SHARED_AUTH_PATHS.contains(path);
		boolean isAdmin = ServletUtils.isAdmin(req);
		boolean isUser = ServletUtils.isUser(req);

		if ((isAdminRoute || isUserRoute || isSharedAuthRoute) && (isAdmin || isUser)) {
			try {
				if ((isAdmin && !hasCurrentDatabaseRole(req, ServletUtils.ROLE_ADMIN))
						|| (isUser && !hasCurrentDatabaseRole(req, ServletUtils.ROLE_USER))) {
					HttpSession session = req.getSession(false);
					if (session != null) {
						session.invalidate();
					}
					isAdmin = false;
					isUser = false;
				}
			} catch (SQLException e) {
				System.err.println("[AuthFilter] Role verification failed: " + e.getClass().getSimpleName());
				ServletUtils.applyNoCacheHeaders(res);
				if (isApiRequest(req, path)) {
					sendJsonError(res, HttpServletResponse.SC_SERVICE_UNAVAILABLE,
							"Unable to verify authorization right now.");
				} else {
					res.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
				}
				return;
			}
		}

		if (isAdminRoute) {
			ServletUtils.applyNoCacheHeaders(res);
			if (!isAdmin) {
				if (isUser) {
					sendForbidden(req, res, "Admin privileges are required to access this resource.", ctx + "/user_dashboard.html");
				} else if (isApiRequest(req, path)) {
					sendJsonError(res, HttpServletResponse.SC_UNAUTHORIZED, "Admin authentication required.");
				} else {
					res.sendRedirect(ctx + "/admin_login.html?msg=session_required");
				}
				return;
			}
		} else if (isUserRoute) {
			ServletUtils.applyNoCacheHeaders(res);
			if (!isUser) {
				if (isApiRequest(req, path)) {
					int code = isAdmin
							? HttpServletResponse.SC_FORBIDDEN
							: HttpServletResponse.SC_UNAUTHORIZED;
					sendJsonError(res, code, "Mother authentication required.");
				} else {
					res.sendRedirect(ctx + "/login.html?msg=session_required");
				}
				return;
			}
		} else if (isSharedAuthRoute) {
			ServletUtils.applyNoCacheHeaders(res);
			if (!isUser && !isAdmin) {
				sendJsonError(res, HttpServletResponse.SC_UNAUTHORIZED, "Authentication required.");
				return;
			}
		}

		// CSRF check for all authenticated state-changing requests
		String method = req.getMethod();
		boolean isMutating = "POST".equalsIgnoreCase(method)
				|| "PUT".equalsIgnoreCase(method)
				|| "DELETE".equalsIgnoreCase(method);
		if (isMutating && CSRF_PROTECTED_PATHS.contains(path)) {
			if (!ServletUtils.isValidCsrf(req)) {
				if (isApiRequest(req, path)) {
					sendJsonError(res, HttpServletResponse.SC_FORBIDDEN, "Invalid or missing CSRF token.");
				} else {
					String fallbackLink = isAdminRoute ? (ctx + "/admin_dashboard.html") : (ctx + "/user_dashboard.html");
					sendForbidden(req, res, "Security check failed (invalid or missing CSRF token). Please refresh and try again.", fallbackLink);
				}
				return;
			}
		}

		chain.doFilter(request, response);
	}

	private static boolean hasCurrentDatabaseRole(HttpServletRequest request, String expectedRole)
			throws SQLException {
		HttpSession session = request.getSession(false);
		if (session == null) {
			return false;
		}

		Object accountId = session.getAttribute(
				ServletUtils.ROLE_ADMIN.equals(expectedRole) ? "adminId" : "userId");
		if (!(accountId instanceof Integer) || ((Integer) accountId) <= 0) {
			return false;
		}

		String table = ServletUtils.ROLE_ADMIN.equals(expectedRole) ? "admin" : "users";
		try (Connection connection = DBConnection.getConnection();
			 PreparedStatement statement = connection.prepareStatement(
					 "SELECT role FROM " + table + " WHERE id=?")) {
			statement.setInt(1, (Integer) accountId);
			try (ResultSet result = statement.executeQuery()) {
				return result.next() && expectedRole.equalsIgnoreCase(result.getString("role"));
			}
		}
	}

	@Override
	public void destroy() {
	}

	private static boolean isApiRequest(HttpServletRequest req, String path) {
		if ("/ReminderServlet".equals(path)
				|| "/UserViewWellnessServlet".equals(path)
				|| "/ChangePasswordServlet".equals(path)) {
			return true;
		}
		if ("/SymptomServlet".equals(path) && "history".equalsIgnoreCase(req.getParameter("action"))) {
			return true;
		}
		String accept = req.getHeader("Accept");
		if (accept != null && accept.contains("application/json")) {
			return true;
		}
		String xrw = req.getHeader("X-Requested-With");
		return "XMLHttpRequest".equalsIgnoreCase(xrw);
	}

	private static void sendJsonError(HttpServletResponse res, int status, String message) throws IOException {
		res.setStatus(status);
		res.setContentType("application/json;charset=UTF-8");
		PrintWriter out = res.getWriter();
		out.print("{\"error\":\"" + ServletUtils.escapeJson(message) + "\"}");
	}

	private static void sendForbidden(HttpServletRequest req, HttpServletResponse res, String message, String backUrl)
			throws IOException {
		if (isApiRequest(req, req.getServletPath())) {
			sendJsonError(res, HttpServletResponse.SC_FORBIDDEN, message);
			return;
		}
		res.setStatus(HttpServletResponse.SC_FORBIDDEN);
		res.setContentType("text/html;charset=UTF-8");
		PrintWriter out = res.getWriter();
		out.println("<!DOCTYPE html><html lang='en'><head><meta charset='UTF-8'><title>403 Forbidden | MotherNest</title>");
		out.println("<style>body{font-family:'Segoe UI',sans-serif;background:linear-gradient(135deg,#fde4ec,#fff);min-height:100vh;display:flex;align-items:center;justify-content:center;margin:0;padding:20px;}");
		out.println(".box{background:#fff;padding:36px;border-radius:20px;max-width:440px;text-align:center;box-shadow:0 18px 40px rgba(156,39,176,0.18);}");
		out.println("h2{color:#c62828;margin-top:0;}p{color:#555;line-height:1.6;}a{display:inline-block;margin-top:16px;padding:10px 24px;border-radius:25px;background:#e91e63;color:#fff;text-decoration:none;font-weight:600;}</style></head>");
		out.println("<body><div class='box'><h2>403 - Access Denied</h2><p>" + ServletUtils.escapeHtml(message) + "</p>");
		out.println("<a href='" + ServletUtils.escapeHtml(backUrl) + "'>Go Back</a></div></body></html>");
	}
}
