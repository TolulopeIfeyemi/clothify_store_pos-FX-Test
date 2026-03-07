package utill;

import db.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public final class StartupDataInitializer {
    private StartupDataInitializer() {
    }

    public static void initialize() throws SQLException, ClassNotFoundException {
        Connection connection = DBConnection.getInstance().getConnection();
        createUserTableIfNeeded(connection);
        insertDefaultAdminIfMissing(connection);
    }

    private static void createUserTableIfNeeded(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS `user` (" +
                            "id INT NOT NULL AUTO_INCREMENT," +
                            "user_name VARCHAR(100) NOT NULL," +
                            "email VARCHAR(150) NOT NULL," +
                            "password VARCHAR(255) NOT NULL," +
                            "user_type VARCHAR(50) NOT NULL," +
                            "PRIMARY KEY (id)," +
                            "UNIQUE KEY uk_user_email (email)," +
                            "UNIQUE KEY uk_user_name (user_name)" +
                            ")"
            );
        }
    }

    private static void insertDefaultAdminIfMissing(Connection connection) throws SQLException {
        String defaultUserName = AppConfig.getDefaultAdminUsername();
        String defaultEmail = AppConfig.getDefaultAdminEmail();

        try (PreparedStatement checkStatement = connection.prepareStatement(
                "SELECT id FROM `user` WHERE lower(email) = lower(?) OR lower(user_name) = lower(?) LIMIT 1"
        )) {
            checkStatement.setString(1, defaultEmail);
            checkStatement.setString(2, defaultUserName);

            try (ResultSet resultSet = checkStatement.executeQuery()) {
                if (resultSet.next()) {
                    return;
                }
            }
        }

        try (PreparedStatement insertStatement = connection.prepareStatement(
                "INSERT INTO `user` (user_name, email, password, user_type) VALUES (?, ?, ?, ?)"
        )) {
            insertStatement.setString(1, defaultUserName);
            insertStatement.setString(2, defaultEmail);
            insertStatement.setString(3, PasswordUtil.hash(AppConfig.getDefaultAdminPassword()));
            insertStatement.setString(4, "Admin");
            insertStatement.executeUpdate();
        }
    }
}

