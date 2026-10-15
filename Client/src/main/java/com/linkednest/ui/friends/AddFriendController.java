package com.linkednest.ui.friends;

import com.linkednest.network.CommunicationConstants;
import com.linkednest.model.idables.Friend;
import com.linkednest.service.FriendService;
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
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.json.JSONArray;

import java.util.List;

public class AddFriendController extends BaseController {

    @FXML
    private VBox friendRequestsContainer;

    @FXML
    private TextField friendIdField;

    private final FriendService friendService = new FriendService();

    @FXML
    private void initialize() {
        loadFriendRequests();
    }

    private void loadFriendRequests() {
        try{
            JSONArray requestsJson = friendService.fetchFriendRequests();
            List<Friend> requests = FriendService.parseFriends(requestsJson);
            renderFriendRequests(requests);
        } catch (Exception e){
            e.printStackTrace();
        }

    }

    private void renderFriendRequests(List<Friend> requests) {
        friendRequestsContainer.getChildren().clear();

        if (requests.isEmpty()) {
            Label emptyLabel = new Label("No pending friend requests");
            emptyLabel.getStyleClass().add("page-subtitle");
            friendRequestsContainer.getChildren().add(emptyLabel);
            return;
        }

        for (Friend requester : requests) {
            friendRequestsContainer.getChildren().add(buildRequestRow(requester));
        }
    }

    private HBox buildRequestRow(Friend requester) {
        Label nameLabel = new Label(requester.getName());
        nameLabel.getStyleClass().add("friend-name");


        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button acceptButton = new Button("Accept");
        acceptButton.getStyleClass().add("accept-button");
        acceptButton.setOnAction(e -> handleAcceptRequest(requester));

        Button declineButton = new Button("Decline");
        declineButton.getStyleClass().add("remove-button");
        declineButton.setOnAction(e -> handleDeclineRequest(requester));

        HBox actions = new HBox(8, acceptButton, declineButton);
        actions.setAlignment(Pos.CENTER_RIGHT);

        HBox row = new HBox(10, nameLabel, spacer, actions);
        row.getStyleClass().add("friend-row");
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(10, 14, 10, 14));
        return row;
    }

    private void handleAcceptRequest(Friend requester) {
        try{
            int ans = friendService.acceptFriendRequest(requester.getID());
            if (ans != CommunicationConstants.ACTION_ALLOWED.code) {
                System.out.println("Failed to accept friend request");
            }
            loadFriendRequests();
        } catch (Exception e){
            e.printStackTrace();
        }
    }

    private void handleDeclineRequest(Friend requester) {
        try{
            int ans = friendService.declineFriendRequest(requester.getID());
            if (ans != CommunicationConstants.ACTION_ALLOWED.code) {
                System.out.println("Failed to decline friend request");
            }
            loadFriendRequests();
        } catch (Exception e){
            e.printStackTrace();
        }
    }

    @FXML
    private void handleSendFriendRequestClicked() throws Exception{
        String friendId = friendIdField.getText().trim();
        if (friendId.isEmpty()) {
            return;
        }

        int status = friendService.sendFriendRequest(friendId);
        if (status == CommunicationConstants.ACTION_ALLOWED.code) {
            Platform.runLater(() -> {showAlert(Alert.AlertType.CONFIRMATION, "Status", "Sent request successfully");});
        } else {
            Platform.runLater(() -> {showAlert(Alert.AlertType.ERROR, "Status", "ID is invalid");});
        }
        friendIdField.clear();
    }

    @FXML
    private void handleBackClicked() {
        navigateTo("/com/linkednest/friends/FriendsView.fxml");
    }
}