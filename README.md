# Clothify Store JavaFX POS System

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

![image](https://github.com/sharada-marasinha/clothify_store_pos-FX/assets/86095574/3bada364-d8f6-44e0-8c00-686078b2248d)


## Overview

Clothify Store is a JavaFX-based point of sale system for managing users, inventory, orders, suppliers, and reports.

## What was improved

- Safer app startup: the app now opens on the login screen instead of jumping straight to the dashboard.
- Startup admin seeding: the app now creates the `user` table if needed and inserts one default admin account on application startup.
- Reusable view navigation: repeated `FXMLLoader` scene-switching code was centralized into shared utilities.
- Better authentication compatibility: login now supports both BCrypt-hashed passwords and older plain-text records during transition.
- Configurable environment values: database, mail, startup admin settings, and item-image storage can now be overridden with system properties or environment variables.
- Less destructive Hibernate default: schema mode now defaults to `update` instead of `create`.
- Better inventory experience: add items now supports up to 5 stored images per item, a card-grid browser, and an item image carousel/detail viewer.
- Better Maven support: the project now has a JavaFX run configuration and a working JUnit 5 engine.

## Technologies Used

- Java 11
- JavaFX
- Maven
- MySQL
- Hibernate
- JasperReports

## Requirements

- JDK 11+
- Maven 3.8+
- MySQL

## Configuration

The app still has local-friendly defaults, but you can override them without editing source code.

### Supported system properties

- `clothify.db.url`
- `clothify.db.user`
- `clothify.db.password`
- `clothify.hibernate.hbm2ddl`
- `clothify.mail.sender`
- `clothify.mail.password`
- `clothify.admin.username`
- `clothify.admin.email`
- `clothify.admin.password`
- `clothify.item.image.dir`

### Supported environment variables

- `CLOTHIFY_DB_URL`
- `CLOTHIFY_DB_USER`
- `CLOTHIFY_DB_PASSWORD`
- `CLOTHIFY_HIBERNATE_HBM2DDL`
- `CLOTHIFY_MAIL_SENDER`
- `CLOTHIFY_MAIL_PASSWORD`
- `CLOTHIFY_ADMIN_USERNAME`
- `CLOTHIFY_ADMIN_EMAIL`
- `CLOTHIFY_ADMIN_PASSWORD`
- `CLOTHIFY_ITEM_IMAGE_DIR`

## Default startup admin

On startup, the app ensures one admin user exists. If no matching admin record is found by default username or email, it inserts:

- Username: `admin`
- Email: `admin@clothify.local`
- Password: `admin123`
- User type: `Admin`

Override those defaults with the admin config keys above if you want different startup credentials.

## Item images and browsing

The inventory page now supports richer item management:

- Each item can store up to **5 images**.
- Selected images are copied into an app-managed local folder.
- Saved items appear in a **card grid** with the first image as the lead preview.
- Clicking a card opens the selected item's **full details** and an **image carousel** with thumbnail navigation.

By default, item images are stored under:

- `%USERPROFILE%\.clothify-store-pos\item-images`

You can override that location with `clothify.item.image.dir` or `CLOTHIFY_ITEM_IMAGE_DIR`.

## Running locally

Use Maven to start the JavaFX app:

```powershell
mvn javafx:run
```

If you want to override the database at startup:

```powershell
mvn javafx:run "-Dclothify.db.url=jdbc:mysql://localhost:3306/clothfystore?createDatabaseIfNotExist=true" "-Dclothify.db.user=root" "-Dclothify.db.password=1234"
```

## Tests

Run the unit test suite with:

```powershell
mvn test
```

## Notes

- OTP email features require `CLOTHIFY_MAIL_SENDER` and `CLOTHIFY_MAIL_PASSWORD` to be set.
- The included disabled database integration test is intentionally excluded from the default unit-test flow.
- Report templates are loaded from `src/main/resources/report` so they also work from packaged builds.

## License

This project is licensed under the [MIT License](LICENSE).

