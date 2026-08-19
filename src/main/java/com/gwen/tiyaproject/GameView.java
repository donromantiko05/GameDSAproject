package com.gwen.tiyaproject;

import javafx.animation.PathTransition;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;
import javafx.scene.shape.QuadCurveTo;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.util.Stack;

public class GameView {

    @FXML private Label moveLabel;
    @FXML private Label timerLabel;
    @FXML private Pane towerA;
    @FXML private Pane towerB;
    @FXML private Pane towerC;
    @FXML private StackPane gameContainer;
    @FXML private Button addButton;
    @FXML private Button deleteButton;
    @FXML private Button restartButton;
    @FXML private Button startButton;

    // Stack sa matag tore
    private Stack<Rectangle> stackA = new Stack<>();
    private Stack<Rectangle> stackB = new Stack<>();
    private Stack<Rectangle> stackC = new Stack<>();

    private Rectangle[] disks;
    private static final int MAX_DISKS = 5;

    // UI 2D Dimensions
    private static final double BASE_Y = 280;
    private static final double LAYER_HEIGHT = 24;
    private static final double TOWER_CENTER_X = 100;

    // Click to Move Selection Variables
    private Pane selectedTower = null;
    private Rectangle selectedDisk = null;

    // Game State Variables
    private int moves = 0;
    private int timeLeft = 60; // 60 segundos limit
    private Timeline gameTimer;
    private boolean gameStarted = false;
    private boolean isAnimating = false;

    // KINI NGA BAG-ONG VARIABLE: Mo-record sa gidaghanon sa disk nga giduwa
    private int activeDiskCount = 0;

    // Overlays
    private StackPane resultOverlay;

    @FXML
    public void initialize() {
        drawTowerPoles();
        createDisks();

        // Button Listeners
        addButton.setOnAction(e -> handleAddDisk());
        deleteButton.setOnAction(e -> handleDeleteDisk());
        restartButton.setOnAction(e -> resetGame());
        startButton.setOnAction(e -> startGameLoop());

        // Dili una pasukli-an ang click sa towers hangtod di mo click og START GAME
        disableTowerClicks(true);
    }

    private void drawTowerPoles() {
        setupPole(towerA);
        setupPole(towerB);
        setupPole(towerC);
    }

    private void setupPole(Pane tower) {
        tower.getChildren().clear();

        // 1. Pole (Vertical) - Ibutang una aron naa siya sa PINAKALUYO
        Rectangle pole = new Rectangle(92, 40, 16, 250);
        pole.setFill(new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#4a5657")),
                new Stop(0.3, Color.web("#95a5a6")),
                new Stop(0.7, Color.web("#bdc3c7")),
                new Stop(1, Color.web("#7f8c8d"))
        ));
        pole.setArcWidth(10);
        pole.setArcHeight(10);

