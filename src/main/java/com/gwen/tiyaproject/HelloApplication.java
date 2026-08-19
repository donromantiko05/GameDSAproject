package com.gwen.tiyaproject;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class HelloApplication extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(HelloApplication.class.getResource("game-view.fxml"));

        // Gi-set sa 950 x 650 para mas hamugaway tan-awon
        Scene scene = new Scene(fxmlLoader.load(), 950, 650);

        stage.setTitle("Tower of Hanoi Simulation");
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}