package controller;

import javafx.fxml.FXML;
import javafx.scene.layout.AnchorPane;
import utill.AppNavigator;

import java.io.IOException;

public class OrderDetailsFormController {
    @FXML
    @SuppressWarnings("unused")
    private AnchorPane lodeFormContent;

    @FXML
    public void backBtnOnAction() throws IOException {
        AppNavigator.setContent(lodeFormContent, "/view/dash_bord_form.fxml");
    }
}
