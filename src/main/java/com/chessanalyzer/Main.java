package com.chessanalyzer;

import com.chessanalyzer.engine.MoveAnalysis;
import com.chessanalyzer.engine.StockfishEngine;
import com.chessanalyzer.model.Board;
import com.chessanalyzer.model.FenConverter;
import com.chessanalyzer.model.FenPosition;
import com.chessanalyzer.model.PgnParser;
import com.chessanalyzer.model.PieceColor;
import com.chessanalyzer.ui.BoardView;

import javafx.application.Application;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

public class Main extends Application {

    private StockfishEngine stockfish;

    private static final class TurnResult {
        private final MoveAnalysis.MoveResult moveResult;
        private final String bestMove;
        private final String analysisError;

        private TurnResult(MoveAnalysis.MoveResult moveResult,
                           String bestMove, String analysisError) {
            this.moveResult = moveResult;
            this.bestMove = bestMove;
            this.analysisError = analysisError;
        }
    }

    @Override
    public void start(Stage stage) {
        BorderPane root = new BorderPane();

        Board chessBoard = new Board();
        BoardView boardView = new BoardView(chessBoard);
        stockfish = new StockfishEngine();
        MoveAnalysis moveAnalysis = new MoveAnalysis();

        String enginePath = "engine/stockfish-windows-x86-64-universal.exe";

        Label analysisContent = new Label("Ожидание анализа...");
        analysisContent.setWrapText(true);
        analysisContent.setMaxWidth(400);

        Label moveQualityLabel = new Label("Оценка последнего хода: —");
        moveQualityLabel.setWrapText(true);
        Label accuracyLabel = new Label("Точность партии: —");
        accuracyLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        Label title = new Label("ChessAnalyzer");
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");

        Button newGameButton = new Button("Новая");
        Button undoButton = new Button("Отмена");
        Button previousButton = new Button("Назад");
        Button nextButton = new Button("Вперёд");
        Button resignButton = new Button("Сдаться");


        Button loadFenButton = new Button("Загрузить FEN");
        Button copyFenButton = new Button("Копировать FEN");
        Button copyPgnButton = new Button("Копировать PGN");
        Button importPgnButton = new Button("Импорт PGN");
        Button savePgnButton = new Button("Сохранить PGN");

        Button analyzeButton = new Button("Анализ");
        Button engineMoveButton = new Button("Ход Stockfish");

        newGameButton.setTooltip(new Tooltip("Начать новую партию"));

        previousButton.setTooltip(new Tooltip("Предыдущая позиция"));
        nextButton.setTooltip(new Tooltip("Следующая позиция"));
        resignButton.setTooltip(new Tooltip("Завершить партию сдачей"));

        loadFenButton.setTooltip(new Tooltip("Загрузить позицию из FEN"));
        copyFenButton.setTooltip(new Tooltip("Скопировать FEN"));
        copyPgnButton.setTooltip(new Tooltip("Скопировать PGN"));
        importPgnButton.setTooltip(new Tooltip("Импортировать PGN"));
        savePgnButton.setTooltip(new Tooltip("Сохранить партию в PGN"));
        analyzeButton.setTooltip(new Tooltip("Проанализировать текущую позицию"));
        engineMoveButton.setTooltip(new Tooltip("Сделать ход Stockfish вручную"));

        ComboBox<PieceColor> sideChoice = new ComboBox<>();
        sideChoice.getItems().addAll(PieceColor.WHITE, PieceColor.BLACK);
        sideChoice.setValue(PieceColor.WHITE);
        sideChoice.setPromptText("Сторона");
        sideChoice.setMaxWidth(120);

        ComboBox<Integer> depthChoice = new ComboBox<>();
        depthChoice.getItems().addAll(5, 10, 15, 20, 25);
        depthChoice.setValue(15);
        depthChoice.setPromptText("Глубина");
        depthChoice.setMaxWidth(100);

        ComboBox<Integer> multiPVChoice = new ComboBox<>();
        multiPVChoice.getItems().addAll(1, 2, 3);
        multiPVChoice.setValue(3);
        multiPVChoice.setPromptText("Варианты");
        multiPVChoice.setMaxWidth(100);

        TextField fenInput = new TextField();
        fenInput.setPromptText("Введите FEN позиции");
        fenInput.setPrefWidth(300);
        fenInput.setMaxWidth(Double.MAX_VALUE);


        newGameButton.setOnAction(event -> {
            moveAnalysis.clear();
            moveQualityLabel.setText("Оценка последнего хода: —");
            accuracyLabel.setText(moveAnalysis.getAccuracyText());
            analysisContent.setText("Новая партия");

            undoButton.setDisable(false);
            resignButton.setDisable(false);
            analyzeButton.setDisable(false);
            engineMoveButton.setDisable(false);

            boardView.startNewGame();
        });
        undoButton.setOnAction(event -> {
            boardView.undoLastMove();
            // После ручной отмены история оценок больше не гарантированно совпадает
            // с доской, поэтому начинаем сбор точности заново с текущего продолжения.
            moveAnalysis.clear();
            moveQualityLabel.setText("Оценка последнего хода: —");
            accuracyLabel.setText(moveAnalysis.getAccuracyText());
        });




        resignButton.setOnAction(event -> {
            if (boardView.isGameOver()) {
                return;
            }

            Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
            confirmation.setTitle("Сдаться");
            confirmation.setHeaderText("Вы уверены, что хотите сдаться?");
            confirmation.setContentText("Партия будет завершена поражением.");

            confirmation.showAndWait().ifPresent(button -> {
                if (button == javafx.scene.control.ButtonType.OK) {
                    boardView.resign(sideChoice.getValue());

                    if (boardView.isGameOver()) {
                        resignButton.setDisable(true);
                        undoButton.setDisable(true);
                        analyzeButton.setDisable(true);
                        engineMoveButton.setDisable(true);
                        analysisContent.setText("Партия завершена сдачей.");
                    }
                }
            });
        });




        previousButton.setOnAction(event -> boardView.showPreviousPosition());
        nextButton.setOnAction(event -> boardView.showNextPosition());

        sideChoice.setOnAction(event -> {
            boardView.setPlayerColor(sideChoice.getValue());
            moveAnalysis.clear();
            moveQualityLabel.setText("Оценка последнего хода: —");
            accuracyLabel.setText(moveAnalysis.getAccuracyText());
            boardView.startNewGame();
        });

        loadFenButton.setOnAction(event -> {
            try {
                FenPosition position = new FenConverter().fenToBoard(fenInput.getText().trim());
                boardView.loadPosition(position);
                fenInput.clear();
                moveAnalysis.clear();
                moveQualityLabel.setText("Оценка последнего хода: —");
                accuracyLabel.setText(moveAnalysis.getAccuracyText());
                analysisContent.setText("FEN успешно загружен");
            } catch (Exception e) {
                showError("Ошибка FEN", "Некорректная позиция", e.getMessage());
            }
        });

        copyFenButton.setOnAction(event -> {
            String fen = new FenConverter().boardToFen(chessBoard, boardView.getCurrentTurn());
            ClipboardContent content = new ClipboardContent();
            content.putString(fen);
            Clipboard.getSystemClipboard().setContent(content);
            analysisContent.setText("FEN скопирован");
        });

        copyPgnButton.setOnAction(event -> {
            ClipboardContent content = new ClipboardContent();
            content.putString(boardView.getPgnText());
            Clipboard.getSystemClipboard().setContent(content);
            analysisContent.setText("PGN скопирован");
        });

        savePgnButton.setOnAction(event -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Сохранить шахматную партию");
            chooser.setInitialFileName("chess_game.pgn");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PGN files", "*.pgn"));
            File file = chooser.showSaveDialog(stage);
            if (file == null) return;
            try {
                Files.writeString(file.toPath(), boardView.getPgnText());
                analysisContent.setText("Партия сохранена:\n" + file.getAbsolutePath());
            } catch (Exception e) {
                analysisContent.setText("Ошибка сохранения PGN: " + e.getMessage());
            }
        });

