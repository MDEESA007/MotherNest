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

@WebServlet("/AIAnalysisServlet")
public class AIAnalysisServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;

	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		String username = ServletUtils.resolveUsername(request);
		if (username == null) {
			response.sendRedirect("login.html?msg=session_required");
			return;
		}

		String userSql = "SELECT pregnancy_week FROM users WHERE username=?";
		String symSql =
			"SELECT u.pregnancy_week, s.nausea, s.fatigue, s.pain, s.mood " +
			"FROM users u " +
			"JOIN symptoms s ON u.username = s.username " +
			"WHERE u.username=? " +
			"ORDER BY s.id DESC LIMIT 1";

		try (Connection con = DBConnection.getConnection()) {
			String type = "info";
			String message = "No symptoms logged yet. Log your daily symptoms to receive personalized AI health analysis.";

			try (PreparedStatement ps = con.prepareStatement(symSql)) {
				ps.setString(1, username);
				try (ResultSet rs = ps.executeQuery()) {
					if (rs.next()) {
						int week = rs.getInt("pregnancy_week");
						String nausea = ServletUtils.trim(rs.getString("nausea"));
						String fatigue = ServletUtils.trim(rs.getString("fatigue"));
						String pain = ServletUtils.trim(rs.getString("pain"));
						String mood = ServletUtils.trim(rs.getString("mood"));

						if (week < 12 && !pain.isEmpty()) {
							type = "alert";
							message = "Early pregnancy (Week " + week + ") with pain (" + pain + ") detected. Please consult a doctor promptly.";
						} else if (!pain.isEmpty()) {
							type = "advice";
							message = "Pain reported at Week " + week + " (" + pain + "). Rest well, monitor closely, and contact your doctor if discomfort persists or worsens.";
						} else if ("High".equalsIgnoreCase(fatigue) && "Anxious".equalsIgnoreCase(mood)) {
							type = "advice";
							message = "High fatigue and anxiety detected at Week " + week + ". Please prioritize rest, stay hydrated, practice gentle breathing, and talk to your care provider.";
						} else if ("Yes".equalsIgnoreCase(nausea) && "High".equalsIgnoreCase(fatigue)) {
							type = "advice";
							message = "Nausea and high fatigue detected at Week " + week + ". Try small frequent meals, stay hydrated, and rest whenever possible.";
						} else if ("Sad".equalsIgnoreCase(mood) || "Anxious".equalsIgnoreCase(mood)) {
							type = "advice";
							message = "You reported feeling " + mood.toLowerCase() + " at Week " + week + ". Remember to take gentle breaks, talk with loved ones, and reach out to your doctor if needed.";
						} else {
							type = "normal";
							message = "Your latest symptoms for Week " + week + " look normal and healthy. Keep staying hydrated and taking care!";
						}
					} else {
						try (PreparedStatement ups = con.prepareStatement(userSql)) {
							ups.setString(1, username);
							try (ResultSet urs = ups.executeQuery()) {
								if (urs.next()) {
									int week = urs.getInt("pregnancy_week");
									message = "You are currently in Week " + week + ". No symptoms have been logged yet — please submit your daily check-in in Symptoms Tracker for AI analysis.";
								}
							}
						}
					}
				}
			}

			response.sendRedirect(
				"ai_analysis.html?type=" + ServletUtils.urlEncode(type)
				+ "&msg=" + ServletUtils.urlEncode(message)
				+ "&username=" + ServletUtils.urlEncode(username)
			);
		} catch (Exception e) {
			e.printStackTrace();
			response.sendRedirect(
				"ai_analysis.html?type=error&msg=" + ServletUtils.urlEncode("Unable to analyze symptoms right now. Please try again.")
				+ "&username=" + ServletUtils.urlEncode(username)
			);
		}
	}

	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		doGet(request, response);
	}
}
