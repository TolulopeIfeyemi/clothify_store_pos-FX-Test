package controller;

import db.DBConnection;
import javafx.event.ActionEvent;
import javafx.scene.layout.AnchorPane;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.design.JasperDesign;
import net.sf.jasperreports.engine.xml.JRXmlLoader;
import net.sf.jasperreports.view.JasperViewer;
import utill.AppNavigator;

import java.io.IOException;
import java.io.InputStream;
import java.sql.SQLException;

public class SalesReportFormController {
    public AnchorPane LodeFormContent;

    public void backBtnOnAction(ActionEvent actionEvent) throws IOException {
        AppNavigator.setContent(LodeFormContent, "/view/dash_bord_form.fxml");
    }

    public void btnDailyReportOnAction(ActionEvent actionEvent) {
        try (InputStream reportStream = getClass().getResourceAsStream("/report/Clothfy.jrxml")) {
            if (reportStream == null) {
                throw new IllegalStateException("Report resource not found: /report/Clothfy.jrxml");
            }

            JasperDesign load = JRXmlLoader.load(reportStream);
            JasperReport jasperReport = JasperCompileManager.compileReport(load);
            JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, null, DBConnection.getInstance().getConnection());
            JasperExportManager.exportReportToPdfFile(jasperPrint, "customer_2.pdf");
            JasperViewer.viewReport(jasperPrint, false);
        } catch (JRException | SQLException | ClassNotFoundException | IOException e) {
            throw new RuntimeException(e);
        }
    }
}
