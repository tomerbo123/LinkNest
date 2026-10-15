package com.linkednest.ui.groups;

import com.linkednest.model.AppState;
import com.linkednest.model.idables.Group;
import com.linkednest.service.GroupService;
import com.linkednest.model.ChatSession;
import com.linkednest.ui.controller.base.BaseController;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.json.JSONArray;

import java.util.List;

public class GroupsController extends BaseController {

    @FXML
    private VBox groupsContainer;

    private final GroupService groupService = new GroupService();

    @FXML
    private void initialize() {
        loadGroups();
    }

    private void loadGroups() {
        try {
            JSONArray groupsJson = groupService.fetchGroups();
            renderGroups(GroupService.parseGroups(groupsJson));
        } catch (Exception e) {
            Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Network Error", "Failed to load groups."));
        }
    }

    private void renderGroups(List<Group> groups) {
        groupsContainer.getChildren().clear();

        if (groups.isEmpty()) {
            Label emptyLabel = new Label("No groups yet");
            emptyLabel.getStyleClass().add("page-subtitle");
            groupsContainer.getChildren().add(emptyLabel);
            return;
        }

        for (Group group : groups) {
            groupsContainer.getChildren().add(buildGroupRow(group));
        }
    }

    private HBox buildGroupRow(Group group) {
        Label nameLabel = new Label(group.getName());
        nameLabel.getStyleClass().add("friend-name");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button exitButton = new Button("Exit");
        exitButton.getStyleClass().add("remove-button");
        exitButton.setOnAction(e -> handleExitGroup(group));
        // Stop the click from also bubbling up and opening the group.
        exitButton.addEventHandler(MouseEvent.MOUSE_CLICKED, MouseEvent::consume);

        HBox row = new HBox(10, nameLabel, spacer, exitButton);
        row.getStyleClass().add("friend-row");
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(10, 14, 10, 14));
        row.setOnMouseClicked(e -> handleGroupClicked(group));
        return row;
    }

    private void handleGroupClicked(Group group) {
        ChatSession<Group> chatSession = new ChatSession<>(group);
        AppState.setCurrentChat(chatSession);
        navigateTo("/com/linkednest/groups/GroupView.fxml");
    }

    private void handleExitGroup(Group group) {
        try {
            groupService.leaveGroup(group.getId());
            loadGroups();
        } catch (Exception e) {
            Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Network Error", "Failed to leave the group."));
        }
    }

    @FXML
    private void handleCreateGroupClicked() {
        navigateTo("/com/linkednest/groups/CreateGroupView.fxml");
    }

    @FXML
    private void handleJoinGroupClicked() {
        navigateTo("/com/linkednest/groups/JoinGroupView.fxml");
    }

    @FXML
    private void handleBackClicked() {
        navigateTo("/com/linkednest/common/HomeView.fxml");
    }
}