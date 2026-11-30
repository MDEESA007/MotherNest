package com.servlet;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet("/SymptomServlet")
public class SymptomServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;

	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		String action = request.getParameter("action");
		if (!"history".equalsIgnoreCase(action)) {
			response.sendRedirect("symptom.html");
			return;
		}

		response.setContentType("application/json;charset=UTF-8");
		response.setHeader("Cache-Control", "no-store");
		PrintWriter out = response.getWriter();

		String username = ServletUtils.resolveUsername(request);
		if (username == null) {
			out.print("[]");
			return;
		}

		String sql = "SELECT nausea, fatigue, pain, mood, created_at FROM symptoms WHERE username=? ORDER BY id DESC LIMIT 10";
		try (Connection con = DBConnection.getConnection();
			 PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setString(1, username);
			try (ResultSet rs = ps.executeQuery()) {
				StringBuilder json = new StringBuilder("[");
				boolean first = true;
				SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm");
				while (rs.next()) {
					if (!first) {
						json.append(",");
					}
					first = false;
					Timestamp ts = rs.getTimestamp("created_at");
					String dateStr = ts != null ? fmt.format(ts) : "";
					String pain = rs.getString("pain");

					json.append("{")
						.append("\"nausea\":\"").append(ServletUtils.escapeJson(rs.getString("nausea"))).append("\",")
						.append("\"fatigue\":\"").append(ServletUtils.escapeJson(rs.getString("fatigue"))).append("\",")
						.append("\"pain\":\"").append(ServletUtils.escapeJson(pain == null ? "" : pain)).append("\",")
						.append("\"mood\":\"").append(ServletUtils.escapeJson(rs.getString("mood"))).append("\",")
						.append("\"date\":\"").append(ServletUtils.escapeJson(dateStr)).append("\"")
						.append("}");
				}
				json.append("]");
				out.print(json.toString());
			}
		} catch (Exception e) {
			e.printStackTrace();
			out.print("[]");
		}
	}

	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		request.setCharacterEncoding("UTF-8");
		String username = ServletUtils.resolveUsername(request);
		if (username == null) {
			response.sendRedirect("login.html?msg=session_required");
			return;
		}

		String nausea = ServletUtils.trim(request.getParameter("nausea"));
		String fatigue = ServletUtils.trim(request.getParameter("fatigue"));
		String pain = ServletUtils.trim(request.getParameter("pain"));
		String mood = ServletUtils.trim(request.getParameter("mood"));

		if (ServletUtils.isBlank(nausea) || ServletUtils.isBlank(fatigue) || ServletUtils.isBlank(mood)) {
			response.sendRedirect("symptom.html?msg=invalid&username=" + ServletUtils.urlEncode(username));
			return;
		}

		String sql = "INSERT INTO symptoms (username, nausea, fatigue, pain, mood) VALUES (?, ?, ?, ?, ?)";
		try (Connection con = DBConnection.getConnection();
			 PreparedStatement ps = con.prepareStatement(sql)) {

			ps.setString(1, username);
			ps.setString(2, nausea);
			ps.setString(3, fatigue);
			ps.setString(4, pain);
			ps.setString(5, mood);
			ps.executeUpdate();

			response.sendRedirect(
				"user_dashboard.html?msg=symptom_saved&username=" + ServletUtils.urlEncode(username)
			);
		} catch (Exception e) {
			e.printStackTrace();
			response.sendRedirect("symptom.html?msg=error&username=" + ServletUtils.urlEncode(username));
		}
	}
}
