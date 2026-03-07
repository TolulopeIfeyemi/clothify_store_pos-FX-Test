package controller;

import com.jfoenix.controls.JFXComboBox;
import com.jfoenix.controls.JFXTextField;
import dto.SupplierDto;
import dto.tm.SupplierTM;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.AnchorPane;
import repository.DaoFactory;
import repository.custom.SupplierDao;
import utill.AppNavigator;

import java.io.IOException;
import java.net.URL;
import java.sql.SQLException;
import java.util.ResourceBundle;

public class SuppliersFormController implements Initializable {
    private static final String SUCCESS_MESSAGE = "Supplier saved successfully!";
    private static final String UPDATE_MESSAGE = "Supplier updated successfully!";
    private static final String GENERIC_ERROR_MESSAGE = "Something went wrong!";

    @FXML
    private AnchorPane LodeFormContent;
    @FXML
    private JFXTextField txtSupId;
    @FXML
    private JFXTextField txtSupContact;
    @FXML
    private JFXTextField txtSupCompany;
    @FXML
    private TableView<SupplierTM> supTable;
    @FXML
    private TableColumn<SupplierTM, Integer> colId;
    @FXML
    private TableColumn<SupplierTM, String> colTitle;
    @FXML
    private TableColumn<SupplierTM, String> colName;
    @FXML
    private TableColumn<SupplierTM, String> colCompany;
    @FXML
    private TableColumn<SupplierTM, String> colContact;
    @FXML
    private TableColumn<SupplierTM, String> colOption;
    @FXML
    private JFXComboBox<String> cmbSubTitle;
    @FXML
    private JFXTextField txtSupName;
    @FXML
    private JFXTextField txtSupMail;
    @FXML
    private TableView<Object> supItemTable;
    @FXML
    private TableColumn<Object, String> colItemCode;
    @FXML
    private TableColumn<Object, String> colDesc;
    @FXML
    private TableColumn<Object, Integer> colQty;

    private final SupplierDao supplierDao = DaoFactory.getDaoFactory().getDaoType(DaoFactory.DaoType.SUPPLIER);

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        colId.setCellValueFactory(new PropertyValueFactory<SupplierTM, Integer>("supplierId"));
        colTitle.setCellValueFactory(new PropertyValueFactory<SupplierTM, String>("title"));
        colName.setCellValueFactory(new PropertyValueFactory<SupplierTM, String>("supplierName"));
        colCompany.setCellValueFactory(new PropertyValueFactory<SupplierTM, String>("company"));
        colContact.setCellValueFactory(new PropertyValueFactory<SupplierTM, String>("contact"));
        colOption.setCellValueFactory(new PropertyValueFactory<SupplierTM, String>("email"));
        cmbSubTitle.setItems(FXCollections.observableArrayList("Mr", "Ms", "Mrs"));
        loadTable();
        supTable.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue != null) {
                setFormValues(newValue);
            }
        });
    }

    @FXML
    public void backBtnOnAction() throws IOException {
        AppNavigator.setContent(LodeFormContent, "/view/dash_bord_form.fxml");
    }

    @FXML
    public void btnSaveOnAction() {
        if (!validateForm()) {
            return;
        }

        try {
            boolean isSaved;
            String successMessage;
            if (txtSupId.getText() == null || txtSupId.getText().trim().isEmpty()) {
                isSaved = supplierDao.save(buildSupplierDto());
                successMessage = SUCCESS_MESSAGE;
            } else {
                isSaved = supplierDao.update(buildSupplierDto(), Integer.parseInt(txtSupId.getText().trim()));
                successMessage = UPDATE_MESSAGE;
            }

            if (isSaved) {
                new Alert(Alert.AlertType.INFORMATION, successMessage).show();
                loadTable();
                clearForm();
            } else {
                new Alert(Alert.AlertType.ERROR, GENERIC_ERROR_MESSAGE).show();
            }
        } catch (SQLException | ClassNotFoundException exception) {
            new Alert(Alert.AlertType.ERROR, exception.getMessage()).show();
        }
    }

    @FXML
    public void btnClearOnAction() {
        clearForm();
    }

    public void loadTable() {
        try {
            ObservableList<SupplierTM> list = FXCollections.observableArrayList(supplierDao.findAll());
            supTable.setItems(list);
        } catch (SQLException | ClassNotFoundException exception) {
            new Alert(Alert.AlertType.ERROR, exception.getMessage()).show();
        }
    }

    private SupplierDto buildSupplierDto() {
        return new SupplierDto(
                null,
                cmbSubTitle.getSelectionModel().getSelectedItem(),
                txtSupName.getText().trim(),
                txtSupContact.getText().trim(),
                txtSupCompany.getText().trim(),
                txtSupMail.getText().trim()
        );
    }

    private boolean validateForm() {
        if (cmbSubTitle.getSelectionModel().getSelectedItem() == null) {
            new Alert(Alert.AlertType.ERROR, "Select a title.").show();
            return false;
        }
        if (txtSupName.getText() == null || txtSupName.getText().trim().isEmpty()) {
            new Alert(Alert.AlertType.ERROR, "Enter the supplier name.").show();
            return false;
        }
        if (txtSupContact.getText() == null || txtSupContact.getText().trim().isEmpty()) {
            new Alert(Alert.AlertType.ERROR, "Enter the supplier contact.").show();
            return false;
        }
        if (txtSupCompany.getText() == null || txtSupCompany.getText().trim().isEmpty()) {
            new Alert(Alert.AlertType.ERROR, "Enter the supplier company.").show();
            return false;
        }
        if (txtSupMail.getText() == null || txtSupMail.getText().trim().isEmpty()) {
            new Alert(Alert.AlertType.ERROR, "Enter the supplier email.").show();
            return false;
        }
        return true;
    }

    private void setFormValues(SupplierTM supplier) {
        txtSupId.setText(String.valueOf(supplier.getSupplierId()));
        cmbSubTitle.getSelectionModel().select(supplier.getTitle());
        txtSupName.setText(supplier.getSupplierName());
        txtSupContact.setText(supplier.getContact());
        txtSupCompany.setText(supplier.getCompany());
        txtSupMail.setText(supplier.getEmail());
    }

    private void clearForm() {
        txtSupId.clear();
        txtSupName.clear();
        txtSupContact.clear();
        txtSupCompany.clear();
        txtSupMail.clear();
        cmbSubTitle.getSelectionModel().clearSelection();
        supTable.getSelectionModel().clearSelection();
    }
}
