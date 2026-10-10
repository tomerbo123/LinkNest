package com.linkednest.ui.navigation;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Swaps the whole window's content. Used only for big jumps such as
 * Login screen -> main app frame (and back, e.g. on log-out).
 *
 * For navigating between pages *inside* the app frame (Home, Friends,
 * Groups, Settings), see {@link ContentNavigator} instead.
 */
public final class SceneManager {

    private static Stage stage;

    private SceneManager() {
    }

    public static void setStage(Stage primaryStage) {
        stage = primaryStage;
    }

    public static void switchTo(String fxmlPath) throws IOException {
        FXMLLoader loader = new FXMLLoader(SceneManager.class.getResource(fxmlPath));
        Parent root = loader.load();

        Scene scene = stage.getScene();
        if (scene == null) {
            scene = new Scene(root, 480, 680);
            scene.getStylesheets().add(SceneManager.class.getResource("/styles.css").toExternalForm());
            stage.setScene(scene);
        } else {
            scene.setRoot(root);
        }
    }
}
