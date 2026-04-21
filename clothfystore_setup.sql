-- =============================================================
-- Clothify Store POS — Database Setup Script
-- Run this in the MySQL CLI to create the full schema.
--
-- Usage:
--   mysql -u root -p < clothfystore_setup.sql
-- OR paste each block manually after logging in with:
--   mysql -u root -p
-- =============================================================

CREATE DATABASE IF NOT EXISTS clothfystore
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE clothfystore;

-- -------------------------------------------------------------
-- user
-- Also created by StartupDataInitializer on app first-run.
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `user` (
    id          INT          NOT NULL AUTO_INCREMENT,
    user_name   VARCHAR(100) NOT NULL,
    email       VARCHAR(150) NOT NULL,
    password    VARCHAR(255) NOT NULL,
    user_type   VARCHAR(50)  NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_email    (email),
    UNIQUE KEY uk_user_name     (user_name)
);

-- -------------------------------------------------------------
-- employee
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `employee` (
    emp_id          INT          NOT NULL AUTO_INCREMENT,
    title           VARCHAR(255),
    name            VARCHAR(255),
    nic             VARCHAR(255),
    dob             VARCHAR(255),
    bank_account_no VARCHAR(255),
    bank_branch     VARCHAR(255),
    contact         VARCHAR(255),
    address         VARCHAR(255),
    PRIMARY KEY (emp_id)
);

-- -------------------------------------------------------------
-- supplier
-- Uses GenerationType.AUTO — Hibernate may also create a
-- hibernate_sequence table on first run; that is normal.
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `supplier` (
    supplier_id   INT          NOT NULL,
    title         VARCHAR(255),
    supplier_name VARCHAR(255),
    contact       VARCHAR(255),
    company       VARCHAR(255),
    email         VARCHAR(255),
    PRIMARY KEY (supplier_id)
);

-- -------------------------------------------------------------
-- item
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `item` (
    id            INT          NOT NULL AUTO_INCREMENT,
    item_code     VARCHAR(255),
    description   VARCHAR(255),
    quantity      INT          NOT NULL DEFAULT 0,
    selling_price DOUBLE       NOT NULL DEFAULT 0,
    buying_price  DOUBLE       NOT NULL DEFAULT 0,
    type          VARCHAR(255),
    size          VARCHAR(255),
    supplier_id   VARCHAR(255),
    image_path1   VARCHAR(500),
    image_path2   VARCHAR(500),
    image_path3   VARCHAR(500),
    image_path4   VARCHAR(500),
    image_path5   VARCHAR(500),
    PRIMARY KEY (id)
);

-- -------------------------------------------------------------
-- order  (backtick required — reserved word in MySQL)
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `order` (
    id               INT          NOT NULL AUTO_INCREMENT,
    order_id         VARCHAR(255),
    date             VARCHAR(255),
    total_discount   DOUBLE       NOT NULL DEFAULT 0,
    total            DOUBLE       NOT NULL DEFAULT 0,
    emp_id           VARCHAR(255),
    customer_name    VARCHAR(255),
    customer_email   VARCHAR(255),
    customer_contact VARCHAR(255),
    PRIMARY KEY (id)
);

-- -------------------------------------------------------------
-- order_detail
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `order_detail` (
    id           INT     NOT NULL AUTO_INCREMENT,
    order_id     VARCHAR(255),
    item_code    VARCHAR(255),
    qty          INT     NOT NULL DEFAULT 0,
    unit_price   DOUBLE  NOT NULL DEFAULT 0,
    total_profit DOUBLE  NOT NULL DEFAULT 0,
    discount     DOUBLE  NOT NULL DEFAULT 0,
    PRIMARY KEY (id)
);

-- -------------------------------------------------------------
-- payment
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `payment` (
    payment_id    VARCHAR(255) NOT NULL,
    cash          DOUBLE       NOT NULL DEFAULT 0,
    balance       DOUBLE       NOT NULL DEFAULT 0,
    date          VARCHAR(255),
    is_pay_by_cash BIT         NOT NULL DEFAULT 0,
    order_id      VARCHAR(255),
    PRIMARY KEY (payment_id)
);

-- -------------------------------------------------------------
-- sales_return
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `sales_return` (
    return_id VARCHAR(255) NOT NULL,
    order_id  VARCHAR(255),
    total     DOUBLE       NOT NULL DEFAULT 0,
    date      VARCHAR(255),
    PRIMARY KEY (return_id)
);

-- -------------------------------------------------------------
-- sales_return_details
-- (No @Id on the entity — Hibernate will manage without PK)
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `sales_return_details` (
    return_id  VARCHAR(255),
    item_code  VARCHAR(255),
    qty        INT    NOT NULL DEFAULT 0,
    discount   DOUBLE NOT NULL DEFAULT 0,
    unit_price DOUBLE NOT NULL DEFAULT 0,
    amount     DOUBLE NOT NULL DEFAULT 0
);

-- -------------------------------------------------------------
-- supplier_invoice
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `supplier_invoice` (
    invoice_id  VARCHAR(255) NOT NULL,
    supplier_id VARCHAR(255),
    item_code   VARCHAR(255),
    date        VARCHAR(255),
    qty         INT NOT NULL DEFAULT 0,
    PRIMARY KEY (invoice_id)
);

-- -------------------------------------------------------------
-- supplies
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `supplies` (
    id          INT          NOT NULL,
    name        VARCHAR(255),
    item_code   VARCHAR(255),
    description VARCHAR(255),
    qty         INT NOT NULL DEFAULT 0,
    PRIMARY KEY (id)
);

-- -------------------------------------------------------------
-- Default admin user
-- DO NOT insert this manually — the password must be a real
-- BCrypt hash, which only Java can generate correctly.
--
-- After running this SQL script, do ONE of these:
--
--   Option A (easiest): run the app once
--     mvn javafx:run
--   StartupDataInitializer will auto-insert the admin row
--   with a properly hashed password.
--
--   Option B (no JavaFX needed): run the seed test
--     In VS Code Test Explorer, run HibernateConfigAuditTest
--   The app initializer is called inside that test.
-- -------------------------------------------------------------

-- -------------------------------------------------------------
-- Verify everything was created
-- -------------------------------------------------------------
SELECT 'Schema ready. Tables created:' AS status;
SHOW TABLES;
