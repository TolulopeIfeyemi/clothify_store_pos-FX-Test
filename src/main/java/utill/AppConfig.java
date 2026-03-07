package utill;

import java.nio.file.Path;
import java.nio.file.Paths;

public final class AppConfig {
    private static final String DEFAULT_DB_URL = "jdbc:mysql://localhost:3306/clothfystore?createDatabaseIfNotExist=true";
    private static final String DEFAULT_DB_USER = "root";
    private static final String DEFAULT_DB_PASSWORD = "1234";
    private static final String DEFAULT_HIBERNATE_SCHEMA_ACTION = "update";
    private static final String DEFAULT_ADMIN_USERNAME = "admin";
    private static final String DEFAULT_ADMIN_EMAIL = "admin@clothify.local";
    private static final String DEFAULT_ADMIN_PASSWORD = "admin123";
    private static final String DEFAULT_ITEM_IMAGE_DIRECTORY = Paths.get(System.getProperty("user.home"), ".clothify-store-pos", "item-images").toString();

    private AppConfig() {
    }

    public static String getDbUrl() {
        return getValue("clothify.db.url", "CLOTHIFY_DB_URL", DEFAULT_DB_URL);
    }

    public static String getDbUser() {
        return getValue("clothify.db.user", "CLOTHIFY_DB_USER", DEFAULT_DB_USER);
    }

    public static String getDbPassword() {
        return getValue("clothify.db.password", "CLOTHIFY_DB_PASSWORD", DEFAULT_DB_PASSWORD);
    }

    public static String getHibernateSchemaAction() {
        return getValue("clothify.hibernate.hbm2ddl", "CLOTHIFY_HIBERNATE_HBM2DDL", DEFAULT_HIBERNATE_SCHEMA_ACTION);
    }

    public static String getMailSender() {
        return getValue("clothify.mail.sender", "CLOTHIFY_MAIL_SENDER", "");
    }

    public static String getMailPassword() {
        return getValue("clothify.mail.password", "CLOTHIFY_MAIL_PASSWORD", "");
    }

    public static String getDefaultAdminUsername() {
        return getValue("clothify.admin.username", "CLOTHIFY_ADMIN_USERNAME", DEFAULT_ADMIN_USERNAME);
    }

    public static String getDefaultAdminEmail() {
        return getValue("clothify.admin.email", "CLOTHIFY_ADMIN_EMAIL", DEFAULT_ADMIN_EMAIL);
    }

    public static String getDefaultAdminPassword() {
        return getValue("clothify.admin.password", "CLOTHIFY_ADMIN_PASSWORD", DEFAULT_ADMIN_PASSWORD);
    }

    public static Path getItemImageDirectory() {
        return Paths.get(getValue("clothify.item.image.dir", "CLOTHIFY_ITEM_IMAGE_DIR", DEFAULT_ITEM_IMAGE_DIRECTORY));
    }

    public static boolean isMailConfigured() {
        return hasText(getMailSender()) && hasText(getMailPassword());
    }

    private static String getValue(String systemPropertyKey, String environmentKey, String defaultValue) {
        String systemPropertyValue = System.getProperty(systemPropertyKey);
        if (hasText(systemPropertyValue)) {
            return systemPropertyValue.trim();
        }

        String environmentValue = System.getenv(environmentKey);
        if (hasText(environmentValue)) {
            return environmentValue.trim();
        }

        return defaultValue;
    }

    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
