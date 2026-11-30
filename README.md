# MotherNest - Smart Maternity Care Web Application

A Java Servlet + MySQL web application for expectant mothers and healthcare administrators.

## Features
- **Mother Portal**: Registration, Login, Pregnancy Week Tracker (1-40 weeks + week updates), Daily Symptom Monitoring with history, Rule-based AI Health Analysis, Stage-based Wellness Guidance, and Health Reminders.
- **Admin Portal**: Secure Admin Login, View Registered Mothers, View Reported Symptoms (with automated attention alerts), Publish Wellness Guidance, and Publish Health Reminders.
- **Auto-Initialized MySQL Schema**: `DBConnection` automatically creates required tables (`users`, `admin`, `symptoms`, `wellness_guidance`, `reminders`) and seeds default admin (`admin` / `admin123`) and sample data on first connection.

## Environment Variables (Cloud / Production)
`DBConnection` reads standard environment variables and falls back to local XAMPP MySQL (`localhost:3306/pregnancycare`, user `root`, empty password):
- `MYSQL_URL` or `DATABASE_URL` (e.g. `mysql://user:pass@host:3306/pregnancycare`)
- Or `DB_URL` / `JDBC_DATABASE_URL`
- Or `MYSQLHOST` / `DB_HOST`, `MYSQLPORT` / `DB_PORT`, `MYSQLDATABASE` / `DB_NAME`, `MYSQLUSER` / `DB_USER`, `MYSQLPASSWORD` / `DB_PASSWORD`

## Local Setup (XAMPP / Tomcat 9)
1. Import `pregnancycare.sql` into MySQL (or let the app auto-create tables in `pregnancycare`).
2. Compile classes or build `Pregnancy.war` with `mvn clean package`.
3. Deploy to Tomcat (`webapps/Pregnancy`) and visit `http://localhost:8080/Pregnancy/`.
