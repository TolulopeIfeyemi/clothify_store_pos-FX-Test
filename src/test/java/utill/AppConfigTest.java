package utill;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class AppConfigTest {
    @Test
    void returnsConfiguredSystemPropertyValues() {
        System.setProperty("clothify.db.url", "jdbc:mysql://localhost:3306/test_db");
        System.setProperty("clothify.db.user", "tester");
        System.setProperty("clothify.db.password", "secret");
        System.setProperty("clothify.hibernate.hbm2ddl", "validate");
        System.setProperty("clothify.admin.username", "boss");
        System.setProperty("clothify.admin.email", "boss@clothify.local");
        System.setProperty("clothify.admin.password", "super-secret");

        try {
            assertEquals("jdbc:mysql://localhost:3306/test_db", AppConfig.getDbUrl());
            assertEquals("tester", AppConfig.getDbUser());
            assertEquals("secret", AppConfig.getDbPassword());
            assertEquals("validate", AppConfig.getHibernateSchemaAction());
            assertEquals("boss", AppConfig.getDefaultAdminUsername());
            assertEquals("boss@clothify.local", AppConfig.getDefaultAdminEmail());
            assertEquals("super-secret", AppConfig.getDefaultAdminPassword());
            assertFalse(AppConfig.isMailConfigured());
        } finally {
            System.clearProperty("clothify.db.url");
            System.clearProperty("clothify.db.user");
            System.clearProperty("clothify.db.password");
            System.clearProperty("clothify.hibernate.hbm2ddl");
            System.clearProperty("clothify.admin.username");
            System.clearProperty("clothify.admin.email");
            System.clearProperty("clothify.admin.password");
        }
    }
}
