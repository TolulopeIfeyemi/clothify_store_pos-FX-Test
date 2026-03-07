import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import utill.AppNavigator;
import utill.StartupDataInitializer;

public class Starter extends Application {
    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) throws Exception {
        StartupDataInitializer.initialize();
        stage.setTitle("Clothify Store POS");
        stage.setScene(new Scene(AppNavigator.loadView("/view/login_form.fxml")));
        stage.setMinWidth(860);
        stage.setMinHeight(600);
        stage.setResizable(false);
        stage.sizeToScene();
        stage.centerOnScreen();
        stage.show();
    }
}
