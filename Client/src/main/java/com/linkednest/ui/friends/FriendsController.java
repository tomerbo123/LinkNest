package com.linkednest.ui.friends;

import com.linkednest.model.AppState;
import com.linkednest.network.CommunicationConstants;
import com.linkednest.model.idables.Friend;
import com.linkednest.service.FriendService;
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

public class FriendsController extends BaseController {

    @FXML
    private VBox friendsContainer;

    private final FriendService friendService = new FriendService();

    @FXML
    private void initialize() {
        loadFriends();
    }

    private void loadFriends() {
        try{
            JSONArray friendsJson = friendService.fetchFriends();
            List<Friend> friends = FriendService.parseFriends(friendsJson);
            renderFriends(friends);
        } catch(Exception e){
            e.printStackTrace();
            Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Network Error", "Failed to load friends!"));
        }
    }

    private void renderFriends(List<Friend> friends) {
        friendsContainer.getChildren().clear();

        if (friends.isEmpty()) {
            Label emptyLabel = new Label("No friends yet");
            emptyLabel.getStyleClass().add("page-subtitle");
            friendsContainer.getChildren().add(emptyLabel);
            return;
        }

        for (Friend friend : friends) {
            friendsContainer.getChildren().add(buildFriendRow(friend));
        }
    }

    private HBox buildFriendRow(Friend friend) {
        Label nameLabel = new Label(friend.getName());
        nameLabel.getStyleClass().add("friend-name");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button removeButton = new Button("Remove");
        removeButton.getStyleClass().add("remove-button");
        removeButton.setOnAction(e -> handleRemoveFriend(friend));
        removeButton.addEventHandler(MouseEvent.MOUSE_CLICKED, MouseEvent::consume);

        HBox row = new HBox(10, nameLabel, spacer, removeButton);
        row.getStyleClass().add("friend-row");
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(10, 14, 10, 14));
        row.setOnMouseClicked(e -> handleFriendClicked(friend));

        return row;
    }

    private void handleFriendClicked(Friend friend) {
        ChatSession<Friend> session = new ChatSession<>(friend);
        AppState.setCurrentChat(session);
        navigateTo("/com/linkednest/friends/DMView.fxml");
    }

    private void handleRemoveFriend(Friend friend) {
        try{
            int ans = friendService.removeFriend(friend.getId());
            if (ans != CommunicationConstants.ACTION_ALLOWED.code) {
                System.out.println("Failed to remove friend");
            }
            loadFriends();
        } catch(Exception e){
            e.printStackTrace();
            Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Network Error", "Failed to remove friend."));
        }
    }

    @FXML
    private void handleAddFriendClicked() {
        navigateTo("/com/linkednest/friends/AddFriendView.fxml");
    }

    @FXML
    private void handleBackClicked() {
        navigateTo("/com/linkednest/common/HomeView.fxml");
    }
}