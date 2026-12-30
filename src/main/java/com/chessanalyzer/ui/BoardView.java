package com.chessanalyzer.ui;
import java.util.ArrayList;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.paint.Color;
import java.util.List;
import com.chessanalyzer.model.Board;
import com.chessanalyzer.model.Piece;
import com.chessanalyzer.model.PieceType;
import com.chessanalyzer.model.PieceColor;
import com.chessanalyzer.model.MoveValidator;
import com.chessanalyzer.model.Move;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.scene.control.ChoiceDialog;
import com.chessanalyzer.model.FenPosition;
import com.chessanalyzer.model.FenConverter;
public class BoardView {
    public void clearBestMoveArrow() {
        if (arrowLayer != null) {
            arrowLayer.getChildren().clear();
        }
    }
    private void updateLastMoveNotationStatus() {
        if (moveHistory.isEmpty()) {
            return;
        }

        Move lastMove = moveHistory.get(moveHistory.size() - 1);

        if (moveValidator.isCheckmate(chessBoard, currentTurn)) {
            lastMove.setCheckSuffix("#");
        } else if (moveValidator.isKingInCheck(chessBoard, currentTurn)) {
            lastMove.setCheckSuffix("+");
        } else {
            lastMove.setCheckSuffix("");
        }
    }
    private boolean inputLocked = false;
    public void setInputLocked(boolean locked) {
        inputLocked = locked;
    }
    public boolean makeEngineMove(String uciMove) {
        if (gameOver ||
                currentHistoryIndex < boardHistory.size() - 1 ||
                uciMove == null || uciMove.length() < 4) {
            return false;
        }

        int fromCol = uciMove.charAt(0) - 'a';
        int fromRow = 8 - Character.getNumericValue(uciMove.charAt(1));
        int toCol = uciMove.charAt(2) - 'a';
        int toRow = 8 - Character.getNumericValue(uciMove.charAt(3));

        if (fromRow < 0 || fromRow > 7 ||
                fromCol < 0 || fromCol > 7 ||
                toRow < 0 || toRow > 7 ||
                toCol < 0 || toCol > 7) {
            return false;
        }

        Piece movingPiece = chessBoard.getPiece(fromRow, fromCol);

        if (movingPiece == null || movingPiece.getColor() != currentTurn) {
            return false;
        }

        if (!moveValidator.isMoveSafe(
                chessBoard, fromRow, fromCol, toRow, toCol)) {
            return false;
        }

        removeFutureHistory();

        Piece capturedPiece = chessBoard.getPiece(toRow, toCol);

        if (movingPiece.getType() == PieceType.PAWN &&
                fromCol != toCol &&
                capturedPiece == null) {
            capturedPiece = chessBoard.getPiece(fromRow, toCol);
        }

        Move move = new Move(
                movingPiece,
                fromRow, fromCol,
                toRow, toCol,
                capturedPiece
        );

        lastFromRow = fromRow;
        lastFromCol = fromCol;
        lastToRow = toRow;
        lastToCol = toCol;

        chessBoard.movePiece(fromRow, fromCol, toRow, toCol);

        // Превращение пешки по указанию Stockfish
        if (movingPiece.getType() == PieceType.PAWN &&
                (toRow == 0 || toRow == 7)) {

            PieceType promotionType = PieceType.QUEEN;

            if (uciMove.length() >= 5) {
                switch (Character.toLowerCase(uciMove.charAt(4))) {
                    case 'r': promotionType = PieceType.ROOK; break;
                    case 'b': promotionType = PieceType.BISHOP; break;
                    case 'n': promotionType = PieceType.KNIGHT; break;
                    case 'q': promotionType = PieceType.QUEEN; break;
                }
            }
            move.setPromotionType(promotionType);
            chessBoard.setPiece(
                    toRow,
                    toCol,
                    new Piece(promotionType, movingPiece.getColor())
            );
        }

        moveHistory.add(move);

        currentTurn = currentTurn == PieceColor.WHITE
                ? PieceColor.BLACK
                : PieceColor.WHITE;

        boardHistory.add(chessBoard.copy());
        turnHistory.add(currentTurn);
        currentHistoryIndex = boardHistory.size() - 1;

        selectedRow = -1;
        selectedCol = -1;

        updateGameStatus();
        updateLastMoveNotationStatus();
        updateBoard();

        if (movesContent != null) {
            movesContent.setText(getMoveHistoryText());
        }

        return true;
    }

