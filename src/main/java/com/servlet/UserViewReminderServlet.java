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

@WebServlet("/UserViewReminderServlet")
public class UserViewReminderServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;

	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		String username = ServletUtils.resolveUsername(request);
		if (username == null) {
			response.sendRedirect("login.html?msg=session_required");
			return;
		}

		response.setContentType("text/html;charset=UTF-8");
		PrintWriter out = response.getWriter();

		out.println("<!DOCTYPE html>");
		out.println("<html lang='en'><head>");
		out.println("<meta charset='UTF-8'>");
		out.println("<meta name='viewport' content='width=device-width, initial-scale=1.0'>");
		out.println("<title>MotherNest | Reminders</title>");
		out.println("<link rel='stylesheet' href='https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.5.0/css/all.min.css'>");
		out.println("<style>");
		out.println("*{box-sizing:border-box;font-family:'Segoe UI',sans-serif;}");
		out.println("body{margin:0;min-height:100vh;background:linear-gradient(135deg,#fde4ec,#fff);padding:30px 16px;}");
		out.println(".container{max-width:900px;margin:20px auto;padding:20px;}");
		out.println("h2{text-align:center;color:#e91e63;margin-bottom:8px;}");
		out.println(".sub{text-align:center;color:#666;margin-bottom:30px;font-size:14px;}");
		out.println(".cards{display:grid;grid-template-columns:repeat(auto-fit,minmax(250px,1fr));gap:22px;}");
		out.println(".card{background:#fff;padding:24px;border-radius:20px;box-shadow:0 15px 35px rgba(233,30,99,0.16);transition:0.25s;}");
		out.println(".card:hover{transform:translateY(-4px);}");
		out.println(".card i{font-size:30px;color:#e91e63;margin-bottom:12px;}");
		out.println(".card h4{margin:0 0 8px 0;color:#333;}");
		out.println(".card p{font-size:14px;color:#555;line-height:1.5;margin:0 0 10px 0;}");
		out.println(".date{font-size:12px;color:#999;}");
		out.println(".empty{background:#fff;padding:30px;border-radius:16px;text-align:center;color:#777;box-shadow:0 10px 25px rgba(0,0,0,0.06);}");
		out.println(".back{text-align:center;margin-top:32px;}");
		out.println(".back a{display:inline-block;padding:10px 24px;border-radius:25px;border:2px solid #e91e63;text-decoration:none;color:#e91e63;font-weight:600;background:#fff;}");
		out.println(".back a:hover{background:#e91e63;color:#fff;}");
		out.println("</style>");
		out.println("</head><body>");

		out.println("<div class='container'>");
		out.println("<h2>Your Health Reminders</h2>");
		out.println("<p class='sub'>Stay on top of hydration, prenatal visits, and supplements</p>");
		out.println("<div class='cards'>");

		boolean hasRows = false;
		SimpleDateFormat fmt = new SimpleDateFormat("MMM dd, yyyy");

		String sql = "SELECT type, message, created_at FROM reminders WHERE user_id IS NULL ORDER BY id DESC";
		try (Connection con = DBConnection.getConnection();
			 PreparedStatement ps = con.prepareStatement(sql);
			 ResultSet rs = ps.executeQuery()) {

			while (rs.next()) {
				hasRows = true;
				String type = ServletUtils.trim(rs.getString("type"));
				String msg = ServletUtils.trim(rs.getString("message"));
				Timestamp ts = rs.getTimestamp("created_at");
				String dateStr = ts != null ? fmt.format(ts) : "";

				String lower = type.toLowerCase();
				String icon = "fa-bell";
				if (lower.contains("water") || lower.contains("hydrat")) {
					icon = "fa-glass-water";
				} else if (lower.contains("doctor") || lower.contains("visit")) {
					icon = "fa-user-doctor";
				} else if (lower.contains("medicine") || lower.contains("vitamin") || lower.contains("pill")) {
					icon = "fa-pills";
				}

				out.println(
					"<div class='card'>"
					+ "<i class='fa-solid " + icon + "'></i>"
					+ "<h4>" + ServletUtils.escapeHtml(type) + "</h4>"
					+ "<p>" + ServletUtils.escapeHtml(msg) + "</p>"
					+ (dateStr.isEmpty() ? "" : "<div class='date'>Added " + ServletUtils.escapeHtml(dateStr) + "</div>")
					+ "</div>"
				);
			}
		} catch (Exception e) {
			e.printStackTrace();
			out.println("<div class='empty'>Unable to load reminders right now. Please try again later.</div>");
			hasRows = true;
		}

		if (!hasRows) {
			out.println("<div class='empty'>No reminders have been added yet.</div>");
		}

		out.println("</div>");
		out.println("<div class='back'>");
		out.println("<a href='user_dashboard.html?username=" + ServletUtils.urlEncode(username) + "'><i class='fa fa-arrow-left'></i> Back to Dashboard</a>");
		out.println("</div>");
		out.println("</div>");
		out.println("</body></html>");
	}

	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		doGet(request, response);
	}
}
