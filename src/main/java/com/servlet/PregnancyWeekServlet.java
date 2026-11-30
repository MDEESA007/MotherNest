package com.servlet;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet("/PregnancyWeekServlet")
public class PregnancyWeekServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;

	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		String username = ServletUtils.resolveUsername(request);
		if (username == null) {
			response.sendRedirect("login.html?msg=session_required");
			return;
		}

		String sql = "SELECT pregnancy_week FROM users WHERE username=?";
		try (Connection con = DBConnection.getConnection();
			 PreparedStatement ps = con.prepareStatement(sql)) {

			ps.setString(1, username);
			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next()) {
					int week = rs.getInt("pregnancy_week");
					response.sendRedirect(
						request.getContextPath() + "/week.html?week=" + week
						+ "&username=" + ServletUtils.urlEncode(username)
					);
				} else {
					response.sendRedirect("login.html?msg=session_required");
				}
			}
		} catch (Exception e) {
			e.printStackTrace();
			response.sendRedirect("user_dashboard.html?msg=error&username=" + ServletUtils.urlEncode(username));
		}
	}

	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		doGet(request, response);
	}
}
