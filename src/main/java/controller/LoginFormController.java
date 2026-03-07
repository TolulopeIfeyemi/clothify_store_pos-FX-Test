package controller;

import com.jfoenix.controls.JFXPasswordField;
import com.jfoenix.controls.JFXTextField;
import entity.User;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.input.MouseEvent;
import utill.AppNavigator;
import utill.CrudUtil;
import utill.PasswordUtil;

import java.sql.ResultSet;
import java.sql.SQLException;

public class LoginFormController {
    private static final String APP_TITLE = "Clothify Store POS";

    @FXML
    private JFXTextField txtEmail;
    @FXML
    private JFXPasswordField txtPassword;

    @FXML
    public void btnLoginOnAction(ActionEvent actionEvent) {
        User user = getLogInUser();
        if (user != null) {
            try {
                AppNavigator.switchScene(actionEvent, "/view/dash_bord_form.fxml", true, APP_TITLE);
            } catch (Exception e) {
                new Alert(Alert.AlertType.ERROR, e.getMessage()).show();
            }
        } else {
            new Alert(Alert.AlertType.ERROR, "Your Password or Email incorrect try again!").show();
        }
    }

    public User getLogInUser() {
        try (ResultSet rst = CrudUtil.execute("SELECT * FROM user WHERE email = ?", txtEmail.getText().trim())) {
            while (rst.next()) {
                String userType = rst.getString("user_type");
                if (isAllowedUserType(userType) && PasswordUtil.matches(txtPassword.getText(), rst.getString("password"))) {
                    return new User(
                            rst.getInt("id"),
                            rst.getString("user_name"),
                            rst.getString("email"),
                            rst.getString("password"),
                            userType
                    );
                }
            }
        } catch (SQLException | ClassNotFoundException e) {
            new Alert(Alert.AlertType.ERROR, e.getMessage()).show();
        }
        return null;
    }

    private boolean isAllowedUserType(String userType) {
        return userType != null && (userType.equalsIgnoreCase("admin") || userType.equalsIgnoreCase("user"));
    }

    @FXML
    public void lblMouseClickOnAction(MouseEvent mouseEvent) {
        try {
            AppNavigator.switchScene(mouseEvent, "/view/forgot_password_form.fxml", false, APP_TITLE);
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR, e.getMessage()).show();
        }
    }

    @FXML
    public void lblRegisterMouseClickOnAction(MouseEvent mouseEvent) {
        try {
            AppNavigator.switchScene(mouseEvent, "/view/user_registration_form.fxml", false, APP_TITLE);
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR, e.getMessage()).show();
        }
    }
}