    public List<Move> getMoveHistory() {
        return moveHistory;
    }
    public PieceColor getCurrentTurn() {
        return currentTurn;
    }
    private void updateBoardOrientation() {

        if (gridPane == null) {
            return;
        }

        gridPane.getChildren().clear();

        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {

                int displayRow = playerColor == PieceColor.WHITE
                        ? row : 7 - row;

                int displayCol = playerColor == PieceColor.WHITE
                        ? col : 7 - col;

                gridPane.add(
                        squares[row][col],
                        displayCol,
                        displayRow
                );
            }
        }

        updateBoard();
    }
    private PieceColor playerColor = PieceColor.WHITE;
    public void setPlayerColor(PieceColor color) {
        this.playerColor = color;
        updateBoardOrientation();
    }
    public void loadPosition(FenPosition position) {
        lastMoveFenBefore = null;
        chessBoard.copyFrom(position.getBoard());

        currentTurn = position.getCurrentTurn();

        moveHistory.clear();
        boardHistory.clear();
        turnHistory.clear();
        turnHistory.add(currentTurn);

        boardHistory.add(chessBoard.copy());

        currentHistoryIndex = 0;

        selectedRow = -1;
        selectedCol = -1;

        gameOver = false;
        forcedResult = null;

        updateGameStatus();
        updateBoard();
        movesContent.setText("Позиция загружена из FEN");
    }
    public void setCurrentTurn(PieceColor currentTurn) {
        this.currentTurn = currentTurn;
    }
    public Board getChessBoard() {
        return chessBoard;
    }
    private PieceType choosePromotionPiece() {

        ChoiceDialog<PieceType> dialog = new ChoiceDialog<>(
                PieceType.QUEEN,
                PieceType.QUEEN,
                PieceType.ROOK,
                PieceType.BISHOP,
                PieceType.KNIGHT
        );

        dialog.setTitle("Pawn Promotion");
        dialog.setHeaderText("Choose a piece");
        dialog.setContentText("Promote pawn to:");

        return dialog.showAndWait().orElse(PieceType.QUEEN);
    }
    private int lastFromRow = -1;
    private int lastFromCol = -1;
    private int lastToRow = -1;
    private int lastToCol = -1;
    private void removeFutureHistory() {
        while (boardHistory.size() > currentHistoryIndex + 1) {
            boardHistory.remove(boardHistory.size() - 1);
        }

        while (turnHistory.size() > currentHistoryIndex + 1) {
            turnHistory.remove(turnHistory.size() - 1);
        }

        while (moveHistory.size() > currentHistoryIndex) {
            moveHistory.remove(moveHistory.size() - 1);
        }
    }
    public void showPreviousPosition() {
        if (currentHistoryIndex > 0) {
            showPosition(currentHistoryIndex - 1);
        }
    }

    public void showNextPosition() {
        if (currentHistoryIndex < boardHistory.size() - 1) {
            showPosition(currentHistoryIndex + 1);
        }
    }
    private int currentHistoryIndex = 0;
    public void showPosition(int moveIndex) {
        if (moveIndex < 0 || moveIndex >= boardHistory.size()) {
            return;
        }
        currentHistoryIndex = moveIndex;
        if (moveIndex == 0) {
            lastFromRow = -1;
            lastFromCol = -1;
            lastToRow = -1;
            lastToCol = -1;
        } else {
            Move lastMove = moveHistory.get(moveIndex - 1);

            lastFromRow = lastMove.getFromRow();
            lastFromCol = lastMove.getFromCol();
            lastToRow = lastMove.getToRow();
            lastToCol = lastMove.getToCol();
        }
        Board savedBoard = boardHistory.get(moveIndex);

        // Сначала полностью очищаем доску
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                chessBoard.setPiece(row, col, null);
            }
        }

        // Затем восстанавливаем сохранённую позицию
        chessBoard.copyFrom(savedBoard);

        currentTurn = turnHistory.get(moveIndex);

        selectedRow = -1;
        selectedCol = -1;
        gameOver = false;
        forcedResult = null;

        updateGameStatus();
        updateBoard();
        if (movesContent != null) {
            movesContent.setText(getMoveHistoryText());
        }
    }
    private List<Board> boardHistory = new ArrayList<>();
    private List<PieceColor> turnHistory = new ArrayList<>();

    public void undoLastMove() {

        lastMoveFenBefore = null;
        if (currentHistoryIndex <= 0) {
            return;
        }

        // Уменьшаем индекс истории
        currentHistoryIndex--;

        // Восстанавливаем предыдущую позицию
        Board previousBoard = boardHistory.get(currentHistoryIndex);
        chessBoard.copyFrom(previousBoard);

        // Удаляем отменённый ход и будущую историю
        while (moveHistory.size() > currentHistoryIndex) {
            moveHistory.remove(moveHistory.size() - 1);
        }

        while (boardHistory.size() > currentHistoryIndex + 1) {
            boardHistory.remove(boardHistory.size() - 1);
        }

        while (turnHistory.size() > currentHistoryIndex + 1) {
            turnHistory.remove(turnHistory.size() - 1);
        }

        // Восстанавливаем очередь хода из истории.
        currentTurn = turnHistory.get(currentHistoryIndex);

        // Сбрасываем выделение
        selectedRow = -1;
        selectedCol = -1;

        gameOver = false;
        forcedResult = null;

        // Обновляем интерфейс
        updateGameStatus();
        updateBoard();

        movesContent.setText(getMoveHistoryText());
    }
    private Label movesContent;
    private List<Move> moveHistory = new ArrayList<>();
    private boolean gameOver = false;
    // Принудительный результат: сдача или согласованная ничья.
    private String forcedResult = null;
    private Runnable onMoveMade;
    private String lastMoveFenBefore;

    public void resign(PieceColor resigningColor) {
        if (gameOver || resigningColor == null) {
            return;
        }

        forcedResult = resigningColor == PieceColor.WHITE ? "0-1" : "1-0";
        gameOver = true;
        statusLabel.setText(
                resigningColor + " сдалась. Победа " +
                (resigningColor == PieceColor.WHITE ? "BLACK" : "WHITE") + "."
        );
        updateBoard();
    }

    public void agreeDraw() {
        if (gameOver) {
            return;
        }

        forcedResult = "1/2-1/2";
        gameOver = true;
        statusLabel.setText("Ничья по соглашению.");
        updateBoard();
    }

    public void setOnMoveMade(Runnable callback) {
        this.onMoveMade = callback;
    }

    /** FEN позиции непосредственно перед последним ходом игрока. */
    public String getLastMoveFenBefore() {
        return lastMoveFenBefore;
    }

    public boolean isGameOver() {
        return gameOver;
    }
    private Board chessBoard;
    private Label[][] squares = new Label[8][8];
    private GridPane gridPane;
    private Pane arrowLayer;
    public void setMovesContent(Label movesContent) {
        this.movesContent = movesContent;
    }
    private int selectedRow = -1;
    private int selectedCol = -1;

    private PieceColor currentTurn = PieceColor.WHITE;

    private MoveValidator moveValidator = new MoveValidator();

    private Label statusLabel = new Label("White's turn");

    public VBox createView() {

        gridPane = new GridPane();
        gridPane.setAlignment(Pos.CENTER);

        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {

                Label square = new Label();

                square.setPrefSize(80, 80);
                square.setAlignment(Pos.CENTER);

                square.setStyle(
                        "-fx-font-size: 40px;"
                );

                final int currentRow = row;
                final int currentCol = col;

                square.setOnMouseClicked(event ->
                        handleSquareClick(currentRow, currentCol)
                );

                squares[row][col] = square;

                int displayRow = playerColor == PieceColor.WHITE
                        ? row : 7 - row;

                int displayCol = playerColor == PieceColor.WHITE
                        ? col : 7 - col;

                gridPane.add(square, displayCol, displayRow);
            }
        }

        updateBoard();

        arrowLayer = new Pane();
        arrowLayer.setPrefSize(640, 640);
        arrowLayer.setMinSize(640, 640);
        arrowLayer.setMaxSize(640, 640);
        arrowLayer.setMouseTransparent(true);

        StackPane boardContainer = new StackPane(
                gridPane,
                arrowLayer
        );

        VBox root = new VBox(10);
        root.setAlignment(Pos.CENTER);

        statusLabel.setStyle("-fx-font-size: 18px;");

        root.getChildren().addAll(statusLabel, boardContainer);

        return root;
    }
    public void showBestMoveArrow(String move) {

        if (arrowLayer == null || move == null || move.length() < 5) {
            return;
        }

        arrowLayer.getChildren().clear();

        try {
            int fromCol = move.charAt(0) - 'a';
            int fromRow = 8 - Character.getNumericValue(move.charAt(1));

            int toCol = move.charAt(3) - 'a';
            int toRow = 8 - Character.getNumericValue(move.charAt(4));

            if (fromCol < 0 || fromCol > 7 ||
                    toCol < 0 || toCol > 7 ||
                    fromRow < 0 || fromRow > 7 ||
                    toRow < 0 || toRow > 7) {
                return;
            }

            if (playerColor == PieceColor.BLACK) {
                fromCol = 7 - fromCol;
                fromRow = 7 - fromRow;
                toCol = 7 - toCol;
                toRow = 7 - toRow;
            }

            double startX = fromCol * 80 + 40;
            double startY = fromRow * 80 + 40;

            double endX = toCol * 80 + 40;
            double endY = toRow * 80 + 40;

            Line line = new Line(
                    startX, startY,
                    endX, endY
            );

            line.setStroke(Color.rgb(30, 180, 60, 0.85));
            line.setStrokeWidth(9);

            double angle = Math.atan2(
                    endY - startY,
                    endX - startX
            );

            double arrowLength = 22;
            double arrowWidth = 13;

            double baseX = endX - arrowLength * Math.cos(angle);
            double baseY = endY - arrowLength * Math.sin(angle);

            Polygon arrowHead = new Polygon(
                    endX, endY,
                    baseX - arrowWidth * Math.sin(angle),
                    baseY + arrowWidth * Math.cos(angle),
                    baseX + arrowWidth * Math.sin(angle),
                    baseY - arrowWidth * Math.cos(angle)
            );

            arrowHead.setFill(Color.rgb(30, 180, 60, 0.85));

            arrowLayer.getChildren().addAll(line, arrowHead);

        } catch (Exception e) {
            arrowLayer.getChildren().clear();
        }
    }
    public BoardView(Board chessBoard) {
        this.chessBoard = chessBoard;
        boardHistory.add(chessBoard.copy());
        turnHistory.add(currentTurn);
    }
    private void handleSquareClick(int row, int col) {
        if (gameOver || inputLocked ||
                currentHistoryIndex < boardHistory.size() - 1 ||
                currentTurn != playerColor) return;
        Piece clickedPiece = chessBoard.getPiece(row, col);

        if (selectedRow == -1) {

            if (clickedPiece != null &&
                    clickedPiece.getColor() == currentTurn) {

                selectedRow = row;
                selectedCol = col;

                updateBoard();
            }

            return;
        }


        if (clickedPiece != null &&
                clickedPiece.getColor() == currentTurn) {

            selectedRow = row;
            selectedCol = col;

            updateBoard();
            return;
        }

        if (moveValidator.isMoveSafe(
                chessBoard,
                selectedRow,
                selectedCol,
                row,
                col
        )) {
            removeFutureHistory();
            Piece movingPiece = chessBoard.getPiece(selectedRow, selectedCol);
            Piece capturedPiece = chessBoard.getPiece(row, col);
            if (movingPiece.getType() == PieceType.PAWN &&
                    chessBoard.getPiece(row, col) == null &&
                    col != selectedCol &&
                    row == chessBoard.getEnPassantTargetRow() &&
                    col == chessBoard.getEnPassantTargetCol()) {

                capturedPiece = chessBoard.getPiece(selectedRow, col);
            }
            // Сохраняем позицию до хода, чтобы затем оценить его Stockfish.
            lastMoveFenBefore = new FenConverter().boardToFen(
                    chessBoard,
                    currentTurn
            );

            Move move = new Move(
                    movingPiece,
                    selectedRow,
                    selectedCol,
                    row,
                    col, capturedPiece
            );
            lastFromRow = selectedRow;
            lastFromCol = selectedCol;
            lastToRow = row;
            lastToCol = col;

            moveHistory.add(move);
            movesContent.setText(getMoveHistoryText());
            chessBoard.movePiece(
                    selectedRow,
                    selectedCol,
                    row,
                    col
            );
            // Проверяем, достигла ли пешка последней горизонтали
            if (movingPiece.getType() == PieceType.PAWN &&
                    (row == 0 || row == 7)) {

                PieceType promotedType = choosePromotionPiece();

                move.setPromotionType(promotedType);

                chessBoard.setPiece(
                        row,
                        col,
                        new Piece(promotedType, movingPiece.getColor())
                );
            }
            boardHistory.add(chessBoard.copy());
            currentHistoryIndex = boardHistory.size() - 1;
            currentTurn = currentTurn == PieceColor.WHITE
                    ? PieceColor.BLACK
                    : PieceColor.WHITE;
            turnHistory.add(currentTurn);

            updateGameStatus();
            updateLastMoveNotationStatus();
            // Notify Main even after a terminal player move so that the final
            // move is evaluated. Main checks isGameOver() before asking Stockfish to reply.
            if (onMoveMade != null) {
                onMoveMade.run();
            }

        }

        selectedRow = -1;
        selectedCol = -1;

        updateBoard();
    }

    private void updateGameStatus() {

        if (forcedResult != null) {
            gameOver = true;
            if ("1/2-1/2".equals(forcedResult)) {
                statusLabel.setText("Ничья по соглашению.");
            }
            return;
        }

        // Мат имеет приоритет над остальными условиями окончания партии.
        if (moveValidator.isCheckmate(chessBoard, currentTurn)) {
            gameOver = true;
            statusLabel.setText(
                    "Мат! " + currentTurn + " проигрывает."
            );
            return;
        }

        if (moveValidator.isStalemate(chessBoard, currentTurn)) {
            gameOver = true;
            statusLabel.setText("Пат! Ничья.");
            return;
        }

        if (isInsufficientMaterial(chessBoard)) {
            gameOver = true;
            statusLabel.setText("Ничья: недостаточно материала для мата.");
            return;
        }

        if (chessBoard.getHalfMoveClock() >= 100) {
            gameOver = true;
            statusLabel.setText("Ничья по правилу 50 ходов.");
            return;
        }

        if (isThreefoldRepetition()) {
            gameOver = true;
            statusLabel.setText("Ничья: троекратное повторение позиции.");
            return;
        }

        gameOver = false;

        if (moveValidator.isKingInCheck(chessBoard, currentTurn)) {
            statusLabel.setText(currentTurn + " под шахом!");
        } else {
            statusLabel.setText(currentTurn + "'s turn");
        }
    }

    /**
     * Проверка троекратного повторения позиции.
     * Сравниваются фигуры, очередь хода, права на рокировку и en passant.
     */
    private boolean isThreefoldRepetition() {
        if (boardHistory.isEmpty() || currentHistoryIndex < 0 ||
                currentHistoryIndex >= boardHistory.size() ||
                currentHistoryIndex >= turnHistory.size()) {
            return false;
        }

        String currentKey = chessBoard.getPositionKey(currentTurn);
        int repetitions = 0;

        for (int i = 0; i <= currentHistoryIndex; i++) {
            String historicalKey =
                    boardHistory.get(i).getPositionKey(turnHistory.get(i));

            if (currentKey.equals(historicalKey)) {
                repetitions++;
                if (repetitions >= 3) {
                    return true;
                }
            }
        }

        return false;
    }

    /**
     * Достаточно точно определяет стандартные случаи мёртвой позиции:
     * K-K, K+B-K, K+N-K и слоны только на полях одного цвета.
     */
    private boolean isInsufficientMaterial(Board board) {
        int bishops = 0;
        int knights = 0;
        int bishopSquareColor = -1;
        boolean bishopsOnSameColor = true;

        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Piece piece = board.getPiece(row, col);
                if (piece == null || piece.getType() == PieceType.KING) {
                    continue;
                }

                if (piece.getType() == PieceType.PAWN ||
                        piece.getType() == PieceType.ROOK ||
                        piece.getType() == PieceType.QUEEN) {
                    return false;
                }

                if (piece.getType() == PieceType.BISHOP) {
                    bishops++;
                    int squareColor = (row + col) % 2;
                    if (bishopSquareColor == -1) {
                        bishopSquareColor = squareColor;
                    } else if (bishopSquareColor != squareColor) {
                        bishopsOnSameColor = false;
                    }
                } else if (piece.getType() == PieceType.KNIGHT) {
                    knights++;
                } else {
                    return false;
                }
            }
        }

        int minorPieces = bishops + knights;

        if (minorPieces <= 1) {
            return true;
        }

        // Если на доске только слоны и все они стоят на полях одного цвета,
        // мат невозможен при любой последовательности ходов.
        return knights == 0 && bishops > 0 && bishopsOnSameColor;
    }
    private String getSanNotation(Move move, Board positionBefore) {

        String notation = move.getNotation();

        Piece movingPiece = move.getPiece();

        // Пешки, короли и рокировка
        if (movingPiece.getType() == PieceType.PAWN ||
                movingPiece.getType() == PieceType.KING) {
            return notation;
        }

        boolean ambiguous = false;
        boolean sameFile = false;
        boolean sameRank = false;

        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {

                if (row == move.getFromRow() &&
                        col == move.getFromCol()) {
                    continue;
                }

                Piece other = positionBefore.getPiece(row, col);

                if (other == null ||
                        other.getType() != movingPiece.getType() ||
                        other.getColor() != movingPiece.getColor()) {
                    continue;
                }

                if (moveValidator.isMoveSafe(
                        positionBefore,
                        row,
                        col,
                        move.getToRow(),
                        move.getToCol())) {

                    ambiguous = true;

                    if (col == move.getFromCol()) {
                        sameFile = true;
                    }

                    if (row == move.getFromRow()) {
                        sameRank = true;
                    }
                }
            }
        }

        if (!ambiguous) {
            return notation;
        }

        String qualifier;

        if (!sameFile) {
            qualifier = "" + (char) ('a' + move.getFromCol());
        } else if (!sameRank) {
            qualifier = "" + (8 - move.getFromRow());
        } else {
            qualifier = "" +
                    (char) ('a' + move.getFromCol()) +
                    (8 - move.getFromRow());
        }

        return notation.substring(0, 1) +
                qualifier +
                notation.substring(1);
    }
    public String getMoveHistoryText() {

        StringBuilder history = new StringBuilder();

        history.append("№     Белые       Чёрные\n");

        for (int i = 0; i < currentHistoryIndex; i += 2) {

            int moveNumber = i / 2 + 1;

            Move whiteMove = moveHistory.get(i);
            Board whitePosition = boardHistory.get(i);

            history.append(moveNumber)
                    .append("     ")
                    .append(getSanNotation(whiteMove, whitePosition));

            if (i + 1 < currentHistoryIndex) {

                Move blackMove = moveHistory.get(i + 1);
                Board blackPosition = boardHistory.get(i + 1);

                history.append("       ")
                        .append(getSanNotation(blackMove, blackPosition));
            }

            history.append("\n");
        }

        return history.toString();
    }
    public boolean loadPgnMoves(List<String> sanMoves) {

        chessBoard.resetBoard();

        moveHistory.clear();
        boardHistory.clear();
        turnHistory.clear();
        currentTurn = PieceColor.WHITE;
        boardHistory.add(chessBoard.copy());
        turnHistory.add(currentTurn);

        currentHistoryIndex = 0;
        gameOver = false;
        forcedResult = null;
        inputLocked = false;
        lastMoveFenBefore = null;

        selectedRow = -1;
        selectedCol = -1;

        lastFromRow = -1;
        lastFromCol = -1;
        lastToRow = -1;
        lastToCol = -1;

        for (String san : sanMoves) {

            if (san.equals("e.p.")) {
                continue;
            }

            String targetNotation = normalizeSan(san);
            boolean found = false;

            for (int fromRow = 0; fromRow < 8 && !found; fromRow++) {
                for (int fromCol = 0; fromCol < 8 && !found; fromCol++) {

                    Piece piece = chessBoard.getPiece(fromRow, fromCol);

                    if (piece == null || piece.getColor() != currentTurn) {
                        continue;
                    }

                    for (int toRow = 0; toRow < 8 && !found; toRow++) {
                        for (int toCol = 0; toCol < 8 && !found; toCol++) {

                            if (!moveValidator.isMoveSafe(
                                    chessBoard, fromRow, fromCol, toRow, toCol)) {
                                continue;
                            }

                            Piece capturedPiece = chessBoard.getPiece(toRow, toCol);

                            if (piece.getType() == PieceType.PAWN &&
                                    fromCol != toCol && capturedPiece == null) {
                                capturedPiece = chessBoard.getPiece(fromRow, toCol);
                            }

                            Move candidate = new Move(
                                    piece,
                                    fromRow, fromCol,
                                    toRow, toCol,
                                    capturedPiece
                            );

                            PieceType promotionType = null;

                            if (piece.getType() == PieceType.PAWN &&
                                    (toRow == 0 || toRow == 7)) {

                                promotionType = getPromotionTypeFromSan(san);
                                candidate.setPromotionType(promotionType);
                            }

                            String candidateNotation =
                                    normalizeSan(getSanNotation(candidate, chessBoard));

                            if (!candidateNotation.equals(targetNotation)) {
                                continue;
                            }

                            lastFromRow = fromRow;
                            lastFromCol = fromCol;
                            lastToRow = toRow;
                            lastToCol = toCol;

                            chessBoard.movePiece(fromRow, fromCol, toRow, toCol);

                            if (promotionType != null) {
                                chessBoard.setPiece(
                                        toRow,
                                        toCol,
                                        new Piece(promotionType, piece.getColor())
                                );
                            }

                            moveHistory.add(candidate);

                            currentTurn = currentTurn == PieceColor.WHITE
                                    ? PieceColor.BLACK
                                    : PieceColor.WHITE;

                            boardHistory.add(chessBoard.copy());
                            turnHistory.add(currentTurn);
                            currentHistoryIndex = boardHistory.size() - 1;

                            updateGameStatus();
                            updateLastMoveNotationStatus();

                            found = true;
                        }
                    }
                }
            }

            if (!found) {
                updateBoard();

                if (movesContent != null) {
                    movesContent.setText(
                            "Не удалось распознать ход: " + san +
                                    "\nЗагружена часть партии."
                    );
                }

                return false;
            }
        }

        updateBoard();

        if (movesContent != null) {
            movesContent.setText(getMoveHistoryText());
        }

        return true;
    }

    private String normalizeSan(String san) {
        return san.replace("0-0-0", "O-O-O")
                .replace("0-0", "O-O")
                .replaceAll("[!?]+$", "")
                .replaceAll("[+#]+$", "")
                .replaceAll("[!?]+$", "")
                .trim();
    }

    private PieceType getPromotionTypeFromSan(String san) {

        int index = san.indexOf('=');

        if (index == -1 || index + 1 >= san.length()) {
            return PieceType.QUEEN;
        }

        switch (Character.toUpperCase(san.charAt(index + 1))) {
            case 'R': return PieceType.ROOK;
            case 'B': return PieceType.BISHOP;
            case 'N': return PieceType.KNIGHT;
            default: return PieceType.QUEEN;
        }
    }
    public String getPgnText() {

        StringBuilder pgn = new StringBuilder();

        // Определяем результат партии
        String result = "*";

        if (forcedResult != null) {
            result = forcedResult;
        } else if (moveValidator.isCheckmate(chessBoard, currentTurn)) {
            result = currentTurn == PieceColor.WHITE ? "0-1" : "1-0";
        } else if (gameOver) {
            // Пат, недостаток материала, правило 50 ходов или повторение.
            result = "1/2-1/2";
        }

        // Заголовки PGN
        pgn.append("[Event \"Casual Game\"]\n");
        pgn.append("[Site \"ChessAnalyzer\"]\n");
        pgn.append("[Date \"????.??.??\"]\n");
        pgn.append("[Round \"-\"]\n");
        pgn.append("[White \"White\"]\n");
        pgn.append("[Black \"Black\"]\n");
        pgn.append("[Result \"").append(result).append("\"]\n\n");

        // Запись ходов
        for (int i = 0; i < currentHistoryIndex; i += 2) {

            int moveNumber = i / 2 + 1;

            Move whiteMove = moveHistory.get(i);
            Board whitePosition = boardHistory.get(i);

            pgn.append(moveNumber)
                    .append(". ")
                    .append(getSanNotation(whiteMove, whitePosition))
                    .append(" ");

            if (i + 1 < currentHistoryIndex) {

                Move blackMove = moveHistory.get(i + 1);
                Board blackPosition = boardHistory.get(i + 1);

                pgn.append(getSanNotation(blackMove, blackPosition))
                        .append(" ");
            }
        }

        // Результат в конце партии
        pgn.append(result);

        return pgn.toString().trim();
    }
    private boolean isPossibleMove(int row, int col) {
        return moveValidator.isMoveSafe(
                chessBoard,
                selectedRow,
                selectedCol,
                row,
                col
        );
    }
    private boolean isKingInCheckAt(int row, int col) {

        Piece piece = chessBoard.getPiece(row, col);

        if (piece == null || piece.getType() != PieceType.KING) {
            return false;
        }

        return moveValidator.isKingInCheck(
                chessBoard,
                piece.getColor()
        );
    }
    public void updateBoard() {
        clearBestMoveArrow();
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {

                Piece piece = chessBoard.getPiece(row, col);
                Label square = squares[row][col];

                // Отображаем фигуру
                square.setText(getSymbol(piece));

                // Базовый цвет клетки
                String background = (row + col) % 2 == 0
                        ? "#F0D9B5"
                        : "#B58863";
                if (isKingInCheckAt(row, col)) {
                    background = "#E74C3C";
                }

                // Подсветка последнего хода
                if ((row == lastFromRow && col == lastFromCol) ||
                        (row == lastToRow && col == lastToCol)) {

                    background = "#F6F669";
                }

                // Подсветка возможных ходов
                boolean possibleMove = selectedRow != -1 &&
                        isPossibleMove(row, col);

                if (possibleMove &&
                        chessBoard.getPiece(row, col) == null) {

                    background = "#A9A9A9";
                }

                square.setStyle(
                        "-fx-background-color: " + background + ";" +
                                "-fx-font-size: 40px;"
                );

                // Рамка для клеток, на которых стоят фигуры противника
                if (possibleMove &&
                        chessBoard.getPiece(row, col) != null) {

                    square.setStyle(
                            square.getStyle() +
                                    "-fx-border-color: #228B22;" +
                                    "-fx-border-width: 4px;"
                    );
                }

                // Рамка выбранной клетки
                if (row == selectedRow && col == selectedCol) {

                    square.setStyle(
                            square.getStyle() +
                                    "-fx-border-color: #00AA00;" +
                                    "-fx-border-width: 4px;"
                    );
                }
            }
        }
    }

    private String getSymbol(Piece piece) {

        if (piece == null) {
            return "";
        }

        switch (piece.getType()) {

            case KING:
                return piece.getColor() == PieceColor.WHITE ? "♔" : "♚";

            case QUEEN:
                return piece.getColor() == PieceColor.WHITE ? "♕" : "♛";

            case ROOK:
                return piece.getColor() == PieceColor.WHITE ? "♖" : "♜";

            case BISHOP:
                return piece.getColor() == PieceColor.WHITE ? "♗" : "♝";

            case KNIGHT:
                return piece.getColor() == PieceColor.WHITE ? "♘" : "♞";

            case PAWN:
                return piece.getColor() == PieceColor.WHITE ? "♙" : "♟";

            default:
                return "";
        }
    }
    public void startNewGame() {
        lastMoveFenBefore = null;
        chessBoard.resetBoard();

        moveHistory.clear();
        boardHistory.clear();
        turnHistory.clear();
        currentTurn = PieceColor.WHITE;
        boardHistory.add(chessBoard.copy());
        turnHistory.add(currentTurn);
        currentHistoryIndex = 0;
        gameOver = false;
        forcedResult = null;

        selectedRow = -1;
        selectedCol = -1;

        statusLabel.setText("White's turn");
        movesContent.setText("Партия ещё не началась");

        updateGameStatus();
        updateBoard();
        if (playerColor == PieceColor.BLACK && onMoveMade != null) {
            inputLocked = true;
            onMoveMade.run();
        }
    }
}

