package com.linkednest;

import co.il.communication.ClientSocket;
import co.il.communication.Cryptography;
import javafx.animation.FadeTransition;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import org.json.JSONArray;

import static co.il.communication.ClientUtils.*;

public class LoginController extends BaseController {

    @FXML private Label headerTitle;
    @FXML private Label headerSubtitle;

    @FXML private VBox loginForm;
    @FXML private VBox signupForm;

    // Login fields
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;

    // Sign up fields
    @FXML private TextField nameField;
    @FXML private TextField signupEmailField;
    @FXML private PasswordField signupPasswordField;
    @FXML private PasswordField confirmPasswordField;

    @FXML
    private void handleLogin() {
        System.out.println("Login attempt: " + emailField.getText());
        String email = emailField.getText().trim();
        String password = passwordField.getText();

        if (email.isEmpty() || password.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Validation Error", "Please fill in all fields.");
            return;
        }

        new Thread(() -> {
            try {
                //making the login json data which will be sent to the server.
                JSONArray loginArgs = new JSONArray();
                loginArgs.put(email);
                loginArgs.put(password);

                //build the message.
                String payload = buildLnpMessage(101, loginArgs);
                byte[] requestBytes = ClientSocket.encode(payload);

                //send and receive back the response from the server (automatically decrypted in the func).
                byte[] responseBytes = ClientSocket.sendReceive(requestBytes);
                String responseString = ClientSocket.decode(responseBytes);

                //handle the message received.
                int statusCode = parseLnpResponseCode(responseString);
                Platform.runLater(() -> {
                    if (statusCode == 400) {
                        switchScene("/com/linkednest/MainLayout.fxml");
                    } else {
                        showAlert(Alert.AlertType.ERROR, "Login Failed", "Failed to login.");
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
                Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Network Error", "Failed to log in."));
            }
        }).start();
    }

    @FXML
    private void handleSignup() {
        String name = nameField.getText().trim();
        String email = signupEmailField.getText().trim();
        String password = signupPasswordField.getText();
        String confirmPassword = confirmPasswordField.getText();

        if (name.isEmpty() || email.isEmpty() || password.isEmpty() || confirmPassword.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Validation Error", "Please fill in all fields.");
            return;
        }

        if (!password.equals(confirmPassword)) {
            showAlert(Alert.AlertType.WARNING, "Validation Error", "Passwords do not match.");
            return;
        }

        new Thread(() -> {
            try {
                JSONArray loginArgs = new JSONArray();
                loginArgs.put(email);
                loginArgs.put(password);

                String payload = buildLnpMessage(101, loginArgs);
                byte[] requestBytes = ClientSocket.encode(payload);

                byte[] responseBytes = ClientSocket.sendReceive(requestBytes);
                String responseString = ClientSocket.decode(responseBytes);

                int statusCode = parseLnpResponseCode(responseString);

                Platform.runLater(() -> {
                    if (statusCode == 400) {
                        switchScene("/com/linkednest/MainLayout.fxml");
                    } else {
                        showAlert(Alert.AlertType.ERROR, "Signup Failed", "Failed to signup.");
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
                Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Network Error", "Failed to sign up."));
            }
        }).start();
    }

    @FXML
    private void handleForgotPassword() {
        System.out.println("Forgot password clicked");
    }

    @FXML
    private void handleSwitchToSignup() {
        toggleForms(true);
    }

    @FXML
    private void handleSwitchToLogin() {
        toggleForms(false);
    }

    private void toggleForms(boolean toSignup) {
        VBox showing = toSignup ? loginForm : signupForm;
        VBox hidden = toSignup ? signupForm : loginForm;

        FadeTransition fadeOut = new FadeTransition(Duration.millis(150), showing);
        fadeOut.setFromValue(1.0);
        fadeOut.setToValue(0.0);
        fadeOut.setOnFinished(e -> {
            showing.setVisible(false);
            showing.setManaged(false);

            hidden.setOpacity(0.0);
            hidden.setVisible(true);
            hidden.setManaged(true);

            headerTitle.setText(toSignup ? "Create Account" : "Welcome Back");
            headerSubtitle.setText(toSignup
                    ? "Join LinkedNest and build your network"
                    : "Log in to keep growing your nest");

            FadeTransition fadeIn = new FadeTransition(Duration.millis(180), hidden);
            fadeIn.setFromValue(0.0);
            fadeIn.setToValue(1.0);
            fadeIn.play();
        });
        fadeOut.play();
    }

    /**
     * Helper method to show JavaFX popup alerts.
     */
    private void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
