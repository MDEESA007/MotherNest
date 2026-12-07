package com.servlet;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.HashMap;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet("/ReminderServlet")
public class ReminderServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;
	private static final DateTimeFormatter STRICT_DATE = DateTimeFormatter.ofPattern("uuuu-MM-dd")
			.withResolverStyle(ResolverStyle.STRICT);

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		response.setContentType("application/json;charset=UTF-8");
		ServletUtils.applyNoCacheHeaders(response);
		PrintWriter out = response.getWriter();

		Integer userId = ServletUtils.resolveUserId(request);
		if (userId == null || !ServletUtils.isUser(request)) {
			response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
			out.print("{\"error\":\"Authentication required.\"}");
			return;
		}

		String sql = "SELECT id, title, description, reminder_date, status, created_at "
				+ "FROM reminders WHERE user_id=? "
				+ "ORDER BY CASE WHEN status='COMPLETED' THEN 1 ELSE 0 END ASC, reminder_date ASC, id DESC";

		try (Connection con = DBConnection.getConnection();
			 PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setInt(1, userId);

			LocalDate today = LocalDate.now();
			StringBuilder json = new StringBuilder("[");
			boolean first = true;

			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					if (!first) {
						json.append(",");
					}
					first = false;

					int id = rs.getInt("id");
					String title = ServletUtils.trim(rs.getString("title"));
					String description = ServletUtils.trim(rs.getString("description"));
					Date sqlDate = rs.getDate("reminder_date");
					String dateStr = sqlDate != null ? sqlDate.toLocalDate().toString() : "";
					String status = ServletUtils.trim(rs.getString("status"));
					if (!"COMPLETED".equalsIgnoreCase(status)) {
						status = "PENDING";
					} else {
						status = "COMPLETED";
					}

					String state = computeDisplayState(status, sqlDate != null ? sqlDate.toLocalDate() : null, today);
					boolean dueToday = sqlDate != null && !"COMPLETED".equals(status) && sqlDate.toLocalDate().equals(today);

					json.append("{")
						.append("\"id\":").append(id).append(",")
						.append("\"title\":\"").append(ServletUtils.escapeJson(title)).append("\",")
						.append("\"description\":\"").append(ServletUtils.escapeJson(description)).append("\",")
						.append("\"reminderDate\":\"").append(ServletUtils.escapeJson(dateStr)).append("\",")
						.append("\"status\":\"").append(status).append("\",")
						.append("\"state\":\"").append(state).append("\",")
						.append("\"dueToday\":").append(dueToday)
						.append("}");
				}
			}

			json.append("]");
			out.print(json.toString());
		} catch (Exception e) {
			System.err.println("[ReminderServlet] GET error: " + e.getClass().getSimpleName());
			response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
			out.print("{\"error\":\"Unable to load reminders.\"}");
		}
	}

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		request.setCharacterEncoding("UTF-8");
		response.setContentType("application/json;charset=UTF-8");
		ServletUtils.applyNoCacheHeaders(response);
		PrintWriter out = response.getWriter();

		Integer userId = ServletUtils.resolveUserId(request);
		if (userId == null || !ServletUtils.isUser(request)) {
			response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
			out.print("{\"error\":\"Authentication required.\"}");
			return;
		}

		String action = ServletUtils.trim(request.getParameter("action"));
		if (action.isEmpty() || "create".equalsIgnoreCase(action)) {
			handleCreate(userId, request.getParameter("title"), request.getParameter("description"),
					request.getParameter("reminderDate"), response, out);
		} else if ("update".equalsIgnoreCase(action)) {
			handleUpdate(userId, request.getParameter("id"), request.getParameter("title"),
					request.getParameter("description"), request.getParameter("reminderDate"),
					request.getParameter("status"), response, out);
		} else if ("toggle".equalsIgnoreCase(action)) {
			handleToggle(userId, request.getParameter("id"), response, out);
		} else if ("delete".equalsIgnoreCase(action)) {
			handleDelete(userId, request.getParameter("id"), response, out);
		} else {
			response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
			out.print("{\"error\":\"Invalid action.\"}");
		}
	}

	@Override
	protected void doPut(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		request.setCharacterEncoding("UTF-8");
		response.setContentType("application/json;charset=UTF-8");
		ServletUtils.applyNoCacheHeaders(response);
		PrintWriter out = response.getWriter();

		Integer userId = ServletUtils.resolveUserId(request);
		if (userId == null || !ServletUtils.isUser(request)) {
			response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
			out.print("{\"error\":\"Authentication required.\"}");
			return;
		}

		Map<String, String> params = parseBodyParams(request);
		String id = firstNonBlank(request.getParameter("id"), params.get("id"));
		String title = firstNonBlank(request.getParameter("title"), params.get("title"));
		String description = firstNonBlank(request.getParameter("description"), params.get("description"));
		String reminderDate = firstNonBlank(request.getParameter("reminderDate"), params.get("reminderDate"));
		String status = firstNonBlank(request.getParameter("status"), params.get("status"));

		handleUpdate(userId, id, title, description, reminderDate, status, response, out);
	}

	@Override
	protected void doDelete(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		request.setCharacterEncoding("UTF-8");
		response.setContentType("application/json;charset=UTF-8");
		ServletUtils.applyNoCacheHeaders(response);
		PrintWriter out = response.getWriter();

		Integer userId = ServletUtils.resolveUserId(request);
		if (userId == null || !ServletUtils.isUser(request)) {
			response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
			out.print("{\"error\":\"Authentication required.\"}");
			return;
		}

		Map<String, String> params = parseBodyParams(request);
		String id = firstNonBlank(request.getParameter("id"), params.get("id"));
		handleDelete(userId, id, response, out);
	}

	private void handleCreate(int userId, String rawTitle, String rawDesc, String rawDate,
			HttpServletResponse response, PrintWriter out) {
		String title = ServletUtils.trim(rawTitle);
		String description = ServletUtils.trim(rawDesc);
		LocalDate parsedDate = parseAndValidateDate(rawDate);

		if (title.isEmpty() || title.length() > 150) {
			response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
			out.print("{\"error\":\"Title is required (max 150 characters).\"}");
			return;
		}
		if (description.length() > 1000) {
			response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
			out.print("{\"error\":\"Description must be 1000 characters or fewer.\"}");
			return;
		}
		if (parsedDate == null) {
			response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
			out.print("{\"error\":\"Please provide a valid reminder date (YYYY-MM-DD within 1 year past to 2 years future).\"}");
			return;
		}

		String storedMessage = description.isEmpty() ? title : description;
		String sql = "INSERT INTO reminders (user_id, type, title, description, message, reminder_date, status) "
				+ "VALUES (?, 'Personal', ?, ?, ?, ?, 'PENDING')";

		try (Connection con = DBConnection.getConnection();
			 PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
			ps.setInt(1, userId);
			ps.setString(2, title);
			ps.setString(3, description);
			ps.setString(4, storedMessage);
			ps.setDate(5, Date.valueOf(parsedDate));
			ps.executeUpdate();

			int newId = 0;
			try (ResultSet keys = ps.getGeneratedKeys()) {
				if (keys.next()) {
					newId = keys.getInt(1);
				}
			}

			LocalDate today = LocalDate.now();
			String state = computeDisplayState("PENDING", parsedDate, today);
			boolean dueToday = parsedDate.equals(today);

			response.setStatus(HttpServletResponse.SC_CREATED);
			out.print("{\"success\":true,\"reminder\":{"
					+ "\"id\":" + newId + ","
					+ "\"title\":\"" + ServletUtils.escapeJson(title) + "\","
					+ "\"description\":\"" + ServletUtils.escapeJson(description) + "\","
					+ "\"reminderDate\":\"" + parsedDate + "\","
					+ "\"status\":\"PENDING\","
					+ "\"state\":\"" + state + "\","
					+ "\"dueToday\":" + dueToday
					+ "}}");
		} catch (Exception e) {
			System.err.println("[ReminderServlet] CREATE error: " + e.getClass().getSimpleName());
			response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
			out.print("{\"error\":\"Could not save reminder.\"}");
		}
	}

	private void handleUpdate(int userId, String rawId, String rawTitle, String rawDesc, String rawDate, String rawStatus,
			HttpServletResponse response, PrintWriter out) {
		Integer reminderId = parsePositiveInt(rawId);
		if (reminderId == null) {
			response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
			out.print("{\"error\":\"Valid reminder ID is required.\"}");
			return;
		}

		String title = ServletUtils.trim(rawTitle);
		String description = ServletUtils.trim(rawDesc);
		LocalDate parsedDate = parseAndValidateDate(rawDate);

		if (title.isEmpty() || title.length() > 150) {
			response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
			out.print("{\"error\":\"Title is required (max 150 characters).\"}");
			return;
		}
		if (description.length() > 1000) {
			response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
			out.print("{\"error\":\"Description must be 1000 characters or fewer.\"}");
			return;
		}
		if (parsedDate == null) {
			response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
			out.print("{\"error\":\"Please provide a valid reminder date (YYYY-MM-DD within 1 year past to 2 years future).\"}");
			return;
		}

		String status = ServletUtils.isBlank(rawStatus) ? null
				: ("COMPLETED".equalsIgnoreCase(ServletUtils.trim(rawStatus)) ? "COMPLETED" : "PENDING");
		String storedMessage = description.isEmpty() ? title : description;

		// Enforce strict ownership in SQL WHERE clause
		String sql = "UPDATE reminders SET title=?, description=?, message=?, reminder_date=?, status=COALESCE(?, status) "
				+ "WHERE id=? AND user_id=?";

		try (Connection con = DBConnection.getConnection();
			 PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setString(1, title);
			ps.setString(2, description);
			ps.setString(3, storedMessage);
			ps.setDate(4, Date.valueOf(parsedDate));
			ps.setString(5, status);
			ps.setInt(6, reminderId);
			ps.setInt(7, userId);

			int rows = ps.executeUpdate();
			if (rows == 0) {
				response.setStatus(HttpServletResponse.SC_NOT_FOUND);
				out.print("{\"error\":\"Reminder not found or access denied.\"}");
				return;
			}

			out.print("{\"success\":true}");
		} catch (Exception e) {
			System.err.println("[ReminderServlet] UPDATE error: " + e.getClass().getSimpleName());
			response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
			out.print("{\"error\":\"Could not update reminder.\"}");
		}
	}

	private void handleToggle(int userId, String rawId, HttpServletResponse response, PrintWriter out) {
		Integer reminderId = parsePositiveInt(rawId);
		if (reminderId == null) {
			response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
			out.print("{\"error\":\"Valid reminder ID is required.\"}");
			return;
		}

		String sql = "UPDATE reminders SET status = CASE WHEN status='COMPLETED' THEN 'PENDING' ELSE 'COMPLETED' END "
				+ "WHERE id=? AND user_id=?";
		try (Connection con = DBConnection.getConnection();
			 PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setInt(1, reminderId);
			ps.setInt(2, userId);
			int rows = ps.executeUpdate();
			if (rows == 0) {
				response.setStatus(HttpServletResponse.SC_NOT_FOUND);
				out.print("{\"error\":\"Reminder not found or access denied.\"}");
				return;
			}
			out.print("{\"success\":true}");
		} catch (Exception e) {
			System.err.println("[ReminderServlet] TOGGLE error: " + e.getClass().getSimpleName());
			response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
			out.print("{\"error\":\"Could not update reminder status.\"}");
		}
	}

	private void handleDelete(int userId, String rawId, HttpServletResponse response, PrintWriter out) {
		Integer reminderId = parsePositiveInt(rawId);
		if (reminderId == null) {
			response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
			out.print("{\"error\":\"Valid reminder ID is required.\"}");
			return;
		}

		String sql = "DELETE FROM reminders WHERE id=? AND user_id=?";
		try (Connection con = DBConnection.getConnection();
			 PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setInt(1, reminderId);
			ps.setInt(2, userId);
			int rows = ps.executeUpdate();
			if (rows == 0) {
				response.setStatus(HttpServletResponse.SC_NOT_FOUND);
				out.print("{\"error\":\"Reminder not found or access denied.\"}");
				return;
			}
			out.print("{\"success\":true}");
		} catch (Exception e) {
			System.err.println("[ReminderServlet] DELETE error: " + e.getClass().getSimpleName());
			response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
			out.print("{\"error\":\"Could not delete reminder.\"}");
		}
	}

	private static String computeDisplayState(String status, LocalDate date, LocalDate today) {
		if ("COMPLETED".equalsIgnoreCase(status)) {
			return "COMPLETED";
		}
		if (date != null && date.isBefore(today)) {
			return "OVERDUE";
		}
		return "UPCOMING";
	}

	private static LocalDate parseAndValidateDate(String rawDate) {
		String trimmed = ServletUtils.trim(rawDate);
		if (trimmed.isEmpty()) {
			return null;
		}
		try {
			LocalDate date = LocalDate.parse(trimmed, STRICT_DATE);
			LocalDate minDate = LocalDate.now().minusYears(1);
			LocalDate maxDate = LocalDate.now().plusYears(2);
			if (date.isBefore(minDate) || date.isAfter(maxDate)) {
				return null;
			}
			return date;
		} catch (DateTimeParseException ex) {
			return null;
		}
	}

	private static Integer parsePositiveInt(String val) {
		try {
			int n = Integer.parseInt(ServletUtils.trim(val));
			return n > 0 ? n : null;
		} catch (NumberFormatException ex) {
			return null;
		}
	}

	private static Map<String, String> parseBodyParams(HttpServletRequest request) throws IOException {
		Map<String, String> map = new HashMap<>();
		StringBuilder sb = new StringBuilder();
		try (BufferedReader reader = request.getReader()) {
			String line;
			while ((line = reader.readLine()) != null) {
				sb.append(line);
			}
		}
		String body = sb.toString().trim();
		if (!body.isEmpty()) {
			for (String pair : body.split("&")) {
				String[] kv = pair.split("=", 2);
				if (kv.length >= 1 && !kv[0].isEmpty()) {
					String k = URLDecoder.decode(kv[0], StandardCharsets.UTF_8.name());
					String v = kv.length == 2 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8.name()) : "";
					map.put(k, v);
				}
			}
		}
		return map;
	}

	private static String firstNonBlank(String a, String b) {
		return !ServletUtils.isBlank(a) ? a : b;
	}
}
