package com.servlet;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet("/Register_Servlet")
public class Register_Servlet extends HttpServlet {
	private static final long serialVersionUID = 1L;

	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		response.sendRedirect("register.html");
	}

	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		request.setCharacterEncoding("UTF-8");

		String fullName = ServletUtils.trim(request.getParameter("full_name"));
		String ageStr = ServletUtils.trim(request.getParameter("age"));
		String username = ServletUtils.normalizeEmail(request.getParameter("username"));
		String password = request.getParameter("password");
		String pregnancyWeekStr = ServletUtils.trim(request.getParameter("pregnancy_week"));

		if (ServletUtils.isBlank(fullName) || !ServletUtils.isValidEmail(username)) {
			response.sendRedirect("register.html?msg=invalid");
			return;
		}

		if (!PasswordUtils.isValidNewPassword(password)) {
			response.sendRedirect("register.html?msg=weak_password");
			return;
		}

		try {
			int age = Integer.parseInt(ageStr);
			int pregnancyWeek = Integer.parseInt(pregnancyWeekStr);

			if (age < 15 || age > 65 || pregnancyWeek < 1 || pregnancyWeek > 40) {
				response.sendRedirect("register.html?msg=range");
				return;
			}

			String hashedPassword = PasswordUtils.hashPassword(password);

			try (Connection conn = DBConnection.getConnection()) {
				try (PreparedStatement check = conn.prepareStatement("SELECT id FROM users WHERE LOWER(username)=?")) {
					check.setString(1, username);
					try (ResultSet rs = check.executeQuery()) {
						if (rs.next()) {
							response.sendRedirect("register.html?msg=exists");
							return;
						}
					}
				}

				String sql = "INSERT INTO users (full_name, age, username, password, pregnancy_week, role) VALUES (?, ?, ?, ?, ?, 'USER')";
				try (PreparedStatement stmt = conn.prepareStatement(sql)) {
					stmt.setString(1, fullName);
					stmt.setInt(2, age);
					stmt.setString(3, username);
					stmt.setString(4, hashedPassword);
					stmt.setInt(5, pregnancyWeek);

					try {
						int rows = stmt.executeUpdate();
						if (rows > 0) {
							response.sendRedirect("login.html?msg=registered");
						} else {
							response.sendRedirect("register.html?msg=error");
						}
					} catch (SQLException e) {
						if ("23000".equals(e.getSQLState()) && e.getErrorCode() == 1062) {
							response.sendRedirect("register.html?msg=exists");
							return;
						}
						throw e;
					}
				}
			}
		} catch (NumberFormatException e) {
			response.sendRedirect("register.html?msg=invalid");
		} catch (Exception e) {
			System.err.println("[Register_Servlet] Registration failed: " + e.getClass().getSimpleName());
			response.sendRedirect("register.html?msg=error");
		}
	}
}
