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
import javax.servlet.http.HttpSession;

@WebServlet("/Login_Servlet")
public class Login_Servlet extends HttpServlet {
	private static final long serialVersionUID = 1L;

	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		response.sendRedirect("login.html");
	}

	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		request.setCharacterEncoding("UTF-8");
		String username = ServletUtils.trim(request.getParameter("username"));
		String pass = ServletUtils.trim(request.getParameter("password"));

		if (ServletUtils.isBlank(username) || ServletUtils.isBlank(pass)) {
			response.sendRedirect("login.html?msg=invalid");
			return;
		}

		String query = "SELECT id, full_name, username, pregnancy_week FROM users WHERE username=? AND password=?";
		try (Connection con = DBConnection.getConnection();
			 PreparedStatement ps = con.prepareStatement(query)) {

			ps.setString(1, username);
			ps.setString(2, pass);

			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next()) {
					String fullName = rs.getString("full_name");
					String dbUsername = rs.getString("username");
					int week = rs.getInt("pregnancy_week");

					HttpSession session = request.getSession(true);
					session.setAttribute("username", dbUsername);
					session.setAttribute("fullName", fullName);
					session.setAttribute("pregnancyWeek", week);
					session.removeAttribute("isAdmin");

					response.sendRedirect(
						"user_dashboard.html?name=" + ServletUtils.urlEncode(fullName)
						+ "&username=" + ServletUtils.urlEncode(dbUsername)
					);
				} else {
					response.sendRedirect("login.html?msg=invalid");
				}
			}
		} catch (Exception ex) {
			ex.printStackTrace();
			response.sendRedirect("login.html?msg=error");
		}
	}
}
