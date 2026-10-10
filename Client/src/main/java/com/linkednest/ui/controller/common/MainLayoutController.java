package com.linkednest.ui.controller.common;

import com.linkednest.ui.controller.base.BaseController;
import com.linkednest.ui.navigation.ContentNavigator;
import javafx.fxml.FXML;
import javafx.scene.control.ScrollPane;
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
    private ScrollPane contentScroll;

    @FXML
    private StackPane contentArea;

    @FXML
    private void initialize() {
        // Keeps short pages filling (and centered in) the visible area, while
        // still letting taller pages grow past it and trigger the scrollbar.
        contentArea.minHeightProperty().bind(contentScroll.heightProperty());

        ContentNavigator.setContentArea(contentArea);
        navigateTo("/com/linkednest/common/HomeView.fxml");
    }

    @FXML
    private void handleUserIconClicked() {
        navigateTo("/com/linkednest/common/SettingsView.fxml");
    }
}
