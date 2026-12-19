package com.linkednest.ui.groups;

import com.linkednest.model.AppState;
import com.linkednest.model.ChatSession;
import com.linkednest.model.User;
import com.linkednest.model.idables.Group;
import com.linkednest.model.idables.IDiable;
import com.linkednest.service.GroupService;
import com.linkednest.ui.controller.base.BaseController;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;

import java.util.Objects;

public class GroupSettingsController extends BaseController {

    @FXML private TextField serverNameField;
    @FXML private TextField serverIdField;
    @FXML private TextField ownerField;
    @FXML private TextField memberCountField;
    @FXML private TextField channelCountField;
    @FXML private Button copyIdButton;

    private final GroupService groupService = new GroupService();
    private Group group;

    @FXML
    private void initialize() {
        ChatSession<? extends IDiable> session = AppState.getCurrentChat();
        if (session == null || !(session.getCurrentInstance() instanceof Group g)) {
            Platform.runLater(this::handleBackClicked);
            return;
        }

        group = g;
        if (!Objects.equals(User.id, group.getOwnerId())) {
            Platform.runLater(this::handleBackClicked);
            return;
        }

        serverNameField.setText(group.getName());
        serverIdField.setText(group.getID());
        ownerField.setText(User.username != null ? User.username : User.id);

        try {
            groupService.fetchGroupData(group.getID());
            memberCountField.setText(String.valueOf(groupService.fetchParticipants(group.getID()).length()));
            channelCountField.setText(String.valueOf(groupService.fetchChannels(group.getID()).length()));
        } catch (Exception e) {
            memberCountField.setText("-");
            channelCountField.setText("-");
        }
    }

    @FXML
    private void handleCopyIdClicked() {
        if (group == null) {
            return;
        }
        ClipboardContent content = new ClipboardContent();
        content.putString(group.getID());
        Clipboard.getSystemClipboard().setContent(content);
        copyIdButton.setText("Copied!");
    }

    @FXML
    private void handleBackClicked() {
        navigateTo("/com/linkednest/groups/GroupView.fxml");
    }
}
