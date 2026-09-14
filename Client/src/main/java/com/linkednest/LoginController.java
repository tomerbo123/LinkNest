package com.linkednest;

import javafx.animation.FadeTransition;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

public class LoginController {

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
        // TODO: wire up real authentication logic here
    }

    @FXML
    private void handleSignup() {
        System.out.println("Sign up attempt: " + nameField.getText() + " / " + signupEmailField.getText());
        // TODO: wire up real account-creation logic here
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
}
