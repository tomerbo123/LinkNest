package com.linkednest.ui.groups;

import com.linkednest.service.GroupService;
import com.linkednest.ui.controller.base.BaseController;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.TextField;

public class CreateGroupController extends BaseController {

    private static final int MAX_NAME_LENGTH = 40;

    @FXML
    private TextField groupNameField;

    private final GroupService groupService = new GroupService();

    @FXML
    private void handleCreateClicked() {
        System.out.println("Create Clicked------------------------------------------");
        String name = groupNameField.getText().trim();

        if (name.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Missing name", "Enter a name for your group.");
            return;
        }
        if (name.length() > MAX_NAME_LENGTH) {
            showAlert(Alert.AlertType.WARNING, "Name too long",
                    "Group names can be at most " + MAX_NAME_LENGTH + " characters.");
            return;
        }

        try {
            groupService.createGroup(name);
            // Back to the list, which reloads and shows the new group.
            navigateTo("/com/linkednest/groups/GroupsView.fxml");
        } catch (Exception e) {
            Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Network Error", "Failed to create the group."));
        }
    }

    @FXML
    private void handleBackClicked() {
        navigateTo("/com/linkednest/groups/GroupsView.fxml");
    }
}