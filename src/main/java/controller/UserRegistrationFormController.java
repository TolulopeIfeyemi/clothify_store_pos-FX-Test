package controller;

import com.jfoenix.controls.JFXButton;
import com.jfoenix.controls.JFXCheckBox;
import com.jfoenix.controls.JFXComboBox;
import com.jfoenix.controls.JFXPasswordField;
import com.jfoenix.controls.JFXTextField;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.layout.AnchorPane;
import utill.AppConfig;
import utill.AppNavigator;
import utill.CrudUtil;
import utill.PasswordUtil;

import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;
import java.net.URL;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Properties;
import java.util.Random;
import java.util.ResourceBundle;

public class UserRegistrationFormController implements Initializable {
    private static final String APP_TITLE = "Clothify Store POS";
    private static final Random RANDOM = new Random();
    private static final String EMAIL_REGEX = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$";

    @FXML
    private AnchorPane root;
    @FXML
    private JFXTextField txtAdminUserName;
    @FXML
    private JFXPasswordField txtAdminPassword;
    @FXML
    private JFXTextField txtAdminPasswordVisible;
    @FXML
    private JFXTextField txtUserName;
    @FXML
    private JFXTextField txtEmail;
    @FXML
    private JFXTextField txtOtp;
    @FXML
    private JFXButton btnSend;
    @FXML
    private JFXButton verifyBtn;
    @FXML
    private JFXComboBox<String> cmbUserType;
    @FXML
    private JFXPasswordField txtUserPassword;
    @FXML
    private JFXTextField txtUserPasswordVisible;
    @FXML
    private JFXPasswordField txtConformUserPassword;
    @FXML
    private JFXTextField txtConformUserPasswordVisible;
    @FXML
    private JFXCheckBox checkBoxAdminPassword;
    @FXML
    private JFXCheckBox checkBoxUserPassword;
    @FXML
    private JFXButton btnCreate;
    @FXML
    private Label lblStatus;
    @FXML
    private Label lblOtpHint;
    @FXML
    private Label lblPasswordHint;

