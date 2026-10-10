package com.linkednest.ui.controller.common;

import com.linkednest.ui.controller.base.BaseController;
import javafx.fxml.FXML;

public class HomeController extends BaseController {

    @FXML
    private void handleFriendsClicked() {
        navigateTo("/com/linkednest/friends/FriendsView.fxml");
    }

    @FXML
    private void handleGroupsClicked() {
        navigateTo("/com/linkednest/groups/GroupsView.fxml");
    }
}
