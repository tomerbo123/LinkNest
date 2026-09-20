package com.linkednest;

import javafx.fxml.FXML;

/**
 * Placeholder — the real Settings page will be built later.
 * Wired up now so the user icon has somewhere to go.
 */
public class SettingsController extends BaseController {

    @FXML
    private void handleBackClicked() {
        navigateTo("/com/linkednest/HomeView.fxml");
    }
}
