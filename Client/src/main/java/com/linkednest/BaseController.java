package com.linkednest;

import javafx.scene.control.Alert;

import java.io.IOException;

/**
 * Base class for every screen's controller.
 *
 * Anything that should be available on *every* page belongs here.
 * Right now that's the two navigation helpers; later this is also a
 * natural place for things like a shared reference to the logged-in
 * user, common alert/dialog helpers, etc.
 */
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
