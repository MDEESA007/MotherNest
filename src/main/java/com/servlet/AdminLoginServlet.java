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

@WebServlet("/AdminLoginServlet")
public class AdminLoginServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;

	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		response.sendRedirect("admin_login.html");
	}

	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		request.setCharacterEncoding("UTF-8");
		ServletUtils.applyNoCacheHeaders(response);

		String username = ServletUtils.trim(request.getParameter("username"));
		String password = request.getParameter("password");

		if (ServletUtils.isBlank(username) || ServletUtils.isBlank(password)) {
			response.sendRedirect("admin_login.html?msg=invalid");
			return;
		}

		String sql = "SELECT id, username, password, role FROM admin WHERE username=?";
		try (Connection con = DBConnection.getConnection();
			 PreparedStatement ps = con.prepareStatement(sql)) {

			ps.setString(1, username);

			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next()) {
					int adminId = rs.getInt("id");
					String adminUsername = rs.getString("username");
					String storedPassword = rs.getString("password");
					String role = rs.getString("role");

					if (!PasswordUtils.verifyPassword(password, storedPassword)
							|| !ServletUtils.ROLE_ADMIN.equalsIgnoreCase(role)) {
						response.sendRedirect("admin_login.html?msg=invalid");
						return;
					}

					// Safely migrate legacy plain-text admin password to BCrypt hash if encountered
					if (!PasswordUtils.isBcryptHash(storedPassword)) {
						String upgradedHash = PasswordUtils.hashPassword(password);
						try (PreparedStatement up = con.prepareStatement(
								"UPDATE admin SET password=? WHERE id=? AND password=?")) {
							up.setString(1, upgradedHash);
							up.setInt(2, adminId);
							up.setString(3, storedPassword);
							if (up.executeUpdate() != 1) {
								response.sendRedirect("admin_login.html?msg=invalid");
								return;
							}
						}
					}

					// Prevent session fixation
					HttpSession oldSession = request.getSession(false);
					if (oldSession != null) {
						oldSession.invalidate();
					}
					HttpSession session = request.getSession(true);
					session.setAttribute("adminId", adminId);
					session.setAttribute("adminUsername", adminUsername);
					session.setAttribute("role", ServletUtils.ROLE_ADMIN);
					session.setAttribute("isAdmin", Boolean.TRUE);
					session.removeAttribute("userId");
					session.removeAttribute("username");
					ServletUtils.getOrCreateCsrfToken(session);
					ServletUtils.writeSessionCookie(request, response, session.getId(), -1);

					response.sendRedirect("admin_dashboard.html");
				} else {
					response.sendRedirect("admin_login.html?msg=invalid");
				}
			}
		} catch (Exception e) {
			System.err.println("[AdminLoginServlet] Admin login error: " + e.getClass().getSimpleName());
			response.sendRedirect("admin_login.html?msg=error");
		}
	}
}
