package com.linkednest;

import javafx.fxml.FXML;

public class GroupsController extends BaseController {

    @FXML
    private void handleBackClicked() {
        navigateTo("/com/linkednest/HomeView.fxml");
    }
}
