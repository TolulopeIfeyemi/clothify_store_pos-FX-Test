package controller;

import com.jfoenix.controls.JFXButton;
import com.jfoenix.controls.JFXPasswordField;
import com.jfoenix.controls.JFXTextField;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.event.ActionEvent;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import utill.AppConfig;
import utill.AppNavigator;
import utill.CrudUtil;
import utill.PasswordUtil;

import javax.mail.*;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;
import java.net.URL;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Properties;
import java.util.Random;
import java.util.ResourceBundle;
import java.util.concurrent.atomic.AtomicReference;

public class ForgotPasswordFormController implements Initializable {
    public JFXPasswordField txtPassword;
    public JFXPasswordField txtConfirmPassword;
    public JFXTextField txtEmail;
    public JFXTextField txtOtp;
    public JFXButton btnSaved;
    public JFXButton btnOk;

    StringProperty variable = new SimpleStringProperty("");
    StringProperty variable2 = new SimpleStringProperty("");
    char[] otp;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        txtPassword.textProperty().bindBidirectional(variable);
        txtConfirmPassword.textProperty().bindBidirectional(variable2);
        AtomicReference<String> val1 = new AtomicReference<>("");
        AtomicReference<String> val2 = new AtomicReference<>("");
        variable.addListener((observable, oldValue, newValue) -> {
            val1.set(newValue);
            conformPassword(val1, val2);
        });
        variable2.addListener((observable, oldValue, newValue) -> {
            val2.set(newValue);
            conformPassword(val1, val2);
        });
    }

    public void conformPassword(AtomicReference<String> newValueTxt1, AtomicReference<String> newValueTxt2) {
        if (txtPassword.getText().equals("") && txtConfirmPassword.getText().equals("")) {
            btnSaved.setDisable(true);
        } else if (newValueTxt1.get().equals(newValueTxt2.get())) {
            btnSaved.setDisable(false);
        } else {
            btnSaved.setDisable(true);
        }
    }

    public void backBtnOnAction(ActionEvent actionEvent) {
        try {
            AppNavigator.switchScene(actionEvent, "/view/login_form.fxml", false, "Clothify Store POS");
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR, e.getMessage()).show();
        }
    }

    public void btnSentOtpOnAction(ActionEvent actionEvent) {
        if (!txtEmail.getText().trim().isEmpty()) {
            sendEmail();
        }
    }

    public void btnOkOtpOnAction(ActionEvent actionEvent) {
        if (otp == null) {
            new Alert(Alert.AlertType.ERROR, "Send the OTP first.").show();
            return;
        }

        String generatedOtp = new String(otp);
        if (txtOtp.getText().trim().equals(generatedOtp)) {
            new Alert(Alert.AlertType.INFORMATION, "OTP Matched :)").show();
            txtPassword.setDisable(false);
            txtConfirmPassword.setDisable(false);
        } else {
            txtPassword.setDisable(true);
            txtConfirmPassword.setDisable(true);
            btnSaved.setDisable(true);
            new Alert(Alert.AlertType.ERROR, "invalid OTP :(").show();
        }
    }

    public char[] getOtp(int len) {
        String numbers = "0123456789";
        Random rNd = new Random();
        char[] generatedOtp = new char[len];
        for (int i = 0; i < len; i++) {
            generatedOtp[i] = numbers.charAt(rNd.nextInt(numbers.length()));
        }
        return generatedOtp;
    }

    public void sendEmail() {
        if (!AppConfig.isMailConfigured()) {
            new Alert(Alert.AlertType.ERROR, "Mail is not configured. Set CLOTHIFY_MAIL_SENDER and CLOTHIFY_MAIL_PASSWORD.").show();
            return;
        }

        String sender = AppConfig.getMailSender();
        String recipient = txtEmail.getText().trim();
        try {
            ResultSet resultSet = CrudUtil.execute("SELECT * FROM user WHERE email = ?;", recipient);
            if (resultSet.next()) {
                otp = getOtp(6);
                String password = AppConfig.getMailPassword();

                Properties props = new Properties();
                props.put("mail.smtp.host", "smtp.gmail.com");
                props.put("mail.smtp.port", "587");
                props.put("mail.smtp.auth", "true");
                props.put("mail.smtp.starttls.enable", "true");

                Session session = Session.getInstance(props,
                        new javax.mail.Authenticator() {
                            protected PasswordAuthentication getPasswordAuthentication() {
                                return new PasswordAuthentication(sender, password);
                            }
                        }
                );

                try {
                    Message message = new MimeMessage(session);
                    message.setFrom(new InternetAddress(sender));
                    message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipient));
                    message.setSubject("Change your Clothify password");
                    message.setText(new String(otp) + " is your authentication setup code.\n\nHotline: +94779911825");
                    Transport.send(message);
                    new Alert(Alert.AlertType.INFORMATION, "OTP has been sent. Please check your email.").show();
                    txtOtp.setDisable(false);
                    btnOk.setDisable(false);

                } catch (MessagingException e) {
                    new Alert(Alert.AlertType.ERROR, e.getMessage()).show();
                }

            } else {
                new Alert(Alert.AlertType.ERROR, "Email not found !").show();
            }
        } catch (SQLException | ClassNotFoundException e) {
            new Alert(Alert.AlertType.ERROR, e.getMessage()).show();
        }
    }

    public void btnSavedOnAction(ActionEvent actionEvent) {
        try {
            boolean isUpdate = CrudUtil.execute("UPDATE user SET password = ? WHERE email = ?;",
                    PasswordUtil.hash(txtConfirmPassword.getText()),
                    txtEmail.getText().trim());
            if (isUpdate) {
                new Alert(Alert.AlertType.INFORMATION, "Your password change Success !").show();
            } else {
                new Alert(Alert.AlertType.ERROR, "Your password change Failed !").show();
            }
        } catch (SQLException | ClassNotFoundException e) {
            new Alert(Alert.AlertType.ERROR, e.getMessage()).show();
        }
    }
}
