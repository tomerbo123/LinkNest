package com.linkednest;

import javafx.fxml.FXML;
import javafx.scene.layout.StackPane;

/**
 * Controls the persistent app "frame": the top bar with the user icon,
 * and the content area that every other page is loaded into.
 *
 * This is loaded exactly once (right after login) so the user icon
 * never needs to be re-created per page.
 */
public class MainLayoutController extends BaseController {

    @FXML
    private StackPane contentArea;

    @FXML
    private void initialize() {
        ContentNavigator.setContentArea(contentArea);
        navigateTo("/com/linkednest/HomeView.fxml");
    }

    @FXML
    private void handleUserIconClicked() {
        navigateTo("/com/linkednest/SettingsView.fxml");
    }
}
