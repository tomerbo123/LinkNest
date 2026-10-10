package com.linkednest.ui.controller.base;

import com.linkednest.ui.navigation.ContentNavigator;
import com.linkednest.ui.navigation.SceneManager;
import javafx.scene.control.Alert;

import java.io.IOException;

public abstract class BaseController {

    /** Replaces the whole window (e.g. leaving the Login screen for the app, or logging out). */
    protected void switchScene(String fxmlPath) {
        try {
            SceneManager.switchTo(fxmlPath);
        } catch (IOException e) {
            throw new RuntimeException("Failed to load scene: " + fxmlPath, e);
        }
    }

    /** Swaps the page shown inside MainLayout's content area (Home, Friends, Groups, Settings...). */
    protected void navigateTo(String fxmlPath) {
        try {
            ContentNavigator.navigateTo(fxmlPath);
        } catch (IOException e) {
            throw new RuntimeException("Failed to load page: " + fxmlPath, e);
        }
    }

    /**
     * Helper method to show JavaFX popup alerts.
     */
    protected void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
