package com.linkednest;

import com.linkednest.network.ClientSocket;
import com.linkednest.network.passive.PassiveMessages;
import com.linkednest.network.passive.handlers.TextMessageHandler;
import com.linkednest.utils.security.Cryptography;
import com.linkednest.ui.navigation.SceneManager;
import javafx.application.Application;
import javafx.stage.Stage;

public class Main extends Application {

    private static final String SERVER_IP = "127.0.0.1";
    private static final int SERVER_PORT = 5555;

    @Override
    public void start(Stage stage) throws Exception {
        // Start the server connection in the background
        connectToServer();

        PassiveMessages.register(new TextMessageHandler());

        SceneManager.setStage(stage);
        stage.setTitle("LinkedNest");
        stage.setMinWidth(500);
        stage.setMinHeight(720);
        SceneManager.switchTo("/com/linkednest/common/LoginView.fxml");
        stage.show();
    }

    //Connecting to the server is our first priority before staging actions.
    private void connectToServer() {
        new Thread(() -> {
            try {
                System.out.println("Connecting to server...");
                ClientSocket.connect(SERVER_IP, SERVER_PORT);

                byte[] publicKeyBytes = ClientSocket.receiveMessage();
                String serverPublicKeyPem = new String(publicKeyBytes);

                Cryptography crypto = new Cryptography(serverPublicKeyPem);
                ClientSocket.setCryptography(crypto);

                byte[] encodedAesKey = crypto.getSymmetricKey().getEncoded();
                byte[] encryptedAesKey = crypto.encryptWithPublicKey(encodedAesKey);
                ClientSocket.sendMessage(encryptedAesKey);

                System.out.println("Connected and secured via AES-GCM.");
                ClientSocket.startBackgroundTasks();

            } catch (Exception e) {
                System.err.println("Failed to connect to server: " + e.getMessage());
            }
        }).start();
    }

    public static void main(String[] args) {
        launch(args);
    }
}