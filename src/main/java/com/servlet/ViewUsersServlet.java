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

@WebServlet("/ViewUsersServlet")
public class ViewUsersServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;

	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		if (!ServletUtils.isAdmin(request)) {
			response.sendRedirect("admin_login.html?msg=session_required");
			return;
		}

		response.setContentType("text/html;charset=UTF-8");
		PrintWriter out = response.getWriter();

		out.println("<!DOCTYPE html>");
		out.println("<html lang='en'>");
		out.println("<head>");
		out.println("<meta charset='UTF-8'>");
		out.println("<title>MotherNest | Registered Mothers</title>");
		out.println("<meta name='viewport' content='width=device-width, initial-scale=1.0'>");
		out.println("<link rel='stylesheet' href='https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.5.0/css/all.min.css'>");
		out.println("<style>");
		out.println("*{box-sizing:border-box;font-family:'Segoe UI',sans-serif;}");
		out.println("body{margin:0;min-height:100vh;background:linear-gradient(135deg,#fde4ec,#fff);padding:30px 16px;}");
		out.println(".container{max-width:960px;margin:20px auto;background:#fff;padding:30px;border-radius:20px;box-shadow:0 20px 40px rgba(233,30,99,0.2);overflow-x:auto;}");
		out.println("h2{text-align:center;color:#9c27b0;margin-bottom:24px;}");
		out.println("table{width:100%;border-collapse:collapse;min-width:600px;}");
		out.println("thead{background:#9c27b0;color:#fff;}");
		out.println("th,td{padding:12px 10px;text-align:center;font-size:14px;border-bottom:1px solid #f0e6f6;}");
		out.println("tbody tr:nth-child(even){background:#f6f0fa;}");
		out.println("tbody tr:hover{background:#fde4ec;}");
		out.println(".badge{display:inline-block;padding:4px 10px;border-radius:12px;background:#f3e5f5;color:#7b1fa2;font-weight:600;font-size:12px;}");
		out.println(".back{text-align:center;margin-top:24px;}");
		out.println(".back a{display:inline-block;padding:10px 24px;border-radius:25px;border:2px solid #9c27b0;text-decoration:none;color:#9c27b0;font-weight:600;}");
		out.println(".back a:hover{background:#9c27b0;color:#fff;}");
		out.println("</style>");
		out.println("</head>");
		out.println("<body>");
		out.println("<div class='container'>");
		out.println("<h2><i class='fa fa-users'></i> Registered Mothers</h2>");
		out.println("<table>");
		out.println("<thead><tr>");
		out.println("<th>ID</th><th>Full Name</th><th>Username</th><th>Age</th><th>Pregnancy Week</th><th>Registered Date</th>");
		out.println("</tr></thead><tbody>");

		boolean hasRows = false;
		SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm");
		String sql = "SELECT id, full_name, username, age, pregnancy_week, created_at FROM users ORDER BY id DESC";

		try (Connection con = DBConnection.getConnection();
			 PreparedStatement ps = con.prepareStatement(sql);
			 ResultSet rs = ps.executeQuery()) {

			while (rs.next()) {
				hasRows = true;
				Timestamp ts = rs.getTimestamp("created_at");
				String dateStr = ts != null ? fmt.format(ts) : "-";
				out.println("<tr>");
				out.println("<td>" + rs.getInt("id") + "</td>");
				out.println("<td>" + ServletUtils.escapeHtml(rs.getString("full_name")) + "</td>");
				out.println("<td>" + ServletUtils.escapeHtml(rs.getString("username")) + "</td>");
				out.println("<td>" + rs.getInt("age") + "</td>");
				out.println("<td><span class='badge'>Week " + rs.getInt("pregnancy_week") + "</span></td>");
				out.println("<td>" + ServletUtils.escapeHtml(dateStr) + "</td>");
				out.println("</tr>");
			}
		} catch (Exception e) {
			e.printStackTrace();
			out.println("<tr><td colspan='6'>Error loading users. Please try again.</td></tr>");
			hasRows = true;
		}

		if (!hasRows) {
			out.println("<tr><td colspan='6'>No registered mothers found yet.</td></tr>");
		}

		out.println("</tbody></table>");
		out.println("<div class='back'><a href='admin_dashboard.html'><i class='fa fa-arrow-left'></i> Back to Admin Dashboard</a></div>");
		out.println("</div></body></html>");
	}

	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		doGet(request, response);
	}
}
