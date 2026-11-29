package com.uclean.billing;

import com.uclean.billing.db.Database;
import com.uclean.billing.ui.AppView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class Main extends Application {
    @Override public void start(Stage stage) {
        Database.initialize();
        AppView app = new AppView();
        Scene scene = new Scene(app.create(), 1440, 920);
        scene.getStylesheets().add(getClass().getResource("/styles.css").toExternalForm());
        stage.setTitle("UCLEAN | Laundry Billing");
        stage.setMinWidth(1180);
        stage.setMinHeight(760);
        stage.setScene(scene);
        stage.show();
    }
    public static void main(String[] args) { launch(args); }
}