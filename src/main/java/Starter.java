import javafx.application.Application;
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
        AppNavigator.showInitialScene(stage, "/view/login_form.fxml", false, "Clothify Store POS");
    }
}
