package com.linkednest;

import co.il.communication.Friend;
import co.il.communication.FriendService;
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
            if(friendsJson == null)
                Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Server response", "Unable to load friends."));
            List<Friend> friends = FriendService.parseFriends(friendsJson);
            renderFriends(friends);
        } catch(Exception e){
            e.printStackTrace();
            Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Network Error", "Failed to log in."));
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
        Label nameLabel = new Label(friend.getUsername());
        nameLabel.getStyleClass().add("friend-name");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button removeButton = new Button("Remove");
        removeButton.getStyleClass().add("remove-button");
        removeButton.setOnAction(e -> handleRemoveFriend(friend));
        // Stop the click from also bubbling up and opening the DM with this friend.
        removeButton.addEventHandler(MouseEvent.MOUSE_CLICKED, MouseEvent::consume);

        HBox row = new HBox(10, nameLabel, spacer, removeButton);
        row.getStyleClass().add("friend-row");
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(10, 14, 10, 14));
        row.setOnMouseClicked(e -> handleFriendClicked(friend));

        return row;
    }

    private void handleFriendClicked(Friend friend) {
        System.out.println("Opening DM with: " + friend.getUsername());
        // TODO: once DMView exists, pass which friend was selected (e.g. via a
        // small shared session/state class) and then:
        //   navigateTo("/com/linkednest/DMView.fxml");
    }

    private void handleRemoveFriend(Friend friend) {
        friendService.removeFriend(friend.getId());
        // TODO: once removeFriend() actually calls the backend, refresh from
        // its response instead of just re-fetching the whole list here.
        loadFriends();
    }

    @FXML
    private void handleAddFriendClicked() {
        // TODO: open an "add friend" dialog/page once that's designed
        System.out.println("Add Friend clicked");
    }

    @FXML
    private void handleBackClicked() {
        navigateTo("/com/linkednest/HomeView.fxml");
    }
}