        // 2. Base (Horizontal) - Ibutang sa katapusan aron naa sa ATUBANGAN
        Rectangle base = new Rectangle(15, 290, 170, 16);
        base.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#7f8c8d")),
                new Stop(0.2, Color.web("#bdc3c7")),
                new Stop(1, Color.web("#2c3e50"))
        ));
        base.setArcWidth(8);
        base.setArcHeight(8);
        base.setEffect(new javafx.scene.effect.DropShadow(10, 0, 6, Color.web("rgba(0,0,0,0.6)")));

        tower.getChildren().addAll(pole, base);
    }

    private void createDisks() {
        disks = new Rectangle[MAX_DISKS];
        // 2D Soft Color Palette para sa nindot nga UI look
        disks[0] = createDisk(55, Color.web("#3498db"));
        disks[1] = createDisk(80, Color.web("#2ecc71"));
        disks[2] = createDisk(105, Color.web("#f1c40f"));
        disks[3] = createDisk(130, Color.web("#9b59b6"));
        disks[4] = createDisk(155, Color.web("#e74c3c"));
    }


    private Rectangle createDisk(double width, Color color) {
        Rectangle disk = new Rectangle(width, LAYER_HEIGHT);

        // Complex 3D cylindrical lighting projection gradient
        disk.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, color.brighter().brighter()),
                new Stop(0.15, color.brighter()),
                new Stop(0.5, color),
                new Stop(0.85, color.darker()),
                new Stop(1.0, Color.web("#0e0e0e")) // Isometric Under-Shadow
        ));

        disk.setStroke(Color.web("#1e272e"));
        disk.setStrokeWidth(1.8);
        disk.setArcWidth(14); // Mas linginon para cylindrical projection look
        disk.setArcHeight(14);

        // Real-time dynamic shadow under the disk
        disk.setEffect(new javafx.scene.effect.DropShadow(8, 0, 5, Color.web("rgba(0,0,0,0.55)")));

        return disk;
    }

    private void handleAddDisk() {
        if (gameStarted) return;
        if (stackA.size() >= MAX_DISKS) {
            showAlert("Full", "Maximum of 5 disks only.");
            return;
        }
        int nextIdx = MAX_DISKS - 1 - stackA.size();
        Rectangle disk = disks[nextIdx];
        stackA.push(disk);
        refreshTowerVisual(towerA, stackA);
    }

    private void handleDeleteDisk() {
        if (gameStarted) return;
        if (stackA.isEmpty()) return;
        stackA.pop();
        refreshTowerVisual(towerA, stackA);
    }

    private void startGameLoop() {
        if (stackA.isEmpty()) {
            showAlert("No Disks", "Please add disks to Tower A before starting the game.");
            return;
        }

        // KINI NGA BAG-ONG LINYA: I-record kung pila ka disks ang gisugdan pag dula
        activeDiskCount = stackA.size();

        gameStarted = true;
        disableTowerClicks(false);
        addButton.setDisable(true);
        deleteButton.setDisable(true);
        startButton.setDisable(true);

        // Timer Setup (Countdown)
        timeLeft = 60;
        timerLabel.setText("Time Left: 01:00");
        moves = 0;
        moveLabel.setText("Moves: 0");

        gameTimer = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            timeLeft--;
            int mins = timeLeft / 60;
            int secs = timeLeft % 60;
            timerLabel.setText(String.format("Time Left: %02d:%02d", mins, secs));

            if (timeLeft <= 0) {
                gameTimer.stop();
                showEndScreen(false); // Lose condition
            }
        }));
        gameTimer.setCycleCount(Animation.INDEFINITE);
        gameTimer.play();
    }

    private void disableTowerClicks(boolean disable) {
        towerA.setDisable(disable);
        towerB.setDisable(disable);
        towerC.setDisable(disable);
    }

    // --- CLICK TO MOVE LOGIC ---
    @FXML void onTowerAClicked(MouseEvent e) { handleTowerClick(towerA, stackA); }
    @FXML void onTowerBClicked(MouseEvent e) { handleTowerClick(towerB, stackB); }
    @FXML void onTowerCClicked(MouseEvent e) { handleTowerClick(towerC, stackC); }

    private void handleTowerClick(Pane clickedTower, Stack<Rectangle> clickedStack) {
        if (!gameStarted || isAnimating) return;

        // STEP 1: Pagpili sa Disk (Selection)
        if (selectedDisk == null) {
            if (clickedStack.isEmpty()) return; // Walay disk ma kuha

            selectedTower = clickedTower;
            selectedDisk = clickedStack.peek();

            // UI Feedback: I-taas gamay ang disk para mailhan nga napili
            selectedDisk.setTranslateY(selectedDisk.getTranslateY() - 15);
            selectedTower.setStyle("-fx-border-color: #f1c40f; -fx-border-width: 1; -fx-border-radius: 10;");
        }
        // STEP 2: Pagbalhin sa Disk (Target Drop)
        else {
            Stack<Rectangle> sourceStack = getStackFromPane(selectedTower);

            // Ibalik ang normal nga pwesto sa disk sa dili pa i-animate
            selectedDisk.setTranslateY(selectedDisk.getTranslateY() + 15);
            selectedTower.setStyle(""); // Tangtangon ang border glow

            if (clickedTower == selectedTower) {
                // Gi-click ug balik ang parehas nga tore, i-cancel ang selection
                refreshTowerVisual(selectedTower, sourceStack);
                clearSelection();
                return;
            }

            // Tsek ang Balaod (Tower of Hanoi Rules)
            if (!clickedStack.isEmpty() && clickedStack.peek().getWidth() < selectedDisk.getWidth()) {
                showAlert("Invalid Move", "You cannot place a larger disk on top of a smaller disk!");
                refreshTowerVisual(selectedTower, sourceStack);
                clearSelection();
                return;
            }

            // Animate moving to new tower
            isAnimating = true;
            sourceStack.pop();

            animateDiskMove(selectedDisk, selectedTower, clickedTower, clickedStack, () -> {
                clickedStack.push(selectedDisk);
                moves++;
                moveLabel.setText("Moves: " + moves);
                isAnimating = false;
                clearSelection();
                checkWinCondition();
            });
        }
    }

    private void animateDiskMove(Rectangle disk, Pane fromTower, Pane toTower, Stack<Rectangle> targetStack, Runnable onComplete) {
        // 1. Kuhaon ang absolute screen coordinates
        double fromX = fromTower.localToScene(disk.getLayoutX(), 0).getX();
        double fromY = fromTower.localToScene(0, disk.getLayoutY()).getY();

        double targetLayoutX = TOWER_CENTER_X - disk.getWidth() / 2;
        double targetLayoutY = BASE_Y - (targetStack.size() * LAYER_HEIGHT);

        double toX = toTower.localToScene(targetLayoutX, 0).getX();
        double toY = toTower.localToScene(0, targetLayoutY).getY();

        // Kuhaon ang screen coordinate sa gameContainer
        double containerX = gameContainer.localToScene(0, 0).getX();
        double containerY = gameContainer.localToScene(0, 0).getY();

        // I-compute ang relative start ug target layout coordinates sa sulod sa gameContainer
        double startX = fromX - containerX;
        double startY = fromY - containerY;
        double endX = toX - containerX;
        double endY = toY - containerY;

        // 2. Ibalhin ang disk sa gameContainer temporaryo
        fromTower.getChildren().remove(disk);

        // I-align ang sugod nga coordinate sa ibabaw sa container aron dili maguba ang Path Transition orientation
        disk.setLayoutX(startX);
        disk.setLayoutY(startY);
        disk.setTranslateX(0);
        disk.setTranslateY(0);

        gameContainer.getChildren().add(disk);

        // 3. Pag-compute sa Parabola Path (Normalized Math Coordinates)
        double controlX = (startX + endX) / 2;

        // ARON MOSAKA SA TAAS:
        // Ang sugod nga coordinate kinahanglan nato i-subtract sa gitas-on sa flight elevation (e.g. 180 pixels pataas).
        // Tungod kay 0,0 ang Top-Left sa absolute coordinate, ang 'controlY' nga MAS GAMAY kay sa 'startY' ug 'endY'
        // maoy mosiguro nga sa ibabaw molupad ang curve path!
        double controlY = Math.min(startY, endY) - 180;

        Path path = new Path();
        // Sugod sa 0,0 relative sa sugod nga layout bounds sa disk
        path.getElements().add(new MoveTo(disk.getWidth() / 2, disk.getHeight() / 2));

        // I-map ang delta (distansya nga daganon) aron hapsay ang displacement curve
        double deltaX = endX - startX;
        double deltaY = endY - startY;
        double deltaControlY = controlY - startY;

        path.getElements().add(new QuadCurveTo(
                deltaX / 2, deltaControlY,
                deltaX, deltaY
        ));

        // 4. Path Transition Setup (700ms para cinematic ug solid kaayo nga lupad)
        PathTransition pathTransition = new PathTransition(Duration.millis(700), path, disk);
        pathTransition.setInterpolator(javafx.animation.Interpolator.EASE_BOTH);

        pathTransition.setOnFinished(e -> {
            // I-remove sa temporary container ug ibalik sa permanenteng toTower
            gameContainer.getChildren().remove(disk);

            disk.setTranslateX(0);
            disk.setTranslateY(0);
            disk.setLayoutX(targetLayoutX);
            disk.setLayoutY(targetLayoutY);

            toTower.getChildren().add(disk);

            // Padaganon ang callback logic (moves ug checking logic)
            onComplete.run();
        });

        pathTransition.play();
    }

    private void clearSelection() {
        selectedDisk = null;
        selectedTower = null;
    }

    private void checkWinCondition() {
        // KINI NGA LINYA GI-USAB: Imbis nga MAX_DISKS (5), checking-on nato batok sa activeDiskCount
        if (stackC.size() == activeDiskCount) {
            if (gameTimer != null) gameTimer.stop();
            showEndScreen(true); // Win condition
        }
    }

    private void showEndScreen(boolean isWin) {
        disableTowerClicks(true);

        Label statusLabel = new Label(isWin ? "YOU WIN!" : "YOU LOSE!");
        statusLabel.setStyle(String.format(
                "-fx-font-size: 55px; -fx-font-family: 'Arial Black'; -fx-text-fill: %s;",
                isWin ? "#f1c40f" : "#e74c3c"
        ));

        Label descLabel = new Label(isWin ? "Congratulations! Woahh Tiya Daug Ka!" : "Tiya Nahurot imong oras Peldi .");
        descLabel.setStyle("-fx-font-size: 18px; -fx-text-fill: white; -fx-font-weight: bold;");

        Button btnClose = new Button("PLAY AGAIN");
        btnClose.setStyle("-fx-background-color: #2ecc71; -fx-text-fill:white; -fx-font-weight:bold; -fx-font-size:14px; -fx-padding:10 20; -fx-background-radius:5;");
        btnClose.setOnAction(e -> {
            gameContainer.getChildren().remove(resultOverlay);
            resetGame();
        });

        VBox box = new VBox(20, statusLabel, descLabel, btnClose);
        box.setAlignment(Pos.CENTER);
        box.setStyle("-fx-background-color: rgba(26, 37, 47, 0.95); -fx-padding: 40; -fx-background-radius: 15; -fx-border-color: #34495e; -fx-border-width: 3;");
        box.setMaxSize(450, 280);

        resultOverlay = new StackPane(box);
        resultOverlay.setAlignment(Pos.CENTER);
        gameContainer.getChildren().add(resultOverlay);

        // Nindot nga Celebrate/Pulse Animation sa Screen
        ScaleTransition pulse = new ScaleTransition(Duration.millis(500), box);
        pulse.setFromX(0.7); pulse.setFromY(0.7);
        pulse.setToX(1.0); pulse.setToY(1.0);
        pulse.play();
    }

    private void resetGame() {
        if (gameTimer != null) gameTimer.stop();
        gameStarted = false;
        isAnimating = false;
        clearSelection();

        stackA.clear();
        stackB.clear();
        stackC.clear();

        drawTowerPoles();
        createDisks();

        moves = 0;
        moveLabel.setText("Moves: 0");
        timerLabel.setText("Time Left: 01:00");

        addButton.setDisable(false);
        deleteButton.setDisable(false);
        startButton.setDisable(false);
        disableTowerClicks(true);
    }

    private void refreshTowerVisual(Pane tower, Stack<Rectangle> stack) {
        setupPole(tower);
        double y = BASE_Y;
        for (Rectangle disk : stack) {
            tower.getChildren().add(disk);
            disk.setLayoutX(TOWER_CENTER_X - disk.getWidth() / 2);
            disk.setLayoutY(y);
            y -= LAYER_HEIGHT;
        }
    }

    private Stack<Rectangle> getStackFromPane(Pane pane) {
        if (pane == towerA) return stackA;
        if (pane == towerB) return stackB;
        return stackC;
    }

    private void showAlert(String title, String msg) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}