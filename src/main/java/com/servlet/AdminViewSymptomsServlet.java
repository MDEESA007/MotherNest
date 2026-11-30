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

@WebServlet("/AdminViewSymptomsServlet")
public class AdminViewSymptomsServlet extends HttpServlet {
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
		out.println("<title>MotherNest | View Symptoms</title>");
		out.println("<meta name='viewport' content='width=device-width, initial-scale=1.0'>");
		out.println("<link rel='stylesheet' href='https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.5.0/css/all.min.css'>");
		out.println("<style>");
		out.println("*{box-sizing:border-box;font-family:'Segoe UI',sans-serif;}");
		out.println("body{margin:0;min-height:100vh;background:linear-gradient(135deg,#fde4ec,#fff);padding:30px 16px;}");
		out.println(".container{max-width:1050px;margin:20px auto;background:#fff;padding:30px;border-radius:20px;box-shadow:0 20px 40px rgba(233,30,99,0.2);overflow-x:auto;}");
		out.println("h2{text-align:center;color:#9c27b0;margin-bottom:24px;}");
		out.println("table{width:100%;border-collapse:collapse;min-width:680px;}");
		out.println("thead{background:#9c27b0;color:#fff;}");
		out.println("th,td{padding:12px 10px;text-align:center;font-size:14px;border-bottom:1px solid #f0e6f6;}");
		out.println("tbody tr:nth-child(even){background:#f6f0fa;}");
		out.println("tbody tr:hover{background:#fde4ec;}");
		out.println(".alert{background:#ffe5e5 !important;}");
		out.println(".badge-alert{display:inline-block;padding:4px 10px;border-radius:12px;background:#ffcdd2;color:#b71c1c;font-weight:600;font-size:12px;}");
		out.println(".badge-ok{display:inline-block;padding:4px 10px;border-radius:12px;background:#e8f5e9;color:#2e7d32;font-weight:600;font-size:12px;}");
		out.println(".back{text-align:center;margin-top:24px;}");
		out.println(".back a{display:inline-block;padding:10px 24px;border-radius:25px;border:2px solid #9c27b0;text-decoration:none;color:#9c27b0;font-weight:600;}");
		out.println(".back a:hover{background:#9c27b0;color:#fff;}");
		out.println("</style>");
		out.println("</head>");
		out.println("<body>");

		out.println("<div class='container'>");
		out.println("<h2><i class='fa fa-notes-medical'></i> Admin - View User Symptoms</h2>");
		out.println("<table>");
		out.println("<thead><tr>");
		out.println("<th>Username</th><th>Nausea</th><th>Fatigue</th><th>Pain</th><th>Mood</th><th>Logged Date</th><th>Status</th>");
		out.println("</tr></thead><tbody>");

		boolean hasRows = false;
		SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm");
		String sql = "SELECT username, nausea, fatigue, pain, mood, created_at FROM symptoms ORDER BY id DESC";

		try (Connection con = DBConnection.getConnection();
			 PreparedStatement ps = con.prepareStatement(sql);
			 ResultSet rs = ps.executeQuery()) {

			while (rs.next()) {
				hasRows = true;
				String username = ServletUtils.trim(rs.getString("username"));
				String nausea = ServletUtils.trim(rs.getString("nausea"));
				String fatigue = ServletUtils.trim(rs.getString("fatigue"));
				String pain = ServletUtils.trim(rs.getString("pain"));
				String mood = ServletUtils.trim(rs.getString("mood"));
				Timestamp ts = rs.getTimestamp("created_at");
				String dateStr = ts != null ? fmt.format(ts) : "-";

				boolean isAlert = ("High".equalsIgnoreCase(fatigue) && "Anxious".equalsIgnoreCase(mood))
						|| !pain.isEmpty();

				out.println(isAlert ? "<tr class='alert'>" : "<tr>");
				out.println("<td>" + ServletUtils.escapeHtml(username) + "</td>");
				out.println("<td>" + ServletUtils.escapeHtml(nausea) + "</td>");
				out.println("<td>" + ServletUtils.escapeHtml(fatigue) + "</td>");
				out.println("<td>" + (pain.isEmpty() ? "-" : ServletUtils.escapeHtml(pain)) + "</td>");
				out.println("<td>" + ServletUtils.escapeHtml(mood) + "</td>");
				out.println("<td>" + ServletUtils.escapeHtml(dateStr) + "</td>");
				out.println("<td>" + (isAlert
						? "<span class='badge-alert'>Attention Needed</span>"
						: "<span class='badge-ok'>Normal</span>") + "</td>");
				out.println("</tr>");
			}
		} catch (Exception e) {
			e.printStackTrace();
			out.println("<tr><td colspan='7'>Error loading symptom data.</td></tr>");
			hasRows = true;
		}

		if (!hasRows) {
			out.println("<tr><td colspan='7'>No symptoms have been reported yet.</td></tr>");
		}

		out.println("</tbody></table>");
		out.println("<div class='back'><a href='admin_dashboard.html'><i class='fa fa-arrow-left'></i> Back to Admin Dashboard</a></div>");
		out.println("</div></body></html>");
	}

	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		doGet(request, response);
	}
}