        importPgnButton.setOnAction(event -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Выбрать PGN-файл");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PGN files", "*.pgn"));
            File file = chooser.showOpenDialog(stage);
            if (file == null) return;
            try {
                String pgn = Files.readString(file.toPath());
                List<String> moves = new PgnParser().parseMoves(pgn);
                boolean success = boardView.loadPgnMoves(moves);
                moveAnalysis.clear();
                moveQualityLabel.setText("Оценка последнего хода: —");
                accuracyLabel.setText(moveAnalysis.getAccuracyText());
                analysisContent.setText(success
                        ? "PGN успешно загружен!\nХодов: " + moves.size()
                        : "Не удалось загрузить всю партию.");
            } catch (Exception e) {
                analysisContent.setText("Ошибка чтения PGN: " + e.getMessage());
            }
        });

        analyzeButton.setOnAction(event -> {
            String fen = new FenConverter().boardToFen(chessBoard, boardView.getCurrentTurn());
            int depth = depthChoice.getValue();
            int multiPV = multiPVChoice.getValue();
            analysisContent.setText("Stockfish анализирует...");
            setEngineControlsDisabled(true, analyzeButton, engineMoveButton, boardView);

            Task<String> task = new Task<>() {
                @Override
                protected String call() throws Exception {
                    stockfish.setMultiPV(multiPV);
                    return stockfish.getAnalysis(fen, depth);
                }
            };
            task.setOnSucceeded(e -> {
                String result = task.getValue();
                analysisContent.setText(result);
                String firstLine = result.lines().findFirst().orElse("");
                if (firstLine.startsWith("Лучший ход: ")) {
                    boardView.showBestMoveArrow(firstLine.substring("Лучший ход: ".length()).trim());
                }
                setEngineControlsDisabled(false, analyzeButton, engineMoveButton, boardView);
            });
            task.setOnFailed(e -> {
                analysisContent.setText("Ошибка анализа: " + task.getException().getMessage());
                setEngineControlsDisabled(false, analyzeButton, engineMoveButton, boardView);
            });
            startTask(task, "Stockfish-analysis");
        });

        engineMoveButton.setOnAction(event -> {
            String fen = new FenConverter().boardToFen(chessBoard, boardView.getCurrentTurn());
            int depth = depthChoice.getValue();
            analysisContent.setText("Stockfish выбирает ход...");
            setEngineControlsDisabled(true, analyzeButton, engineMoveButton, boardView);

            Task<String> task = new Task<>() {
                @Override
                protected String call() throws Exception {
                    return stockfish.getBestMove(fen, depth);
                }
            };
            task.setOnSucceeded(e -> {
                String move = task.getValue();
                boolean success = boardView.makeEngineMove(move);
                analysisContent.setText(success ? "Stockfish сыграл: " + move
                        : "Не удалось выполнить ход: " + move);
                setEngineControlsDisabled(false, analyzeButton, engineMoveButton, boardView);
            });
            task.setOnFailed(e -> {
                analysisContent.setText("Ошибка Stockfish: " + task.getException().getMessage());
                setEngineControlsDisabled(false, analyzeButton, engineMoveButton, boardView);
            });
            startTask(task, "Stockfish-move");
        });

        // Called after the human player's move. On a Black-side game, the first
        // call starts Stockfish's opening move and has no human move to evaluate.
        boardView.setOnMoveMade(() -> {
            final String fenBefore = boardView.getLastMoveFenBefore();
            final String fenAfter = new FenConverter().boardToFen(chessBoard, boardView.getCurrentTurn());
            final int depth = depthChoice.getValue();
            final boolean whiteMove = sideChoice.getValue() == PieceColor.WHITE;
            final boolean requestEngineReply = !boardView.isGameOver();
            final String moveNumber = "Ход " + boardView.getMoveHistory().size();

            analysisContent.setText(fenBefore == null
                    ? "Stockfish выбирает первый ход..."
                    : "Оцениваем ваш ход и ждём ответ Stockfish...");
            setEngineControlsDisabled(true, analyzeButton, engineMoveButton, boardView);

            Task<TurnResult> task = new Task<>() {
                @Override
                protected TurnResult call() throws Exception {
                    MoveAnalysis.MoveResult moveResult = null;
                    String analysisError = null;

                    if (fenBefore != null && !fenBefore.isBlank()) {
                        try {
                            double before = stockfish.getEvaluation(fenBefore, depth);
                            double after = stockfish.getEvaluation(fenAfter, depth);
                            moveResult = moveAnalysis.analyzeMove(
                                    moveNumber, before, after, whiteMove);
                        } catch (Exception ex) {
                            analysisError = ex.getMessage();
                        }
                    }

                    String bestMove = requestEngineReply
                            ? stockfish.getBestMove(fenAfter, depth)
                            : null;
                    return new TurnResult(moveResult, bestMove, analysisError);
                }
            };

            task.setOnSucceeded(e -> {
                TurnResult result = task.getValue();
                if (result.moveResult != null) {
                    moveQualityLabel.setText(result.moveResult.toDisplayString());
                    accuracyLabel.setText(moveAnalysis.getAccuracyText());
                } else if (result.analysisError != null) {
                    moveQualityLabel.setText("Не удалось оценить ход: " + result.analysisError);
                }

                if (result.bestMove != null) {
                    boolean success = boardView.makeEngineMove(result.bestMove);
                    analysisContent.setText(success
                            ? "Stockfish сыграл: " + result.bestMove
                            : "Не удалось выполнить ход Stockfish: " + result.bestMove);
                } else {
                    analysisContent.setText("Партия завершена. " + moveAnalysis.getAccuracyText());
                }
                setEngineControlsDisabled(false, analyzeButton, engineMoveButton, boardView);
            });
            task.setOnFailed(e -> {
                analysisContent.setText("Ошибка Stockfish: " + task.getException().getMessage());
                setEngineControlsDisabled(false, analyzeButton, engineMoveButton, boardView);
            });
            startTask(task, "Stockfish-turn");
        });

        try {
            stockfish.start(enginePath);
            stockfish.setMultiPV(3);
            analysisContent.setText("Stockfish подключён");
            analyzeButton.setDisable(false);
            engineMoveButton.setDisable(false);
        } catch (IOException e) {
            analysisContent.setText("Ошибка запуска Stockfish: " + e.getMessage());
            analyzeButton.setDisable(true);
            engineMoveButton.setDisable(true);
        }

        HBox gameControls = new HBox(8, title, sideChoice, newGameButton,undoButton,
                 previousButton, nextButton, resignButton);
        gameControls.setAlignment(Pos.CENTER_LEFT);

        HBox fileControls = new HBox(8, fenInput, loadFenButton, copyFenButton,
                copyPgnButton, importPgnButton, depthChoice, multiPVChoice,
                analyzeButton, engineMoveButton, savePgnButton);
        fileControls.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(fenInput, Priority.ALWAYS);

        VBox header = new VBox(10, gameControls, fileControls);
        header.setPadding(new Insets(12));
        header.setMaxWidth(Double.MAX_VALUE);
        root.setTop(header);

        VBox board = boardView.createView();

        Label movesTitle = new Label("Ходы партии");
        Label movesContent = new Label("Партия ещё не загружена");
        movesContent.setWrapText(true);
        movesContent.setMaxWidth(350);
        boardView.setMovesContent(movesContent);

        VBox movesPanel = new VBox(15, movesTitle, movesContent);
        Label analysisTitle = new Label("Анализ движка");
        VBox analysisPanel = new VBox(12, analysisTitle, moveQualityLabel,
                accuracyLabel, analysisContent);
        VBox sidePanel = new VBox(30, movesPanel, analysisPanel);
        sidePanel.setPadding(new Insets(20));
        sidePanel.setPrefWidth(380);

        HBox content = new HBox(30, board, sidePanel);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(20));
        root.setCenter(content);

        Scene scene = new Scene(root, 1250, 850);
        stage.setTitle("ChessAnalyzer");
        stage.setScene(scene);
        stage.setMinWidth(1050);
        stage.setMinHeight(700);
        stage.show();
    }

    private void showError(String title, String header, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(message == null ? "Неизвестная ошибка" : message);
        alert.showAndWait();
    }

    private void setEngineControlsDisabled(boolean disabled, Button analyzeButton,
                                           Button engineMoveButton, BoardView boardView) {
        analyzeButton.setDisable(disabled);
        engineMoveButton.setDisable(disabled);
        boardView.setInputLocked(disabled);
    }

    private void startTask(Task<?> task, String threadName) {
        Thread thread = new Thread(task, threadName);
        thread.setDaemon(true);
        thread.start();
    }

    @Override
    public void stop() {
        if (stockfish != null) {
            try {
                stockfish.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
