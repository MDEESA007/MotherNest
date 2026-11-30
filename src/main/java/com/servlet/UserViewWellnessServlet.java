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

@WebServlet("/UserViewWellnessServlet")
public class UserViewWellnessServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;

	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		response.setContentType("application/json;charset=UTF-8");
		response.setHeader("Cache-Control", "no-store");
		PrintWriter out = response.getWriter();

		String username = ServletUtils.resolveUsername(request);
		if (username == null) {
			out.print("[]");
			return;
		}

		try (Connection con = DBConnection.getConnection();
			 PreparedStatement ps1 = con.prepareStatement("SELECT pregnancy_week FROM users WHERE username=?")) {
			ps1.setString(1, username);

			int week;
			try (ResultSet rs1 = ps1.executeQuery()) {
				if (!rs1.next()) {
					out.print("[]");
					return;
				}
				week = rs1.getInt("pregnancy_week");
			}

			String weekRange;
			if (week <= 12) {
				weekRange = "1 - 12 Weeks (First Trimester)";
			} else if (week <= 28) {
				weekRange = "13 - 28 Weeks (Second Trimester)";
			} else {
				weekRange = "29 - 40 Weeks (Third Trimester)";
			}

			String sql = "SELECT type, week_range, message FROM wellness_guidance "
					+ "WHERE week_range=? OR week_range='All Weeks' ORDER BY id DESC";
			try (PreparedStatement ps2 = con.prepareStatement(sql)) {
				ps2.setString(1, weekRange);
				try (ResultSet rs2 = ps2.executeQuery()) {
					StringBuilder json = new StringBuilder("[");
					boolean first = true;
					while (rs2.next()) {
						if (!first) {
							json.append(",");
						}
						first = false;
						json.append("{")
							.append("\"type\":\"").append(ServletUtils.escapeJson(rs2.getString("type"))).append("\",")
							.append("\"weekRange\":\"").append(ServletUtils.escapeJson(rs2.getString("week_range"))).append("\",")
							.append("\"message\":\"").append(ServletUtils.escapeJson(rs2.getString("message"))).append("\"")
							.append("}");
					}
					json.append("]");
					out.print(json.toString());
				}
			}
		} catch (Exception e) {
			e.printStackTrace();
			out.print("[]");
		}
	}

	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		doGet(request, response);
	}
}
