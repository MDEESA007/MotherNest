package com.servlet;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@WebServlet("/ChangePasswordServlet")
public class ChangePasswordServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;

	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		request.setCharacterEncoding("UTF-8");
		response.setContentType("application/json;charset=UTF-8");
		ServletUtils.applyNoCacheHeaders(response);
		PrintWriter out = response.getWriter();

		HttpSession session = request.getSession(false);
		if (session == null) {
			response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
			out.print("{\"error\":\"Authentication required.\"}");
			return;
		}

		String currentPassword = request.getParameter("currentPassword");
		String newPassword = request.getParameter("newPassword");
		String confirmPassword = request.getParameter("confirmPassword");

		if (ServletUtils.isBlank(currentPassword) || ServletUtils.isBlank(newPassword)) {
			response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
			out.print("{\"error\":\"Current and new passwords are required.\"}");
			return;
		}

		if (confirmPassword != null && !newPassword.equals(confirmPassword)) {
			response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
			out.print("{\"error\":\"New password and confirmation do not match.\"}");
			return;
		}

		if (!PasswordUtils.isValidNewPassword(newPassword)) {
			response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
			out.print("{\"error\":\"New password must be 8 to 72 characters and include at least one letter and one number.\"}");
			return;
		}

		boolean isAdmin = ServletUtils.isAdmin(request);
		boolean isUser = ServletUtils.isUser(request);
		if (!isAdmin && !isUser) {
			response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
			out.print("{\"error\":\"Authentication required.\"}");
			return;
		}

		String table = isAdmin ? "admin" : "users";
		Integer accountId = isAdmin
				? (session.getAttribute("adminId") instanceof Integer ? (Integer) session.getAttribute("adminId") : null)
				: ServletUtils.resolveUserId(request);

		if (accountId == null) {
			response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
			out.print("{\"error\":\"Session invalid.\"}");
			return;
		}

		try (Connection con = DBConnection.getConnection()) {
			String storedHash = null;
			try (PreparedStatement ps = con.prepareStatement("SELECT password FROM " + table + " WHERE id=?")) {
				ps.setInt(1, accountId);
				try (ResultSet rs = ps.executeQuery()) {
					if (rs.next()) {
						storedHash = rs.getString("password");
					}
				}
			}

			if (storedHash == null || !PasswordUtils.verifyPassword(currentPassword, storedHash)) {
				response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
				out.print("{\"error\":\"Current password is incorrect.\"}");
				return;
			}

			String newHash = PasswordUtils.hashPassword(newPassword);
			try (PreparedStatement up = con.prepareStatement("UPDATE " + table + " SET password=? WHERE id=?")) {
				up.setString(1, newHash);
				up.setInt(2, accountId);
				up.executeUpdate();
			}

			out.print("{\"success\":true,\"message\":\"Password updated securely.\"}");
		} catch (Exception e) {
			System.err.println("[ChangePasswordServlet] Error: " + e.getClass().getSimpleName());
			response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
			out.print("{\"error\":\"Unable to update password right now.\"}");
		}
	}
}
