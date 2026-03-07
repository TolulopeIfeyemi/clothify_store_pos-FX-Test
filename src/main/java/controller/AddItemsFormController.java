package controller;

import repository.custom.ItemDao;
import repository.DaoFactory;
import javafx.event.ActionEvent;
import javafx.scene.layout.AnchorPane;
import utill.AppNavigator;

import java.io.IOException;

public class AddItemsFormController {
    public AnchorPane LodeFormContent;

    ItemDao itemDao = DaoFactory.getDaoFactory().getDaoType(DaoFactory.DaoType.ITEM);

    public void backBtnOnAction(ActionEvent actionEvent) throws IOException {
        AppNavigator.setContent(LodeFormContent, "/view/dash_bord_form.fxml");
    }
}
