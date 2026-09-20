package com.linkednest;

import javafx.fxml.FXML;

public class HomeController extends BaseController {

    @FXML
    private void handleFriendsClicked() {
        navigateTo("/com/linkednest/FriendsView.fxml");
    }

    @FXML
    private void handleGroupsClicked() {
        navigateTo("/com/linkednest/GroupsView.fxml");
    }
}
