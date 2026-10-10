package com.linkednest.ui.groups;

import com.linkednest.service.GroupService;
import com.linkednest.ui.controller.base.BaseController;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.TextField;

public class JoinGroupController extends BaseController {

    @FXML
    private TextField groupIdField;

    private final GroupService groupService = new GroupService();

    @FXML
    private void handleSendJoinRequestClicked() {
        String groupId = groupIdField.getText().trim();
        if (groupId.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Missing ID", "Enter a group ID first.");
            return;
        }

        try {
            int val = groupService.joinGroup(groupId);
            groupIdField.clear();
            if (val == 400)
                showAlert(Alert.AlertType.INFORMATION, "INFO", "Joined group successfully.");
        } catch (Exception e) {
            Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Network Error", "Failed to send the join request."));
        }
    }

    @FXML
    private void handleBackClicked() {
        navigateTo("/com/linkednest/groups/GroupsView.fxml");
    }
}
