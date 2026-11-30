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
		response.setHeader("Cache-Control", "no-store");
		PrintWriter out = response.getWriter();

		HttpSession session = request.getSession(false);
		boolean isAdmin = session != null && Boolean.TRUE.equals(session.getAttribute("isAdmin"));
		String adminUsername = session != null && session.getAttribute("adminUsername") instanceof String
				? (String) session.getAttribute("adminUsername")
				: "";

		String username = ServletUtils.resolveUsername(request);
		if (username == null) {
			out.print("{\"loggedIn\":false,\"isAdmin\":" + isAdmin
					+ ",\"adminUsername\":\"" + ServletUtils.escapeJson(adminUsername) + "\"}");
			return;
		}

		try (Connection con = DBConnection.getConnection();
			 PreparedStatement ps = con.prepareStatement(
				 "SELECT full_name, age, pregnancy_week FROM users WHERE username=?")) {
			ps.setString(1, username);
			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next()) {
					String fullName = rs.getString("full_name");
					int age = rs.getInt("age");
					int week = rs.getInt("pregnancy_week");

					if (session != null) {
						session.setAttribute("username", username);
						session.setAttribute("fullName", fullName);
						session.setAttribute("pregnancyWeek", week);
					}

					out.print("{\"loggedIn\":true"
							+ ",\"username\":\"" + ServletUtils.escapeJson(username) + "\""
							+ ",\"fullName\":\"" + ServletUtils.escapeJson(fullName) + "\""
							+ ",\"age\":" + age
							+ ",\"pregnancyWeek\":" + week
							+ ",\"isAdmin\":" + isAdmin
							+ ",\"adminUsername\":\"" + ServletUtils.escapeJson(adminUsername) + "\"}");
					return;
				}
			}
		} catch (Exception e) {
			e.printStackTrace();
		}

		out.print("{\"loggedIn\":false,\"isAdmin\":" + isAdmin
				+ ",\"adminUsername\":\"" + ServletUtils.escapeJson(adminUsername) + "\"}");
	}
}
