package frontend;

import frontend.controller.CatalogController;
import frontend.service.ApiClient;
import frontend.service.BackendManager;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class App extends Application {
    private BackendManager backendManager;

    @Override
    public void start(Stage stage) throws IOException {
        ApiClient api = new ApiClient();
        backendManager = new BackendManager(api);

        FXMLLoader loader = new FXMLLoader(getClass().getResource("/frontend/catalog.fxml"));
        loader.setControllerFactory(type -> {
            if (type == CatalogController.class) {
                return new CatalogController(api, backendManager);
            }
            try {
                return type.getDeclaredConstructor().newInstance();
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Não foi possível criar o controller " + type.getName(), e);
            }
        });

        Parent root = loader.load();
        Scene scene = new Scene(root, 1220, 780);
        scene.getStylesheets().add(getClass().getResource("/app.css").toExternalForm());

        stage.setTitle("Haras Prime · Leilão de Cavalos");
        stage.setMinWidth(980);
        stage.setMinHeight(680);
        stage.setScene(scene);
        stage.setOnHidden(event -> stopBackend());
        stage.show();
    }

    @Override
    public void stop() {
        stopBackend();
    }

    private void stopBackend() {
        if (backendManager != null) {
            backendManager.close();
            backendManager = null;
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
