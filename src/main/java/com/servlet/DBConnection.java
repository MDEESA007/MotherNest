package com.servlet;

import java.net.URI;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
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
					"role VARCHAR(20) NOT NULL DEFAULT 'USER', " +
					"created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP" +
					") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci"
				);

				st.executeUpdate(
					"CREATE TABLE IF NOT EXISTS admin (" +
					"id INT NOT NULL AUTO_INCREMENT PRIMARY KEY, " +
					"username VARCHAR(50) NOT NULL UNIQUE, " +
					"password VARCHAR(255) NOT NULL, " +
					"role VARCHAR(20) NOT NULL DEFAULT 'ADMIN', " +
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
					"user_id INT NULL, " +
					"type VARCHAR(100) NOT NULL, " +
					"title VARCHAR(150) NULL, " +
					"description TEXT NULL, " +
					"message TEXT NOT NULL, " +
					"reminder_date DATE NULL, " +
					"status VARCHAR(20) NOT NULL DEFAULT 'PENDING', " +
					"created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
					"updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP, " +
					"INDEX idx_reminders_user_date (user_id, reminder_date), " +
					"CONSTRAINT fk_reminders_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE" +
					") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci"
				);

				// Idempotent schema upgrades for existing databases (preserves all records)
				addColumnIfMissing(con, "users", "role",
						"ALTER TABLE users ADD COLUMN role VARCHAR(20) NOT NULL DEFAULT 'USER' AFTER pregnancy_week");
				addColumnIfMissing(con, "admin", "role",
						"ALTER TABLE admin ADD COLUMN role VARCHAR(20) NOT NULL DEFAULT 'ADMIN' AFTER password");
				addColumnIfMissing(con, "reminders", "user_id",
						"ALTER TABLE reminders ADD COLUMN user_id INT NULL AFTER id");
				addColumnIfMissing(con, "reminders", "title",
						"ALTER TABLE reminders ADD COLUMN title VARCHAR(150) NULL AFTER type");
				addColumnIfMissing(con, "reminders", "description",
						"ALTER TABLE reminders ADD COLUMN description TEXT NULL AFTER title");
				addColumnIfMissing(con, "reminders", "reminder_date",
						"ALTER TABLE reminders ADD COLUMN reminder_date DATE NULL AFTER message");
				addColumnIfMissing(con, "reminders", "status",
						"ALTER TABLE reminders ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'PENDING' AFTER reminder_date");
				addColumnIfMissing(con, "reminders", "updated_at",
						"ALTER TABLE reminders ADD COLUMN updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP AFTER created_at");
				addIndexIfMissing(con, "reminders", "idx_reminders_user_date",
						"ALTER TABLE reminders ADD INDEX idx_reminders_user_date (user_id, reminder_date)");
				addForeignKeyIfMissing(con, "reminders", "fk_reminders_user",
						"ALTER TABLE reminders ADD CONSTRAINT fk_reminders_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE");

				// Safely migrate any legacy plain-text passwords to BCrypt hashes in place
				migratePlaintextPasswords(con, "users");
				migratePlaintextPasswords(con, "admin");

				// Bootstrap initial admin ONLY from environment variables (never hardcoded credentials)
				bootstrapAdminFromEnv(con);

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

				try (PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM reminders WHERE user_id IS NULL");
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

	private static void addColumnIfMissing(Connection con, String table, String column, String alterSql) throws SQLException {
		DatabaseMetaData meta = con.getMetaData();
		String catalog = con.getCatalog();
		try (ResultSet rs = meta.getColumns(catalog, null, table, column)) {
			if (!rs.next()) {
				try (Statement st = con.createStatement()) {
					st.executeUpdate(alterSql);
				}
			}
		}
	}

	private static void addIndexIfMissing(Connection con, String table, String indexName, String alterSql) throws SQLException {
		String sql = "SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND INDEX_NAME = ?";
		try (PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setString(1, table);
			ps.setString(2, indexName);
			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next() && rs.getInt(1) == 0) {
					try (Statement st = con.createStatement()) {
						st.executeUpdate(alterSql);
					}
				}
			}
		}
	}

	private static void addForeignKeyIfMissing(Connection con, String table, String constraintName, String alterSql) throws SQLException {
		String sql = "SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND CONSTRAINT_NAME = ?";
		try (PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setString(1, table);
			ps.setString(2, constraintName);
			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next() && rs.getInt(1) == 0) {
					try (Statement st = con.createStatement()) {
						st.executeUpdate(alterSql);
					}
				}
			}
		}
	}

	private static void migratePlaintextPasswords(Connection con, String table) throws SQLException {
		String selectSql = "SELECT id, password FROM " + table;
		String updateSql = "UPDATE " + table + " SET password = ? WHERE id = ?";
		try (PreparedStatement selectPs = con.prepareStatement(selectSql);
			 ResultSet rs = selectPs.executeQuery();
			 PreparedStatement updatePs = con.prepareStatement(updateSql)) {
			while (rs.next()) {
				int id = rs.getInt("id");
				String pwd = rs.getString("password");
				if (pwd != null && !pwd.trim().isEmpty() && !PasswordUtils.isBcryptHash(pwd)) {
					updatePs.setString(1, PasswordUtils.hashPassword(pwd));
					updatePs.setInt(2, id);
					updatePs.executeUpdate();
				}
			}
		}
	}

	private static void bootstrapAdminFromEnv(Connection con) throws SQLException {
		try (PreparedStatement countPs = con.prepareStatement("SELECT COUNT(*) FROM admin");
			 ResultSet rs = countPs.executeQuery()) {
			if (rs.next() && rs.getInt(1) > 0) {
				return;
			}
		}
		String adminUser = envOrDefault("INITIAL_ADMIN_USERNAME", null, null);
		String adminPass = envOrDefault("INITIAL_ADMIN_PASSWORD", null, null);
		if (adminUser != null && adminPass != null && !adminPass.isEmpty()) {
			String hashed = PasswordUtils.hashPassword(adminPass);
			try (PreparedStatement ins = con.prepareStatement(
					"INSERT IGNORE INTO admin (username, password, role) VALUES (?, ?, 'ADMIN')")) {
				ins.setString(1, adminUser);
				ins.setString(2, hashed);
				ins.executeUpdate();
			}
		} else {
			System.err.println("[MotherNest] Notice: admin table is empty. Set INITIAL_ADMIN_USERNAME and INITIAL_ADMIN_PASSWORD env vars or insert a BCrypt-hashed admin record.");
		}
	}
}
