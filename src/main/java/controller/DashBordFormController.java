package controller;

import com.jfoenix.controls.JFXButton;
import entity.User;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.event.ActionEvent;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.layout.AnchorPane;
import javafx.util.Duration;
import utill.AppNavigator;

import java.io.IOException;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.time.LocalTime;
import java.util.Date;
import java.util.ResourceBundle;

public class DashBordFormController implements Initializable {
    private static final String APP_TITLE = "Clothify Store POS";

    public AnchorPane LodeFormContent;
    public JFXButton btnReport;
    public Label lblUserName;
    public Label lblUserAType;
    public Label lblUserEmail;
    public Label lblDate;
    public Label lblTime;

    User user;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        loadDateAndTime();
    }

    public void btnOrderOnAction(ActionEvent actionEvent) throws IOException {
        AppNavigator.setContent(LodeFormContent, "/view/place_order_form.fxml");
    }

    public void logOutBtnOnAction(ActionEvent actionEvent) {
        try {
            AppNavigator.switchScene(actionEvent, "/view/login_form.fxml", false, APP_TITLE);
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR, e.getMessage()).show();
        }
    }

    public void btnItemOnAction(ActionEvent actionEvent) throws IOException {
        AppNavigator.setContent(LodeFormContent, "/view/add_items_form.fxml");
    }

    public void btnEmployeeOnAction(ActionEvent actionEvent) throws IOException {
        AppNavigator.setContent(LodeFormContent, "/view/employee_registration_form.fxml");
    }

    public void btnSupplierOnAction(ActionEvent actionEvent) throws IOException {
        AppNavigator.setContent(LodeFormContent, "/view/suppliers_form.fxml");
    }

    public void btnOrderDetailsOnAction(ActionEvent actionEvent) throws IOException {
        AppNavigator.setContent(LodeFormContent, "/view/order_details_form.fxml");
    }

    public void btnSalesReturnOnAction(ActionEvent actionEvent) throws IOException {
        AppNavigator.setContent(LodeFormContent, "/view/sales_return_form.fxml");
    }

    public void btnReportsOnAction(ActionEvent actionEvent) throws IOException {
        AppNavigator.setContent(LodeFormContent, "/view/sales_report_form.fxml");
    }

    Date date;

    private void loadDateAndTime() {
        date = new Date();
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd");
        lblDate.setText(f.format(date));

        Timeline time = new Timeline(new KeyFrame(Duration.ZERO, e -> {
            LocalTime cTime = LocalTime.now();
            lblTime.setText(
                    cTime.getHour() + ":" + cTime.getMinute() + ":" + cTime.getSecond()
            );
        }),
                new KeyFrame(Duration.seconds(1))
        );
        time.setCycleCount(Animation.INDEFINITE);
        time.play();
    }
}
