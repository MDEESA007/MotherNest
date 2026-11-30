package com.servlet;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet("/AdminAddReminderServlet")
public class AdminAddReminderServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;

	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		response.sendRedirect("admin_add_reminder.html");
	}

	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		if (!ServletUtils.isAdmin(request)) {
			response.sendRedirect("admin_login.html?msg=session_required");
			return;
		}

		request.setCharacterEncoding("UTF-8");
		String type = ServletUtils.trim(request.getParameter("type"));
		String message = ServletUtils.trim(request.getParameter("message"));

		if (ServletUtils.isBlank(type) || ServletUtils.isBlank(message)) {
			response.sendRedirect("admin_add_reminder.html?msg=invalid");
			return;
		}

		String sql = "INSERT INTO reminders (type, message) VALUES (?, ?)";
		try (Connection con = DBConnection.getConnection();
			 PreparedStatement ps = con.prepareStatement(sql)) {

			ps.setString(1, type);
			ps.setString(2, message);
			ps.executeUpdate();

			response.sendRedirect("admin_add_reminder.html?msg=success");
		} catch (Exception e) {
			e.printStackTrace();
			response.sendRedirect("admin_add_reminder.html?msg=error");
		}
	}
}
