package com.linkednest.groups;

import co.il.groupshandling.GroupService;
import com.linkednest.BaseController;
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
            groupService.sendJoinRequest(groupId);
            groupIdField.clear();
            showAlert(Alert.AlertType.INFORMATION, "Request sent", "Your join request was sent.");
        } catch (Exception e) {
            Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Network Error", "Failed to send the join request."));
        }
    }

    @FXML
    private void handleBackClicked() {
        navigateTo("/com/linkednest/groups/GroupsView.fxml");
    }
}
