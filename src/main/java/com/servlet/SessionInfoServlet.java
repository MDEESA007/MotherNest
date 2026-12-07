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

@WebServlet("/SessionInfoServlet")
public class SessionInfoServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;

	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		response.setContentType("application/json;charset=UTF-8");
		ServletUtils.applyNoCacheHeaders(response);
		PrintWriter out = response.getWriter();

		HttpSession session = request.getSession(false);
		if (session == null) {
			out.print("{\"loggedIn\":false,\"isAdmin\":false,\"role\":\"GUEST\"}");
			return;
		}

		String csrfToken = ServletUtils.getOrCreateCsrfToken(session);

		if (ServletUtils.isAdmin(request)) {
			String adminUsername = session.getAttribute("adminUsername") instanceof String
					? (String) session.getAttribute("adminUsername")
					: "";
			out.print("{\"loggedIn\":false"
					+ ",\"isAdmin\":true"
					+ ",\"role\":\"ADMIN\""
					+ ",\"adminUsername\":\"" + ServletUtils.escapeJson(adminUsername) + "\""
					+ ",\"csrfToken\":\"" + ServletUtils.escapeJson(csrfToken) + "\"}");
			return;
		}

		if (!ServletUtils.isUser(request)) {
			out.print("{\"loggedIn\":false,\"isAdmin\":false,\"role\":\"GUEST\"}");
			return;
		}

		Integer userId = ServletUtils.resolveUserId(request);
		String username = ServletUtils.resolveUsername(request);

		try (Connection con = DBConnection.getConnection();
			 PreparedStatement ps = con.prepareStatement(
				 "SELECT full_name, age, pregnancy_week, role FROM users WHERE id=? AND username=?")) {
			ps.setInt(1, userId);
			ps.setString(2, username);
			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next()) {
					String fullName = rs.getString("full_name");
					int age = rs.getInt("age");
					int week = rs.getInt("pregnancy_week");
					String role = rs.getString("role");

					session.setAttribute("fullName", fullName);
					session.setAttribute("pregnancyWeek", week);

					out.print("{\"loggedIn\":true"
							+ ",\"userId\":" + userId
							+ ",\"username\":\"" + ServletUtils.escapeJson(username) + "\""
							+ ",\"fullName\":\"" + ServletUtils.escapeJson(fullName) + "\""
							+ ",\"age\":" + age
							+ ",\"pregnancyWeek\":" + week
							+ ",\"role\":\"" + ServletUtils.escapeJson(role) + "\""
							+ ",\"isAdmin\":false"
							+ ",\"csrfToken\":\"" + ServletUtils.escapeJson(csrfToken) + "\"}");
					return;
				}
			}
		} catch (Exception e) {
			System.err.println("[SessionInfoServlet] Error: " + e.getClass().getSimpleName());
		}

		out.print("{\"loggedIn\":false,\"isAdmin\":false,\"role\":\"GUEST\"}");
	}
}
