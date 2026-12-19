package com.linkednest.ui.groups;

import com.linkednest.model.*;
import com.linkednest.model.idables.Channel;
import com.linkednest.model.idables.Friend;
import com.linkednest.model.idables.Group;
import com.linkednest.model.idables.IDiable;
import com.linkednest.service.GroupService;
import com.linkednest.ui.controller.base.BaseController;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.json.JSONArray;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

public class GroupController extends BaseController {

    @FXML private Label groupNameLabel;
    @FXML private Label participantsTitle;
    @FXML private VBox participantsContainer;
    @FXML private VBox channelsContainer;
    @FXML private VBox addChannelBox;
    @FXML private TextField newChannelNameField;
    @FXML private Button settingsButton;

    private boolean isOwner;
    private Group group;
    private final GroupService groupService = new GroupService();
    protected ChatSession<? extends IDiable> currentChatSession = AppState.getCurrentChat();

    @FXML
    private void initialize() {
        group = (Group) currentChatSession.getCurrentInstance();
        if (group == null) {
            groupNameLabel.setText("Group");
            return;
        }

        groupNameLabel.setText(group.getName());
        isOwner = Objects.equals(User.id, group.getOwnerId());

        addChannelBox.setVisible(isOwner);
        addChannelBox.setManaged(isOwner);
        settingsButton.setVisible(isOwner);
        settingsButton.setManaged(isOwner);

        refreshGroupData();
    }

    private void refreshGroupData() {
        try {
            groupService.fetchGroupData(group.getID());
        } catch (Exception e) {
            Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Network Error", "Failed to load group data."));
            return;
        }
        loadParticipants();
        loadChannels();
    }

    private void loadParticipants() {
        try {
            JSONArray json = groupService.fetchParticipants(group.getID());
            renderParticipants(GroupService.parseParticipants(json));
        } catch (Exception e) {
            Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Network Error", "Failed to load participants."));
        }
    }

    private void renderParticipants(List<Friend> participants) {
        participantsTitle.setText("Participants (" + participants.size() + ")");
        participantsContainer.getChildren().clear();

        if (participants.isEmpty()) {
            Label emptyLabel = new Label("No participants");
            emptyLabel.getStyleClass().add("page-subtitle");
            participantsContainer.getChildren().add(emptyLabel);
            return;
        }

        for (Friend participant : participants) {
            participantsContainer.getChildren().add(buildParticipantRow(participant));
        }
    }

    private HBox buildParticipantRow(Friend participant) {
        boolean participantOwner = Objects.equals(participant.getID(), group.getOwnerId());
        boolean participantMe = Objects.equals(participant.getID(), User.id);

        Label nameLabel = new Label((participantOwner ? "👑 " : "") + participant.getName());
        nameLabel.getStyleClass().add("friend-name");
        nameLabel.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(nameLabel, Priority.ALWAYS);

        HBox row = new HBox(6, nameLabel);
        row.getStyleClass().add("friend-row");
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(8, 10, 8, 10));
        row.setStyle("-fx-cursor: default;");

        if (isOwner && !participantMe) {
            Button kickButton = new Button("Kick");
            kickButton.getStyleClass().add("remove-button");
            kickButton.setStyle("-fx-padding: 4 8 4 8; -fx-font-size: 11px;");
            kickButton.setOnAction(e -> handleKick(participant));
            row.getChildren().add(kickButton);
        }

        return row;
    }

    private void handleKick(Friend participant) {
        try {
            groupService.kickParticipant(group.getID(), participant.getID());
            refreshGroupData();
            loadParticipants();
        } catch (Exception e) {
            Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Network Error", "Failed to kick " + participant.getName() + "."));
        }
    }



    /*           channels             */



    private void loadChannels() {
        try {
            JSONArray json = groupService.fetchChannels(group.getID());
            renderChannels(GroupService.parseChannels(json));
        } catch (Exception e) {
            Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Network Error", "Failed to load channels."));
        }
    }

    private void renderChannels(List<Channel> channels) {
        channelsContainer.getChildren().clear();

        if (channels.isEmpty()) {
            Label emptyLabel = new Label("No channels yet");
            emptyLabel.getStyleClass().add("page-subtitle");
            channelsContainer.getChildren().add(emptyLabel);
            return;
        }

        addChannelSection("Text Channels", channels, false);
        addChannelSection("Voice Channels", channels, true);
    }

    private void addChannelSection(String title, List<Channel> channels, boolean voice) {
        List<Channel> matching = channels.stream().filter(c -> c.isVoice() == voice).toList();
        if (matching.isEmpty()) {
            return;
        }

        Label heading = new Label(title);
        heading.getStyleClass().add("field-label");
        channelsContainer.getChildren().add(heading);

        for (Channel channel : matching) {
            channelsContainer.getChildren().add(buildChannelRow(channel));
        }
    }

    private HBox buildChannelRow(Channel channel) {
        Label nameLabel = new Label((channel.isVoice() ? "🔊  " : "#  ") + channel.getName());
        nameLabel.getStyleClass().add("friend-name");

        HBox row = new HBox(nameLabel);
        row.getStyleClass().add("friend-row");
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(10, 14, 10, 14));
        row.setOnMouseClicked(e -> handleChannelClicked(channel));
        return row;
    }

    @FXML
    private void handleAddTextChannelClicked() {
        createChannel(false);
    }

    @FXML
    private void handleAddVoiceChannelClicked() {
        createChannel(true);
    }

    private void createChannel(boolean voice) {
        String name = newChannelNameField.getText().trim();
        if (name.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Missing name", "Enter a name for the channel first.");
            return;
        }

        try {
            groupService.createChannel(group.getID(), name, voice);
            newChannelNameField.clear();
            refreshGroupData();
            loadChannels();
        } catch (Exception e) {
            Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Network Error", "Failed to create the channel."));
        }
    }

    private void handleChannelClicked(Channel channel) {
        ChannelSession.setCurrentChannel(channel);
        navigateTo(channel.isVoice()
                ? "/com/linkednest/groups/GroupVoiceChatView.fxml"
                : "/com/linkednest/groups/GroupTextChatView.fxml");
    }

    @FXML
    private void handleSettingsClicked() {
        if (!isOwner) {
            return;
        }
        navigateTo("/com/linkednest/groups/GroupSettingsView.fxml");
    }

    @FXML
    private void handleBackClicked() throws IOException {
        navigateTo("/com/linkednest/groups/GroupsView.fxml");
    }
}
