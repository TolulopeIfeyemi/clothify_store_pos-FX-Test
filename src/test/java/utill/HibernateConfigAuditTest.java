package utill;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Hibernate Configuration Security Audit
 *
 * Reads hibernate.cfg.xml from the classpath and asserts each security-
 * relevant property against its expected safe value.
 *
 * COMPLIANCE FRAMEWORK:
 *   PCI DSS 3.4  — Sensitive data must not be logged in plaintext
 *   PCI DSS 4.1  — Data in transit must be encrypted (useSSL)
 *   CWE-532      — Insertion of Sensitive Information into Log File
 *   CWE-506      — Auto-schema modification (hbm2ddl.auto=create/update)
 *   OWASP A09    — Security Logging and Monitoring Failures (show_sql)
 *   OWASP A02    — Cryptographic Failures (no SSL on DB connection)
 *
 * RESULT SEMANTICS:
 *   PASS → configuration is secure for that property.
 *   FAIL → known misconfiguration confirmed; treat as a security finding.
 */
class HibernateConfigAuditTest {

    private static Map<String, String> hibernateProperties;

    @BeforeAll
    static void loadConfig() throws Exception {
        // Load hibernate.cfg.xml from the test classpath (same file used at runtime)
        InputStream is = HibernateConfigAuditTest.class
                .getResourceAsStream("/hibernate.cfg.xml");
        assertNotNull(is, "hibernate.cfg.xml must be present on the classpath");

        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        // Disable external entity processing to prevent XXE during test
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", false);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setExpandEntityReferences(false);

        DocumentBuilder builder = factory.newDocumentBuilder();
        // Suppress DTD download errors during test (no network access required)
        builder.setEntityResolver((publicId, systemId) -> {
            if (systemId != null && systemId.contains("hibernate")) {
                return new org.xml.sax.InputSource(new java.io.StringReader(""));
            }
            return null;
        });

        Document doc = builder.parse(is);
        doc.getDocumentElement().normalize();

        hibernateProperties = new HashMap<>();
        NodeList nodes = doc.getElementsByTagName("property");
        for (int i = 0; i < nodes.getLength(); i++) {
            org.w3c.dom.Element el = (org.w3c.dom.Element) nodes.item(i);
            String name  = el.getAttribute("name");
            String value = el.getTextContent().trim();
            hibernateProperties.put(name, value);
        }
    }

    // ------------------------------------------------------------------
    // TC-HBCFG-01  show_sql must be false
    //
    // When show_sql=true, Hibernate prints every SQL statement — including
    // data from SELECT results — to stdout. In a POS context this means
    // customer emails, passwords (hashed), order totals, employee NIC
    // numbers all appear in the console or system log in plaintext.
    //
    // CWE-532: Insertion of Sensitive Information into Log File
    // OWASP A09:2021 — Security Logging and Monitoring Failures
    // PCI DSS 3.4: Sensitive data must not be logged
    //
    // EXPECTED (secure): show_sql = false
    // ACTUAL: "true" → TEST FAILS → violation confirmed
    // ------------------------------------------------------------------
    @Test
    void tc_hbcfg_01_showSqlMustBeFalse() {
        String showSql = hibernateProperties.getOrDefault("show_sql", "false");

        assertFalse(Boolean.parseBoolean(showSql),
                "SECURITY FINDING [CWE-532 / PCI DSS 3.4 / OWASP A09]: " +
                "show_sql=true logs ALL SQL queries and their parameter values. " +
                "Customer emails, order data, and employee NIC numbers appear in " +
                "the console in plaintext. " +
                "Fix: set <property name=\"show_sql\">false</property>");
    }

    // ------------------------------------------------------------------
    // TC-HBCFG-02  hbm2ddl.auto must not be 'update' or 'create'
    //
    // Setting hbm2ddl.auto=update allows Hibernate to ALTER or ADD columns
    // at runtime — without a reviewed migration script. This can silently
    // corrupt the production schema and bypasses change-management controls.
    //
    // PCI DSS 6.4: All code changes must go through a controlled change
    //              management process.
    // CWE-506: Embedded Malicious Code (auto-modification of persistent state)
    // OWASP A04:2021 — Insecure Design
    //
    // EXPECTED (secure): "validate" (read-only schema check) or "none"
    // ACTUAL: "update" → TEST FAILS → violation confirmed
    // ------------------------------------------------------------------
    @Test
    void tc_hbcfg_02_hbm2ddlMustNotBeUpdate() {
        String schemaAction = hibernateProperties.getOrDefault(
                "hibernate.hbm2ddl.auto", "none");

        assertFalse(schemaAction.equals("update") || schemaAction.equals("create")
                        || schemaAction.equals("create-drop"),
                "SECURITY FINDING [PCI DSS 6.4 / CWE-506]: " +
                "hbm2ddl.auto='" + schemaAction + "' allows Hibernate to modify " +
                "the production schema at startup without a reviewed migration. " +
                "Fix: set to 'validate' and use Flyway/Liquibase for schema changes.");
    }

