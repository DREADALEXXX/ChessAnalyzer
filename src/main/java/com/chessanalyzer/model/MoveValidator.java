
package com.chessanalyzer.model;

public class MoveValidator {

    // Проверка возможности рокировки
    public boolean canCastle(Board board,
                             PieceColor color,
                             boolean kingSide) {

        int row = color == PieceColor.WHITE ? 7 : 0;

        // Проверяем, двигался ли король
        if (color == PieceColor.WHITE && board.isWhiteKingMoved()) {
            return false;
        }

        if (color == PieceColor.BLACK && board.isBlackKingMoved()) {
            return false;
        }

        // Проверяем, двигалась ли нужная ладья
        if (color == PieceColor.WHITE) {
            if (kingSide && board.isWhiteRightRookMoved()) return false;
            if (!kingSide && board.isWhiteLeftRookMoved()) return false;
        } else {
            if (kingSide && board.isBlackRightRookMoved()) return false;
            if (!kingSide && board.isBlackLeftRookMoved()) return false;
        }

        // Проверяем короля и ладью
        Piece king = board.getPiece(row, 4);
        int rookCol = kingSide ? 7 : 0;
        Piece rook = board.getPiece(row, rookCol);

        if (king == null || king.getType() != PieceType.KING ||
                king.getColor() != color) {
            return false;
        }

        if (rook == null || rook.getType() != PieceType.ROOK ||
                rook.getColor() != color) {
            return false;
        }

        // Проверяем свободные клетки
        int start = kingSide ? 5 : 1;
        int end = kingSide ? 6 : 3;

        for (int col = start; col <= end; col++) {
            if (board.getPiece(row, col) != null) {
                return false;
            }
        }

        // Король не должен находиться под шахом
        if (isKingInCheck(board, color)) {
            return false;
        }

        // Проверяем клетки, через которые проходит король
        int direction = kingSide ? 1 : -1;

        for (int i = 1; i <= 2; i++) {

            int targetCol = 4 + direction * i;

            Piece kingPiece = board.getPiece(row, 4);

            board.setPiece(row, 4, null);
            board.setPiece(row, targetCol, kingPiece);

            boolean attacked = isKingInCheck(board, color);

            // Возвращаем короля на исходную клетку
            board.setPiece(row, targetCol, null);
            board.setPiece(row, 4, kingPiece);

            if (attacked) {
                return false;
            }
        }

        return true;
    }

    // Проверка шаха и мата
    public boolean isCheckmate(Board board, PieceColor color) {
        return isKingInCheck(board, color)
                && !hasLegalMoves(board, color);
    }

    // Проверка пата
    public boolean isStalemate(Board board, PieceColor color) {
        return !isKingInCheck(board, color)
                && !hasLegalMoves(board, color);
    }

    // Проверка наличия хотя бы одного допустимого хода
    public boolean hasLegalMoves(Board board, PieceColor color) {

        for (int fromRow = 0; fromRow < 8; fromRow++) {
            for (int fromCol = 0; fromCol < 8; fromCol++) {

                Piece piece = board.getPiece(fromRow, fromCol);

                if (piece == null || piece.getColor() != color) {
                    continue;
                }

                for (int toRow = 0; toRow < 8; toRow++) {
                    for (int toCol = 0; toCol < 8; toCol++) {

                        if (isMoveSafe(board, fromRow, fromCol,
                                toRow, toCol)) {
                            return true;
                        }
                    }
                }
            }
        }

        return false;
    }

    // Проверка атаки пешки
    private boolean isPawnAttacking(
            Piece pawn,
            int fromRow, int fromCol,
            int toRow, int toCol) {

        int direction = pawn.getColor() == PieceColor.WHITE ? -1 : 1;

        return toRow == fromRow + direction &&
                Math.abs(toCol - fromCol) == 1;
    }

    // Проверка свободного пути между фигурами
    private boolean isPathClear(Board board,
                                int fromRow, int fromCol,
                                int toRow, int toCol) {

        int rowStep = Integer.compare(toRow, fromRow);
        int colStep = Integer.compare(toCol, fromCol);

        int currentRow = fromRow + rowStep;
        int currentCol = fromCol + colStep;

        while (currentRow != toRow || currentCol != toCol) {

            if (board.getPiece(currentRow, currentCol) != null) {
                return false;
            }

            currentRow += rowStep;
            currentCol += colStep;
        }

        return true;
    }

