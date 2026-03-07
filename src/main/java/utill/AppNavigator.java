package utill;

import javafx.event.Event;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.AnchorPane;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;

public final class AppNavigator {
    private static final char RESOURCE_SEPARATOR = '/';
    private static final double RESIZABLE_STAGE_MIN_WIDTH = 1100;
    private static final double RESIZABLE_STAGE_MIN_HEIGHT = 720;

    private AppNavigator() {
    }

    public static Parent loadView(String viewPath) throws IOException {
        return FXMLLoader.load(resolveResource(viewPath));
    }

    public static void setContent(AnchorPane container, String viewPath) throws IOException {
        Parent content = loadView(viewPath);
        container.getChildren().setAll(content);
        AnchorPane.setTopAnchor(content, 0.0);
        AnchorPane.setRightAnchor(content, 0.0);
        AnchorPane.setBottomAnchor(content, 0.0);
        AnchorPane.setLeftAnchor(content, 0.0);
    }

    public static void switchScene(Event event, String viewPath, boolean resizable, String title) throws IOException {
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        stage.setScene(new Scene(loadView(viewPath)));
        if (title != null && !title.isBlank()) {
            stage.setTitle(title);
        }
        stage.setResizable(resizable);
        stage.setMinWidth(resizable ? RESIZABLE_STAGE_MIN_WIDTH : 0);
        stage.setMinHeight(resizable ? RESIZABLE_STAGE_MIN_HEIGHT : 0);
        stage.sizeToScene();
        stage.centerOnScreen();
        stage.show();
    }

    private static URL resolveResource(String viewPath) throws IOException {
        String normalizedPath = viewPath.charAt(0) == RESOURCE_SEPARATOR ? viewPath : RESOURCE_SEPARATOR + viewPath;
        URL resource = AppNavigator.class.getResource(normalizedPath);
        if (resource == null) {
            throw new IOException("View resource not found: " + normalizedPath);
        }
        return resource;
    }
}