    private boolean adminVerified;
    private boolean otpVerified;
    private String generatedOtp;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        cmbUserType.getItems().addAll("Admin", "User");
        bindPasswordVisibility(txtAdminPassword, txtAdminPasswordVisible, checkBoxAdminPassword);
        bindPasswordVisibility(txtUserPassword, txtUserPasswordVisible, checkBoxUserPassword);
        bindPasswordVisibility(txtConformUserPassword, txtConformUserPasswordVisible, checkBoxUserPassword);
        registerValidationListeners();
        resetWorkflow();
    }

    private void registerValidationListeners() {
        txtUserPassword.textProperty().addListener((observable, oldValue, newValue) -> updateCreateButtonState());
        txtConformUserPassword.textProperty().addListener((observable, oldValue, newValue) -> updateCreateButtonState());
        txtUserName.textProperty().addListener((observable, oldValue, newValue) -> updateCreateButtonState());
        txtEmail.textProperty().addListener((observable, oldValue, newValue) -> updateCreateButtonState());
        txtOtp.textProperty().addListener((observable, oldValue, newValue) -> updateCreateButtonState());
        cmbUserType.valueProperty().addListener((observable, oldValue, newValue) -> updateCreateButtonState());
    }

    private void bindPasswordVisibility(JFXPasswordField passwordField, JFXTextField visibleField, JFXCheckBox toggle) {
        visibleField.textProperty().bindBidirectional(passwordField.textProperty());
        visibleField.disableProperty().bind(passwordField.disableProperty());
        visibleField.managedProperty().bind(visibleField.visibleProperty());
        passwordField.managedProperty().bind(passwordField.visibleProperty());
        visibleField.visibleProperty().bind(toggle.selectedProperty());
        passwordField.visibleProperty().bind(toggle.selectedProperty().not());
    }

    @FXML
    public void backBtnOnAction(ActionEvent actionEvent) {
        try {
            AppNavigator.switchScene(actionEvent, "/view/login_form.fxml", false, APP_TITLE);
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    @FXML
    public void btnAdminCheckOnAction() {
        if (isBlank(txtAdminUserName.getText()) || isBlank(txtAdminPassword.getText())) {
            showError("Enter the admin username and password first.");
            return;
        }

        try (ResultSet resultSet = CrudUtil.execute(
                "SELECT user_name, password FROM user WHERE lower(user_type) = 'admin' AND user_name = ?",
                txtAdminUserName.getText().trim()
        )) {
            if (resultSet.next() && PasswordUtil.matches(txtAdminPassword.getText(), resultSet.getString("password"))) {
                adminVerified = true;
                otpVerified = false;
                generatedOtp = null;
                enableRegistrationIdentityFields(true);
                updateStatus("Admin verified. You can now enter the new user details.", "#2ecc71");
                lblOtpHint.setText("Send an OTP to confirm the new user's email.");
                updateCreateButtonState();
            } else {
                resetWorkflowAfterAdminFailure();
                showError("Admin username or password is incorrect.");
            }
        } catch (SQLException | ClassNotFoundException e) {
            showError(e.getMessage());
        }
    }

    @FXML
    public void btnOtpOnAction() {
        if (!adminVerified) {
            showError("Verify the admin account before sending an OTP.");
            return;
        }
        if (!validateIdentitySection()) {
            return;
        }

        try {
            if (isUserNameTaken(txtUserName.getText())) {
                showError("That username is already in use.");
                return;
            }
            if (isEmailTaken(txtEmail.getText())) {
                showError("That email address is already registered.");
                return;
            }
        } catch (SQLException | ClassNotFoundException e) {
            showError(e.getMessage());
            return;
        }

        generatedOtp = createOtp(6);
        otpVerified = false;
        txtOtp.clear();
        txtOtp.setDisable(false);
        verifyBtn.setDisable(false);

        if (AppConfig.isMailConfigured()) {
            try {
                sendEmail(generatedOtp, txtEmail.getText().trim());
                updateStatus("OTP sent to " + txtEmail.getText().trim(), "#3498db");
                lblOtpHint.setText("Enter the 6-digit OTP from the email to continue.");
            } catch (MessagingException e) {
                showError(e.getMessage());
                return;
            }
        } else {
            new Alert(Alert.AlertType.INFORMATION,
                    "Mail is not configured on this machine. Development OTP: " + generatedOtp).show();
            updateStatus("Mail isn't configured, so a development OTP was shown locally.", "#f1c40f");
            lblOtpHint.setText("Use the displayed development OTP to continue.");
        }

        updateCreateButtonState();
    }

    @FXML
    public void verifyBtnOnAction() {
        if (generatedOtp == null) {
            showError("Send the OTP first.");
            return;
        }
        if (!generatedOtp.equals(txtOtp.getText().trim())) {
            otpVerified = false;
            updateStatus("OTP verification failed. Please try again.", "#ff7675");
            updateCreateButtonState();
            showError("Invalid OTP.");
            return;
        }

        otpVerified = true;
        cmbUserType.setDisable(false);
        txtUserPassword.setDisable(false);
        txtConformUserPassword.setDisable(false);
        updateStatus("OTP verified. Choose a user type and set the password.", "#2ecc71");
        lblPasswordHint.setText("Use at least 6 characters. Both password fields must match.");
        updateCreateButtonState();
    }

    @FXML
    public void btnCreateOnAction() {
        if (!adminVerified || !otpVerified) {
            showError("Complete the admin and OTP verification steps first.");
            return;
        }
        if (!validateIdentitySection() || !validatePasswordSection()) {
            return;
        }

        try {
            if (isUserNameTaken(txtUserName.getText())) {
                showError("That username is already in use.");
                return;
            }
            if (isEmailTaken(txtEmail.getText())) {
                showError("That email address is already registered.");
                return;
            }

            boolean isSaved = CrudUtil.execute(
                    "INSERT INTO user (user_name, email, password, user_type) VALUES (?, ?, ?, ?)",
                    txtUserName.getText().trim(),
                    txtEmail.getText().trim(),
                    PasswordUtil.hash(txtUserPassword.getText()),
                    cmbUserType.getSelectionModel().getSelectedItem()
            );

            if (isSaved) {
                new Alert(Alert.AlertType.INFORMATION, "User registered successfully.").show();
                resetWorkflow();
            } else {
                showError("Unable to save the user account.");
            }
        } catch (SQLException | ClassNotFoundException e) {
            showError(e.getMessage());
        }
    }

    @FXML
    public void checkBoxUserPasswordOnAction() {
        // Binding keeps the visible text fields in sync.
    }

    @FXML
    public void checkBoxAdminPasswordOnAction() {
        // Binding keeps the visible text field in sync.
    }

    private boolean validateIdentitySection() {
        if (isBlank(txtUserName.getText())) {
            showError("Enter a username for the new account.");
            return false;
        }
        if (isBlank(txtEmail.getText())) {
            showError("Enter an email address for the new account.");
            return false;
        }
        if (!txtEmail.getText().trim().matches(EMAIL_REGEX)) {
            showError("Enter a valid email address.");
            return false;
        }
        return true;
    }

    private boolean validatePasswordSection() {
        if (cmbUserType.getSelectionModel().getSelectedItem() == null) {
            showError("Select a user type.");
            return false;
        }
        if (txtUserPassword.getText().trim().length() < 6) {
            showError("Password must be at least 6 characters long.");
            return false;
        }
        if (!txtUserPassword.getText().equals(txtConformUserPassword.getText())) {
            showError("Passwords do not match.");
            return false;
        }
        return true;
    }

    private boolean isUserNameTaken(String userName) throws SQLException, ClassNotFoundException {
        try (ResultSet resultSet = CrudUtil.execute(
                "SELECT id FROM user WHERE lower(user_name) = lower(?)",
                userName.trim()
        )) {
            return resultSet.next();
        }
    }

    private boolean isEmailTaken(String email) throws SQLException, ClassNotFoundException {
        try (ResultSet resultSet = CrudUtil.execute(
                "SELECT id FROM user WHERE lower(email) = lower(?)",
                email.trim()
        )) {
            return resultSet.next();
        }
    }

    private void sendEmail(String otp, String recipient) throws MessagingException {
        String sender = AppConfig.getMailSender();
        String mailPassword = AppConfig.getMailPassword();

        Properties props = new Properties();
        props.put("mail.smtp.host", "smtp.gmail.com");
        props.put("mail.smtp.port", "587");
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");

        Session session = Session.getInstance(props, new javax.mail.Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(sender, mailPassword);
            }
        });

        Message message = new MimeMessage(session);
        message.setFrom(new InternetAddress(sender));
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipient));
        message.setSubject("Clothify registration OTP");
        message.setText("Your Clothify OTP is " + otp + ". It expires when you generate a new one.");
        Transport.send(message);
    }

    private String createOtp(int length) {
        String numbers = "0123456789";
        StringBuilder builder = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            builder.append(numbers.charAt(RANDOM.nextInt(numbers.length())));
        }
        return builder.toString();
    }

    private void enableRegistrationIdentityFields(boolean enabled) {
        txtUserName.setDisable(!enabled);
        txtEmail.setDisable(!enabled);
        btnSend.setDisable(!enabled);
    }

    private void updateCreateButtonState() {
        boolean passwordsMatch = txtUserPassword.getText().equals(txtConformUserPassword.getText());
        boolean canCreate = adminVerified
                && otpVerified
                && !isBlank(txtUserName.getText())
                && !isBlank(txtEmail.getText())
                && txtEmail.getText().trim().matches(EMAIL_REGEX)
                && cmbUserType.getSelectionModel().getSelectedItem() != null
                && txtUserPassword.getText().trim().length() >= 6
                && passwordsMatch;
        btnCreate.setDisable(!canCreate);

        if (isBlank(txtUserPassword.getText()) && isBlank(txtConformUserPassword.getText())) {
            lblPasswordHint.setText("Use at least 6 characters. Both password fields must match.");
        } else if (!passwordsMatch) {
            lblPasswordHint.setText("Passwords don't match yet.");
        } else {
            lblPasswordHint.setText("Passwords match.");
        }
    }

    private void resetWorkflow() {
        adminVerified = false;
        otpVerified = false;
        generatedOtp = null;

        txtAdminUserName.clear();
        txtAdminPassword.clear();
        checkBoxAdminPassword.setSelected(false);

        txtUserName.clear();
        txtEmail.clear();
        txtOtp.clear();
        txtUserPassword.clear();
        txtConformUserPassword.clear();
        checkBoxUserPassword.setSelected(false);
        cmbUserType.getSelectionModel().clearSelection();

        enableRegistrationIdentityFields(false);
        txtOtp.setDisable(true);
        verifyBtn.setDisable(true);
        cmbUserType.setDisable(true);
        txtUserPassword.setDisable(true);
        txtConformUserPassword.setDisable(true);
        btnCreate.setDisable(true);

        lblOtpHint.setText("Verify an admin first, then send an OTP to the new user's email.");
        lblPasswordHint.setText("Use at least 6 characters. Both password fields must match.");
        updateStatus("Waiting for admin verification.", "#dfe6e9");
    }

    private void resetWorkflowAfterAdminFailure() {
        adminVerified = false;
        otpVerified = false;
        generatedOtp = null;
        txtUserName.clear();
        txtEmail.clear();
        txtOtp.clear();
        txtUserPassword.clear();
        txtConformUserPassword.clear();
        cmbUserType.getSelectionModel().clearSelection();
        enableRegistrationIdentityFields(false);
        txtOtp.setDisable(true);
        verifyBtn.setDisable(true);
        cmbUserType.setDisable(true);
        txtUserPassword.setDisable(true);
        txtConformUserPassword.setDisable(true);
        btnCreate.setDisable(true);
        lblOtpHint.setText("Verify an admin first, then send an OTP to the new user's email.");
        lblPasswordHint.setText("Use at least 6 characters. Both password fields must match.");
        updateStatus("Waiting for admin verification.", "#dfe6e9");
    }

    private void updateStatus(String message, String color) {
        lblStatus.setText(message);
        lblStatus.setStyle("-fx-text-fill: " + color + "; -fx-font-size: 13px; -fx-font-weight: bold;");
    }

    private void showError(String message) {
        updateStatus(message, "#ff7675");
        new Alert(Alert.AlertType.ERROR, message).show();
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
