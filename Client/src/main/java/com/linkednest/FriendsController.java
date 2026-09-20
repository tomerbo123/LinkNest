package com.linkednest;

import javafx.fxml.FXML;

public class FriendsController extends BaseController {

    @FXML
    private void handleBackClicked() {
        navigateTo("/com/linkednest/HomeView.fxml");
    }
}
