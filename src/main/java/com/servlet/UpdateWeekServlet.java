package com.servlet;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@WebServlet("/UpdateWeekServlet")
public class UpdateWeekServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;

	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		request.setCharacterEncoding("UTF-8");
		String username = ServletUtils.resolveUsername(request);
		if (username == null) {
			response.sendRedirect("login.html?msg=session_required");
			return;
		}

		String weekStr = ServletUtils.trim(request.getParameter("pregnancy_week"));
		try {
			int week = Integer.parseInt(weekStr);
			if (week < 1 || week > 40) {
				response.sendRedirect("user_dashboard.html?msg=invalid_week&username=" + ServletUtils.urlEncode(username));
				return;
			}

			try (Connection con = DBConnection.getConnection();
				 PreparedStatement ps = con.prepareStatement("UPDATE users SET pregnancy_week=? WHERE username=?")) {
				ps.setInt(1, week);
				ps.setString(2, username);
				ps.executeUpdate();
			}

			HttpSession session = request.getSession(false);
			if (session != null) {
				session.setAttribute("pregnancyWeek", week);
			}

			response.sendRedirect("week.html?week=" + week + "&username=" + ServletUtils.urlEncode(username) + "&msg=updated");
		} catch (NumberFormatException e) {
			response.sendRedirect("user_dashboard.html?msg=invalid_week&username=" + ServletUtils.urlEncode(username));
		} catch (Exception e) {
			e.printStackTrace();
			response.sendRedirect("user_dashboard.html?msg=error&username=" + ServletUtils.urlEncode(username));
		}
	}
}
