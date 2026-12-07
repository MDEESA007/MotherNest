package com.servlet;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@WebServlet("/Login_Servlet")
public class Login_Servlet extends HttpServlet {
	private static final long serialVersionUID = 1L;

	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		response.sendRedirect("login.html");
	}

	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		request.setCharacterEncoding("UTF-8");
		ServletUtils.applyNoCacheHeaders(response);

		String username = ServletUtils.trim(request.getParameter("username"));
		if (username.indexOf('@') >= 0) {
			username = ServletUtils.normalizeEmail(username);
		}
		String pass = request.getParameter("password");

		if (ServletUtils.isBlank(username) || ServletUtils.isBlank(pass)) {
			response.sendRedirect("login.html?msg=invalid");
			return;
		}

		String query = "SELECT id, full_name, username, password, pregnancy_week, role FROM users WHERE username=?";
		try (Connection con = DBConnection.getConnection();
			 PreparedStatement ps = con.prepareStatement(query)) {

			ps.setString(1, username);

			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next()) {
					int userId = rs.getInt("id");
					String fullName = rs.getString("full_name");
					String dbUsername = rs.getString("username");
					String storedPassword = rs.getString("password");
					int week = rs.getInt("pregnancy_week");
					String dbRole = rs.getString("role");

					if (!PasswordUtils.verifyPassword(pass, storedPassword)) {
						response.sendRedirect("login.html?msg=invalid");
						return;
					}

					// Safely migrate legacy plain-text password to BCrypt hash if encountered
					if (!PasswordUtils.isBcryptHash(storedPassword)) {
						String upgradedHash = PasswordUtils.hashPassword(pass);
						try (PreparedStatement up = con.prepareStatement(
								"UPDATE users SET password=? WHERE id=? AND password=?")) {
							up.setString(1, upgradedHash);
							up.setInt(2, userId);
							up.setString(3, storedPassword);
							if (up.executeUpdate() != 1) {
								response.sendRedirect("login.html?msg=invalid");
								return;
							}
						}
					}

					// Do not allow privilege escalation via user login
					String effectiveRole = ServletUtils.ROLE_USER;
					if (ServletUtils.ROLE_ADMIN.equalsIgnoreCase(dbRole)) {
						response.sendRedirect("admin_login.html?msg=session_required");
						return;
					}

					// Prevent session fixation by invalidating any prior session before creating a new one
					HttpSession oldSession = request.getSession(false);
					if (oldSession != null) {
						oldSession.invalidate();
					}
					HttpSession session = request.getSession(true);
					session.setAttribute("userId", userId);
					session.setAttribute("username", dbUsername);
					session.setAttribute("fullName", fullName);
					session.setAttribute("pregnancyWeek", week);
					session.setAttribute("role", effectiveRole);
					session.removeAttribute("isAdmin");
					session.removeAttribute("adminUsername");
					ServletUtils.getOrCreateCsrfToken(session);
					ServletUtils.writeSessionCookie(request, response, session.getId(), -1);

					response.sendRedirect("user_dashboard.html");
				} else {
					response.sendRedirect("login.html?msg=invalid");
				}
			}
		} catch (Exception ex) {
			System.err.println("[Login_Servlet] Login error: " + ex.getClass().getSimpleName());
			response.sendRedirect("login.html?msg=error");
		}
	}
}
