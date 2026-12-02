package com.servlet;

import java.net.URI;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class DBConnection {

	private static volatile boolean schemaInitialized = false;

	static {
		try {
			Class.forName("com.mysql.cj.jdbc.Driver");
		} catch (ClassNotFoundException e) {
			throw new ExceptionInInitializerError("MySQL JDBC Driver not found: " + e.getMessage());
		}
	}

	private static String envOrDefault(String primary, String secondary, String fallback) {
		String val = System.getenv(primary);
		if (val != null && !val.trim().isEmpty()) {
			return val.trim();
		}
		if (secondary != null) {
			val = System.getenv(secondary);
			if (val != null && !val.trim().isEmpty()) {
				return val.trim();
			}
		}
		return fallback;
	}

	public static Connection getConnection() throws SQLException {
		String url = envOrDefault("DB_URL", "JDBC_DATABASE_URL", null);
		String user = envOrDefault("DB_USER", "MYSQLUSER", "root");
		String pass = envOrDefault("DB_PASSWORD", "MYSQLPASSWORD", "");

		if (url == null) {
			String sslMode = envOrDefault("DB_SSL", null, "PREFERRED");
			String mysqlUrl = envOrDefault("MYSQL_URL", "DATABASE_URL", null);
			if (mysqlUrl != null && mysqlUrl.startsWith("mysql://")) {
				URI uri = URI.create(mysqlUrl);
				String host = uri.getHost();
				int port = uri.getPort() > 0 ? uri.getPort() : 3306;
				String db = uri.getPath() != null && uri.getPath().length() > 1
						? uri.getPath().substring(1)
						: "pregnancycare";
				if (uri.getUserInfo() != null && !uri.getUserInfo().isEmpty()) {
					String[] parts = uri.getUserInfo().split(":", 2);
					user = parts[0];
					if (parts.length > 1) {
						pass = parts[1];
					}
				}
				String query = uri.getQuery();
				if (query != null && query.toUpperCase().contains("REQUIRED")) {
					sslMode = "REQUIRED";
				}
				url = "jdbc:mysql://" + host + ":" + port + "/" + db
						+ "?sslMode=" + sslMode + "&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8";
			} else {
				String host = envOrDefault("DB_HOST", "MYSQLHOST", "localhost");
				String port = envOrDefault("DB_PORT", "MYSQLPORT", "3306");
				String db = envOrDefault("DB_NAME", "MYSQLDATABASE", "pregnancycare");
				boolean isLocal = "localhost".equalsIgnoreCase(host) || "127.0.0.1".equals(host);
				url = "jdbc:mysql://" + host + ":" + port + "/" + db
						+ (isLocal ? "?createDatabaseIfNotExist=true&" : "?")
						+ "sslMode=" + sslMode + "&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8";
			}
		}

		Connection con = DriverManager.getConnection(url, user, pass);
		ensureSchemaInitialized(con);
		return con;
	}

	private static void ensureSchemaInitialized(Connection con) throws SQLException {
		if (schemaInitialized) {
			return;
		}
		synchronized (DBConnection.class) {
			if (schemaInitialized) {
				return;
			}
			try (Statement st = con.createStatement()) {
				st.executeUpdate(
					"CREATE TABLE IF NOT EXISTS users (" +
					"id INT NOT NULL AUTO_INCREMENT PRIMARY KEY, " +
					"full_name VARCHAR(100) NOT NULL, " +
					"age INT NOT NULL, " +
					"username VARCHAR(50) NOT NULL UNIQUE, " +
					"password VARCHAR(255) NOT NULL, " +
					"pregnancy_week INT NOT NULL, " +
					"created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP" +
					") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci"
				);

				st.executeUpdate(
					"CREATE TABLE IF NOT EXISTS admin (" +
					"id INT NOT NULL AUTO_INCREMENT PRIMARY KEY, " +
					"username VARCHAR(50) NOT NULL UNIQUE, " +
					"password VARCHAR(255) NOT NULL, " +
					"created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP" +
					") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci"
				);

				st.executeUpdate(
					"CREATE TABLE IF NOT EXISTS symptoms (" +
					"id INT NOT NULL AUTO_INCREMENT PRIMARY KEY, " +
					"username VARCHAR(50) NOT NULL, " +
					"nausea VARCHAR(20) NOT NULL, " +
					"fatigue VARCHAR(20) NOT NULL, " +
					"pain TEXT, " +
					"mood VARCHAR(30) NOT NULL, " +
					"created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
					"INDEX idx_symptoms_username (username)" +
					") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci"
				);

				st.executeUpdate(
					"CREATE TABLE IF NOT EXISTS wellness_guidance (" +
					"id INT NOT NULL AUTO_INCREMENT PRIMARY KEY, " +
					"type VARCHAR(100) NOT NULL, " +
					"week_range VARCHAR(100) NOT NULL, " +
					"message TEXT NOT NULL, " +
					"created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP" +
					") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci"
				);

				st.executeUpdate(
					"CREATE TABLE IF NOT EXISTS reminders (" +
					"id INT NOT NULL AUTO_INCREMENT PRIMARY KEY, " +
					"type VARCHAR(100) NOT NULL, " +
					"message TEXT NOT NULL, " +
					"created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP" +
					") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci"
				);

				st.executeUpdate("INSERT IGNORE INTO admin (username, password) VALUES ('admin', 'admin123')");
				st.executeUpdate("INSERT IGNORE INTO users (full_name, age, username, password, pregnancy_week) VALUES ('Yamuna', 25, 'yamuna', '12345', 10)");

				try (PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM wellness_guidance");
					 ResultSet rs = ps.executeQuery()) {
					if (rs.next() && rs.getInt(1) == 0) {
						st.executeUpdate(
							"INSERT INTO wellness_guidance (type, week_range, message) VALUES " +
							"('Nutrition', '1 - 12 Weeks (First Trimester)', 'Include folate-rich foods like spinach, lentils, and citrus fruits to support early neural development.'), " +
							"('Hydration', 'All Weeks', 'Drink 8 to 10 glasses of water throughout the day to stay hydrated and reduce fatigue.'), " +
							"('Rest & Sleep', '13 - 28 Weeks (Second Trimester)', 'Try sleeping on your left side with a supportive pillow to improve circulation for you and your baby.'), " +
							"('Exercise', '29 - 40 Weeks (Third Trimester)', 'Gentle prenatal walks and pelvic stretches help ease back discomfort and prepare your body for labor.'), " +
							"('Mental Health', 'All Weeks', 'Practice 10 minutes of deep breathing or mindfulness daily, and share your feelings with loved ones or your doctor.')"
						);
					}
				}

				try (PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM reminders");
					 ResultSet rs = ps.executeQuery()) {
					if (rs.next() && rs.getInt(1) == 0) {
						st.executeUpdate(
							"INSERT INTO reminders (type, message) VALUES " +
							"('Water Reminder', 'Drink a glass of water every 45 minutes to stay well hydrated.'), " +
							"('Doctor Visit', 'Keep track of your scheduled monthly prenatal checkup and bring your symptom notes.'), " +
							"('Medicine Reminder', 'Take your prescribed prenatal vitamins, folic acid, and iron supplements on time.')"
						);
					}
				}
			}
			schemaInitialized = true;
		}
	}
}
