package com.servlet;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet("/AdminAddWellnessServlet")
public class AdminAddWellnessServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;

	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		response.sendRedirect("admin_add_wellness.html");
	}

	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		if (!ServletUtils.isAdmin(request)) {
			response.sendRedirect("admin_login.html?msg=session_required");
			return;
		}

		request.setCharacterEncoding("UTF-8");
		String type = ServletUtils.trim(request.getParameter("type"));
		String weekRange = ServletUtils.trim(request.getParameter("week_range"));
		String message = ServletUtils.trim(request.getParameter("message"));

		if (ServletUtils.isBlank(type) || ServletUtils.isBlank(weekRange) || ServletUtils.isBlank(message)) {
			response.sendRedirect("admin_add_wellness.html?msg=invalid");
			return;
		}

		String sql = "INSERT INTO wellness_guidance (type, week_range, message) VALUES (?, ?, ?)";
		try (Connection con = DBConnection.getConnection();
			 PreparedStatement ps = con.prepareStatement(sql)) {

			ps.setString(1, type);
			ps.setString(2, weekRange);
			ps.setString(3, message);
			ps.executeUpdate();

			response.sendRedirect("admin_add_wellness.html?msg=success");
		} catch (Exception e) {
			e.printStackTrace();
			response.sendRedirect("admin_add_wellness.html?msg=error");
		}
	}
}
