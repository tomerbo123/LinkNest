package com.linkednest.ui.controller.common;

import com.linkednest.network.ClientSocket;
import com.linkednest.utils.security.Hashing;
import com.linkednest.model.User;
import com.linkednest.ui.controller.base.BaseController;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import org.json.JSONArray;

import static com.linkednest.network.ClientUtils.buildLnpMessage;
import static com.linkednest.network.ClientUtils.parseLnpResponseCode;

/**
 * Placeholder — the real Settings page will be built later.
 * Wired up now so the user icon has somewhere to go.
 */
public class SettingsController extends BaseController {

    // Account Info
    @FXML private TextField emailField;
    @FXML private TextField usernameField;
    @FXML private TextField idField;

    // Password & Security
    @FXML private Button changePasswordButton;
    @FXML private VBox passwordChangeForm;
    @FXML private PasswordField currentPasswordField;
    @FXML private PasswordField newPasswordField;
    @FXML private PasswordField confirmNewPasswordField;

    @FXML
    private void initialize() {
        emailField.setText(User.email);
        usernameField.setText(User.username);
        idField.setText(User.id);
    }

    @FXML
    private void handleBackClicked() {
        navigateTo("/com/linkednest/ui/controller/common/HomeView.fxml");
    }

    @FXML
    private void handleChangePasswordClicked() {
        changePasswordButton.setVisible(false);
        changePasswordButton.setManaged(false);

        passwordChangeForm.setVisible(true);
        passwordChangeForm.setManaged(true);
    }

    @FXML
    private void handleCancelPasswordChangeClicked() {
        clearPasswordFields();
        hidePasswordForm();
    }

    @FXML
    private void handleUpdatePasswordClicked() {
        String currentPassword = Hashing.md5(currentPasswordField.getText());
        String newPassword = Hashing.md5(newPasswordField.getText());
        String confirmPassword = Hashing.md5(confirmNewPasswordField.getText());

        if (newPassword.isEmpty() || !newPassword.equals(confirmPassword)) {
            showAlert(Alert.AlertType.WARNING, "Validation Error", "Please fill in all fields.");
            return;
        }

        //A thread to send the request to the server
        new Thread(() -> {
            try {
                //making the login json data which will be sent to the server.
                JSONArray loginArgs = new JSONArray();
                loginArgs.put(currentPassword);
                loginArgs.put(newPassword);

                //build the message.
                String payload = buildLnpMessage(104, loginArgs);
                byte[] requestBytes = ClientSocket.encode(payload);

                //send and receive back the response from the server (automatically decrypted in the func).
                String responseString = ClientSocket.sendReceive(requestBytes);

                //handle the message received.
                int statusCode = parseLnpResponseCode(responseString);
                Platform.runLater(() -> {
                    if (statusCode == 400) {
                        showAlert(Alert.AlertType.ERROR, "Success", "Password updated successfully.");
                    } else {
                        showAlert(Alert.AlertType.ERROR, "Fail", "Password update failed.");
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
                Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Network Error", "Failed to log in."));
            }
        }).start();

        clearPasswordFields();
        hidePasswordForm();
    }

    private void hidePasswordForm() {
        passwordChangeForm.setVisible(false);
        passwordChangeForm.setManaged(false);

        changePasswordButton.setVisible(true);
        changePasswordButton.setManaged(true);
    }

    private void clearPasswordFields() {
        currentPasswordField.clear();
        newPasswordField.clear();
        confirmNewPasswordField.clear();
    }
}
