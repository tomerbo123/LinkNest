package com.linkednest.network.passive;

import javafx.animation.PauseTransition;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Popup;
import javafx.stage.Window;
import javafx.util.Duration;

/**
 * Small in-app toast in the top-right of the app window.
 * Uses a Popup, so it needs no changes to MainLayout, and copies the
 * main scene's stylesheets so it matches the theme (a Popup is its own
 * window and would not inherit them otherwise).
 */
public final class Notifications {

    private static final double WIDTH = 280;
    private static int active = 0;

    private Notifications() {
    }

    public static void show(String title, String body) {
        Window owner = Window.getWindows().stream()
                .filter(Window::isShowing)
                .findFirst()
                .orElse(null);
        if (owner == null) {
            return;
        }

        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("toast-title");

        Label bodyLabel = new Label(preview(body));
        bodyLabel.getStyleClass().add("toast-body");
        bodyLabel.setWrapText(true);

        VBox box = new VBox(2, titleLabel, bodyLabel);
        box.getStyleClass().add("toast");
        box.setPrefWidth(WIDTH);
        box.setMaxWidth(WIDTH);
        if (owner.getScene() != null) {
            box.getStylesheets().addAll(owner.getScene().getStylesheets());
        }

        Popup popup = new Popup();
        popup.getContent().add(box);

        double x = owner.getX() + owner.getWidth() - WIDTH - 24;
        double y = owner.getY() + 70 + active * 80;
        popup.show(owner, x, y);
        active++;

        PauseTransition wait = new PauseTransition(Duration.seconds(4));
        wait.setOnFinished(e -> {
            popup.hide();
            active = Math.max(0, active - 1);
        });
        wait.play();
    }

    private static String preview(String text) {
        if (text == null) {
            return "";
        }
        return text.length() > 90 ? text.substring(0, 90) + "…" : text;
    }
}
