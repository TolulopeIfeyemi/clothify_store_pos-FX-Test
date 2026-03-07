package utill;

import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.event.Event;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.net.URL;

public final class AppNavigator {
    private static final char RESOURCE_SEPARATOR = '/';
    private static final double RESIZABLE_STAGE_MIN_WIDTH = 1100;
    private static final double RESIZABLE_STAGE_MIN_HEIGHT = 720;
    private static final Duration LOADING_DELAY = Duration.millis(260);
    private static final Duration FADE_DURATION = Duration.millis(180);
    private static final String LOADING_STYLESHEET = "/css/loading.css";
    private static final String LOADING_MESSAGE = "Loading page...";
    private static final String STARTUP_MESSAGE = "Preparing application...";

    private AppNavigator() {
    }

    public static Parent loadView(String viewPath) throws IOException {
        return FXMLLoader.load(resolveResource(viewPath));
    }

    public static void showInitialScene(Stage stage, String viewPath, boolean resizable, String title) {
        StackPane loadingRoot = createLoadingHost(STARTUP_MESSAGE);
        stage.setScene(new Scene(loadingRoot));
        configureStage(stage, resizable, title);
        stage.show();

        PauseTransition pause = new PauseTransition(LOADING_DELAY);
        pause.setOnFinished(event -> swapScene(stage, viewPath, resizable, title));
        pause.play();
    }

    public static void setContent(AnchorPane container, String viewPath) {
        StackPane overlay = createLoadingOverlay(LOADING_MESSAGE);
        container.getChildren().add(overlay);
        anchorNode(overlay);

        PauseTransition pause = new PauseTransition(LOADING_DELAY);
        pause.setOnFinished(event -> {
            try {
                Parent content = loadView(viewPath);
                content.setOpacity(0);
                container.getChildren().setAll(content, overlay);
                anchorNode(content);
                anchorNode(overlay);
                playContentSwapAnimation(container, content, overlay);
            } catch (IOException e) {
                container.getChildren().remove(overlay);
                showNavigationError("Unable to load page", e);
            }
        });
        pause.play();
    }

    public static void switchScene(Event event, String viewPath, boolean resizable, String title) {
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        Scene currentScene = stage.getScene();
        if (currentScene == null) {
            showInitialScene(stage, viewPath, resizable, title);
            return;
        }

        StackPane loadingWrapper = wrapSceneRoot(currentScene.getRoot());
        currentScene.setRoot(loadingWrapper);
        StackPane overlay = createLoadingOverlay(LOADING_MESSAGE);
        loadingWrapper.getChildren().add(overlay);

        PauseTransition pause = new PauseTransition(LOADING_DELAY);
        pause.setOnFinished(actionEvent -> {
            if (!swapScene(stage, viewPath, resizable, title)) {
                loadingWrapper.getChildren().remove(overlay);
            }
        });
        pause.play();
    }

    private static boolean swapScene(Stage stage, String viewPath, boolean resizable, String title) {
        try {
            stage.setScene(new Scene(loadView(viewPath)));
            configureStage(stage, resizable, title);
            stage.show();
            return true;
        } catch (IOException e) {
            showNavigationError("Unable to open page", e);
            return false;
        }
    }

    private static void configureStage(Stage stage, boolean resizable, String title) {
        if (title != null && !title.isBlank()) {
            stage.setTitle(title);
        }
        stage.setResizable(resizable);
        stage.setMinWidth(resizable ? RESIZABLE_STAGE_MIN_WIDTH : 0);
        stage.setMinHeight(resizable ? RESIZABLE_STAGE_MIN_HEIGHT : 0);
        stage.sizeToScene();
        stage.centerOnScreen();
    }

    private static void playContentSwapAnimation(AnchorPane container, Parent content, StackPane overlay) {
        FadeTransition contentFade = new FadeTransition(FADE_DURATION, content);
        contentFade.setFromValue(0);
        contentFade.setToValue(1);

        FadeTransition overlayFade = new FadeTransition(FADE_DURATION, overlay);
        overlayFade.setFromValue(1);
        overlayFade.setToValue(0);
        overlayFade.setOnFinished(event -> container.getChildren().remove(overlay));

        contentFade.play();
        overlayFade.play();
    }

    private static StackPane wrapSceneRoot(Parent root) {
        if (root instanceof StackPane && Boolean.TRUE.equals(root.getProperties().get("app.navigator.loading.wrapper"))) {
            return (StackPane) root;
        }

        StackPane wrapper = new StackPane(root);
        wrapper.getProperties().put("app.navigator.loading.wrapper", true);
        applyLoadingStyles(wrapper);
        return wrapper;
    }

    private static StackPane createLoadingHost(String message) {
        StackPane host = new StackPane();
        applyLoadingStyles(host);
        host.getChildren().add(createLoadingOverlay(message));
        return host;
    }

    private static StackPane createLoadingOverlay(String message) {
        ProgressIndicator indicator = new ProgressIndicator();
        indicator.getStyleClass().add("app-loading-indicator");
        indicator.setMaxSize(72, 72);

        Label title = new Label(message);
        title.getStyleClass().add("app-loading-title");

        Label subtitle = new Label("Please wait a moment...");
        subtitle.getStyleClass().add("app-loading-subtitle");

        VBox card = new VBox(14, indicator, title, subtitle);
        card.setAlignment(Pos.CENTER);
        card.getStyleClass().add("app-loading-card");

        StackPane overlay = new StackPane(card);
        overlay.setAlignment(Pos.CENTER);
        overlay.getStyleClass().add("app-loading-overlay");
        overlay.setPickOnBounds(true);
        return overlay;
    }

    private static void applyLoadingStyles(Parent parent) {
        String loadingStylesheet = resolveStylesheet(LOADING_STYLESHEET);
        if (!parent.getStylesheets().contains(loadingStylesheet)) {
            parent.getStylesheets().add(loadingStylesheet);
        }
    }

    private static String resolveStylesheet(String path) {
        URL resource = AppNavigator.class.getResource(path);
        if (resource == null) {
            throw new IllegalStateException("Stylesheet not found: " + path);
        }
        return resource.toExternalForm();
    }

    private static void anchorNode(Node node) {
        AnchorPane.setTopAnchor(node, 0.0);
        AnchorPane.setRightAnchor(node, 0.0);
        AnchorPane.setBottomAnchor(node, 0.0);
        AnchorPane.setLeftAnchor(node, 0.0);
    }

    private static void showNavigationError(String message, Exception exception) {
        new Alert(Alert.AlertType.ERROR, message + ": " + exception.getMessage()).show();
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