    // Проверка правильности хода фигуры
    public boolean isValidMove(Board board,
                               int fromRow, int fromCol,
                               int toRow, int toCol) {

        // Проверка границ доски
        if (fromRow < 0 || fromRow >= 8 ||
                fromCol < 0 || fromCol >= 8 ||
                toRow < 0 || toRow >= 8 ||
                toCol < 0 || toCol >= 8) {
            return false;
        }

        Piece piece = board.getPiece(fromRow, fromCol);

        if (piece == null) {
            return false;
        }

        Piece targetPiece = board.getPiece(toRow, toCol);

        // Нельзя брать собственные фигуры
        if (targetPiece != null &&
                targetPiece.getColor() == piece.getColor()) {
            return false;
        }

        int rowDiff = Math.abs(toRow - fromRow);
        int colDiff = Math.abs(toCol - fromCol);

        // Конь
        if (piece.getType() == PieceType.KNIGHT) {

            return (rowDiff == 2 && colDiff == 1) ||
                    (rowDiff == 1 && colDiff == 2);
        }

        // Слон
        if (piece.getType() == PieceType.BISHOP) {

            return rowDiff == colDiff &&
                    rowDiff != 0 &&
                    isPathClear(board, fromRow, fromCol, toRow, toCol);
        }

        // Ладья
        if (piece.getType() == PieceType.ROOK) {

            boolean straight = fromRow == toRow || fromCol == toCol;

            return straight &&
                    (rowDiff != 0 || colDiff != 0) &&
                    isPathClear(board, fromRow, fromCol, toRow, toCol);
        }

        // Ферзь
        if (piece.getType() == PieceType.QUEEN) {

            boolean straight = fromRow == toRow || fromCol == toCol;
            boolean diagonal = rowDiff == colDiff;

            return (straight || diagonal) &&
                    (rowDiff != 0 || colDiff != 0) &&
                    isPathClear(board, fromRow, fromCol, toRow, toCol);
        }

        // Король
        if (piece.getType() == PieceType.KING) {

            // Обычный ход
            if (rowDiff <= 1 && colDiff <= 1 &&
                    (rowDiff != 0 || colDiff != 0)) {
                return true;
            }

            // Рокировка
            int homeRow = piece.getColor() == PieceColor.WHITE ? 7 : 0;

            if (fromRow == homeRow && fromCol == 4 &&
                    toRow == homeRow &&
                    colDiff == 2) {

                boolean kingSide = toCol > fromCol;

                return canCastle(board, piece.getColor(), kingSide);
            }

            return false;
        }

        // Пешка
        if (piece.getType() == PieceType.PAWN) {
            if (targetPiece == null &&
                    toRow == board.getEnPassantTargetRow() &&
                    toCol == board.getEnPassantTargetCol() &&
                    Math.abs(toCol - fromCol) == 1) {

                Piece capturedPawn = board.getPiece(fromRow, toCol);

                if (capturedPawn != null &&
                        capturedPawn.getType() == PieceType.PAWN &&
                        capturedPawn.getColor() != piece.getColor()) {
                    return true;
                }
            }
            int direction = piece.getColor() == PieceColor.WHITE ? -1 : 1;
            int startRow = piece.getColor() == PieceColor.WHITE ? 6 : 1;

            // Один шаг вперёд
            if (toCol == fromCol &&
                    toRow == fromRow + direction &&
                    targetPiece == null) {
                return true;
            }

            // Два шага с начальной позиции
            if (fromRow == startRow &&
                    toCol == fromCol &&
                    toRow == fromRow + 2 * direction &&
                    targetPiece == null &&
                    board.getPiece(fromRow + direction, fromCol) == null) {
                return true;
            }

            // Взятие по диагонали
            return toRow == fromRow + direction &&
                    Math.abs(toCol - fromCol) == 1 &&
                    targetPiece != null;
        }

        return false;
    }

    // Проверка, находится ли король под шахом
    public boolean isKingInCheck(Board board, PieceColor kingColor) {

        int[] kingPosition = board.findKing(kingColor);

        if (kingPosition == null) {
            return false;
        }

        int kingRow = kingPosition[0];
        int kingCol = kingPosition[1];

        PieceColor enemyColor =
                kingColor == PieceColor.WHITE
                        ? PieceColor.BLACK
                        : PieceColor.WHITE;

        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {

                Piece piece = board.getPiece(row, col);

                if (piece == null || piece.getColor() != enemyColor) {
                    continue;
                }

                // Пешки атакуют по диагонали
                if (piece.getType() == PieceType.PAWN) {

                    if (isPawnAttacking(piece, row, col,
                            kingRow, kingCol)) {
                        return true;
                    }

                    // Король атакует соседние клетки
                } else if (piece.getType() == PieceType.KING) {

                    int rowDiff = Math.abs(kingRow - row);
                    int colDiff = Math.abs(kingCol - col);

                    if (rowDiff <= 1 && colDiff <= 1 &&
                            (rowDiff != 0 || colDiff != 0)) {
                        return true;
                    }

                    // Остальные фигуры
                } else if (isValidMove(board, row, col,
                        kingRow, kingCol)) {
                    return true;
                }
            }
        }

        return false;
    }

    // Проверка безопасности хода
    public boolean isMoveSafe(Board board,
                              int fromRow, int fromCol,
                              int toRow, int toCol) {

        // Проверка границ
        if (fromRow < 0 || fromRow >= 8 ||
                fromCol < 0 || fromCol >= 8 ||
                toRow < 0 || toRow >= 8 ||
                toCol < 0 || toCol >= 8) {
            return false;
        }

        Piece movingPiece = board.getPiece(fromRow, fromCol);

        if (movingPiece == null ||
                !isValidMove(board, fromRow, fromCol, toRow, toCol)) {
            return false;
        }

        Piece targetPiece = board.getPiece(toRow, toCol);

        // Нельзя брать короля противника
        if (targetPiece != null &&
                targetPiece.getType() == PieceType.KING) {
            return false;
        }

        // Проверяем ход на копии доски
        Board testBoard = board.copy();

        testBoard.movePiece(fromRow, fromCol, toRow, toCol);

        return !isKingInCheck(testBoard, movingPiece.getColor());
    }
}
