package com.linkednest.ui.navigation;

import com.linkednest.ui.controller.base.BaseController;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.layout.StackPane;

import java.io.IOException;

/**
 * Handles navigation *inside* the persistent app frame (MainLayout).
 * MainLayoutController registers its content StackPane here once, and
 * every page controller (via {@link BaseController}) can then ask to
 * swap what's shown there without needing a reference to MainLayoutController.
 */
public final class ContentNavigator {

    private static StackPane contentArea;

    private ContentNavigator() {
    }

    public static void setContentArea(StackPane area) {
        contentArea = area;
    }

    public static void navigateTo(String fxmlPath) throws IOException {
        FXMLLoader loader = new FXMLLoader(ContentNavigator.class.getResource(fxmlPath));
        Parent page = loader.load();
        contentArea.getChildren().setAll(page);
    }
}