    // ------------------------------------------------------------------
    // TC-HBCFG-03  JDBC URL must enforce SSL
    //
    // MySQL connections without SSL transmit all queries — including login
    // credentials fetched from the user table — in cleartext. On a local
    // network or shared hosting this is interceptable via ARP spoofing.
    //
    // PCI DSS 4.1: Protect cardholder data with strong cryptography in transit
    // CWE-319: Cleartext Transmission of Sensitive Information
    // OWASP A02:2021 — Cryptographic Failures
    //
    // EXPECTED (secure): URL contains "useSSL=true"
    // ACTUAL: not present → TEST FAILS → violation confirmed
    // ------------------------------------------------------------------
    @Test
    void tc_hbcfg_03_jdbcUrlMustEnforceSsl() {
        String url = hibernateProperties.getOrDefault("connection.url", "");

        assertTrue(url.contains("useSSL=true"),
                "SECURITY FINDING [PCI DSS 4.1 / CWE-319]: " +
                "JDBC URL does not specify useSSL=true. " +
                "All MySQL traffic (including password hashes, emails, order data) " +
                "is transmitted in plaintext. " +
                "Fix: append '&useSSL=true&requireSSL=true' to the connection URL.");
    }

    // ------------------------------------------------------------------
    // TC-HBCFG-04  DB password in XML config must be externalised
    //
    // hibernate.cfg.xml is bundled inside the JAR. Any user who can read
    // the JAR (e.g., via jar -xf clothify.jar hibernate.cfg.xml) gets the
    // DB password in plaintext.
    //
    // CWE-256: Plaintext Storage of a Password
    // CWE-798: Use of Hard-Coded Credentials
    // PCI DSS 3.4: Sensitive authentication data cannot be stored in plaintext
    //
    // A properly externalised config uses a reference token, not a literal
    // password. One common pattern: "${DB_PASSWORD}" resolved at runtime
    // from an environment variable or secrets manager.
    // ------------------------------------------------------------------
    @Test
    void tc_hbcfg_04_dbPasswordShouldNotBeLiteralInXml() {
        String password = hibernateProperties.getOrDefault("connection.password", "");

        // If the password is a short, simple literal, it is hardcoded.
        // A properly externalised value would be a reference like ${DB_PASSWORD}.
        assertFalse(password.matches("[0-9]+") || password.equals("root") || password.equals("admin"),
                "SECURITY FINDING [CWE-256 / CWE-798 / PCI DSS 3.4]: " +
                "DB password '" + password + "' is a hardcoded literal in hibernate.cfg.xml. " +
                "This file is shipped inside the JAR and is trivially readable. " +
                "Fix: externalise via environment variable CLOTHIFY_DB_PASSWORD and " +
                "reference it with ${CLOTHIFY_DB_PASSWORD} or remove it from XML entirely.");
    }

    // ------------------------------------------------------------------
    // TC-HBCFG-05  DB URL must not use createDatabaseIfNotExist=true
    //
    // This flag requires the application DB user to have CREATE DATABASE
    // privilege — far beyond what a normal application needs. Violates
    // principle of least privilege.
    //
    // PCI DSS 7.1: Limit access to only what is needed
    // CWE-250: Execution with Unnecessary Privileges
    // ------------------------------------------------------------------
    @Test
    void tc_hbcfg_05_jdbcUrlMustNotAutoCreateDatabase() {
        String url = hibernateProperties.getOrDefault("connection.url", "");

        assertFalse(url.contains("createDatabaseIfNotExist=true"),
                "SECURITY FINDING [PCI DSS 7.1 / CWE-250]: " +
                "createDatabaseIfNotExist=true grants excessive DB privilege. " +
                "Fix: create the schema via a one-time DBA script, then remove this flag " +
                "and revoke CREATE DATABASE from the application DB user.");
    }
}
