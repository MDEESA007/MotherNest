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

@WebServlet("/AdminLoginServlet")
public class AdminLoginServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;

	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		response.sendRedirect("admin_login.html");
	}

	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		request.setCharacterEncoding("UTF-8");
		String username = ServletUtils.trim(request.getParameter("username"));
		String password = ServletUtils.trim(request.getParameter("password"));

		if (ServletUtils.isBlank(username) || ServletUtils.isBlank(password)) {
			response.sendRedirect("admin_login.html?msg=invalid");
			return;
		}

		String sql = "SELECT id, username FROM admin WHERE username=? AND password=?";
		try (Connection con = DBConnection.getConnection();
			 PreparedStatement ps = con.prepareStatement(sql)) {

			ps.setString(1, username);
			ps.setString(2, password);

			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next()) {
					HttpSession session = request.getSession(true);
					session.setAttribute("isAdmin", Boolean.TRUE);
					session.setAttribute("adminUsername", rs.getString("username"));
					response.sendRedirect("admin_dashboard.html");
				} else {
					response.sendRedirect("admin_login.html?msg=invalid");
				}
			}
		} catch (Exception e) {
			e.printStackTrace();
			response.sendRedirect("admin_login.html?msg=error");
		}
	}
}
