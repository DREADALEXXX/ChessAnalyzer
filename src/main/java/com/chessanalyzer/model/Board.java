package com.chessanalyzer.model;

public class Board {
    private int halfMoveClock = 0;
    private int fullMoveNumber = 1;
    private int enPassantTargetRow = -1;
    private int enPassantTargetCol = -1;
    private boolean whiteKingMoved = false;
    private boolean blackKingMoved = false;

    private boolean whiteLeftRookMoved = false;
    private boolean whiteRightRookMoved = false;

    private boolean blackLeftRookMoved = false;
    private boolean blackRightRookMoved = false;
    public Board copy() {
        Board newBoard = new Board();

        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Piece piece = getPiece(row, col);

                if (piece != null) {
                    newBoard.setPiece(
                            row,
                            col,
                            new Piece(piece.getType(), piece.getColor())
                    );
                } else {
                    newBoard.setPiece(row, col, null);
                }
            }
        }
        newBoard.whiteKingMoved = this.whiteKingMoved;
        newBoard.blackKingMoved = this.blackKingMoved;

        newBoard.whiteLeftRookMoved = this.whiteLeftRookMoved;
        newBoard.whiteRightRookMoved = this.whiteRightRookMoved;

        newBoard.blackLeftRookMoved = this.blackLeftRookMoved;
        newBoard.blackRightRookMoved = this.blackRightRookMoved;
        newBoard.enPassantTargetRow = this.enPassantTargetRow;
        newBoard.enPassantTargetCol = this.enPassantTargetCol;
        newBoard.halfMoveClock = this.halfMoveClock;
        newBoard.fullMoveNumber = this.fullMoveNumber;
        return newBoard;

    }
    public void resetBoard() {
        board = new Piece[8][8];
        initializeBoard();
        whiteKingMoved = false;
        blackKingMoved = false;

        whiteLeftRookMoved = false;
        whiteRightRookMoved = false;

        blackLeftRookMoved = false;
        blackRightRookMoved = false;
        enPassantTargetRow = -1;
        enPassantTargetCol = -1;
        halfMoveClock = 0;
        fullMoveNumber = 1;
    }
    private Piece[][] board;
    public void undoMove(int fromRow, int fromCol,
                         int toRow, int toCol,
                         Piece capturedPiece) {

        Piece piece = getPiece(toRow, toCol);

        setPiece(fromRow, fromCol, piece);
        setPiece(toRow, toCol, capturedPiece);
    }
    public void movePiece(int fromRow, int fromCol,
                          int toRow, int toCol) {
        Piece piece = getPiece(fromRow, fromCol);

        if (piece == null) {
            return;
        }

        Piece capturedPiece = getPiece(toRow, toCol);

        boolean isEnPassantCapture =
                piece.getType() == PieceType.PAWN &&
                fromCol != toCol &&
                capturedPiece == null &&
                toRow == enPassantTargetRow &&
                toCol == enPassantTargetCol;

        // При взятии ладьи на исходной клетке теряется право на рокировку.
        if (capturedPiece != null &&
                capturedPiece.getType() == PieceType.ROOK) {
            markRookAsMoved(toRow, toCol, capturedPiece.getColor());
        }

        // Взятие на проходе: удаляем пешку, которую обошли.
        if (isEnPassantCapture) {
            setPiece(fromRow, toCol, null);
        }

        if (piece.getType() == PieceType.KING) {
            if (piece.getColor() == PieceColor.WHITE) {
                whiteKingMoved = true;
            } else {
                blackKingMoved = true;
            }
        }

        if (piece.getType() == PieceType.ROOK) {
            markRookAsMoved(fromRow, fromCol, piece.getColor());
        }

        // Счётчик 50 ходов сбрасывается после хода пешкой или любого взятия.
        if (piece.getType() == PieceType.PAWN ||
                capturedPiece != null ||
                isEnPassantCapture) {
            halfMoveClock = 0;
        } else {
            halfMoveClock++;
        }

        if (piece.getColor() == PieceColor.BLACK) {
            fullMoveNumber++;
        }

        // Сначала очищаем старую возможность взятия на проходе.
        enPassantTargetRow = -1;
        enPassantTargetCol = -1;

        setPiece(toRow, toCol, piece);
        setPiece(fromRow, fromCol, null);

        // Если пешка прошла две клетки, сохраняем клетку для en passant.
        if (piece.getType() == PieceType.PAWN &&
                Math.abs(toRow - fromRow) == 2) {
            enPassantTargetRow = (fromRow + toRow) / 2;
            enPassantTargetCol = fromCol;
        }

        // Перемещение ладьи при рокировке.
        if (piece.getType() == PieceType.KING &&
                Math.abs(toCol - fromCol) == 2) {
            boolean kingSide = toCol > fromCol;
            int rookFromCol = kingSide ? 7 : 0;
            int rookToCol = kingSide ? 5 : 3;

            Piece rook = getPiece(fromRow, rookFromCol);
            setPiece(fromRow, rookToCol, rook);
            setPiece(fromRow, rookFromCol, null);

            if (piece.getColor() == PieceColor.WHITE) {
                if (kingSide) {
                    whiteRightRookMoved = true;
                } else {
                    whiteLeftRookMoved = true;
                }
            } else {
                if (kingSide) {
                    blackRightRookMoved = true;
                } else {
                    blackLeftRookMoved = true;
                }
            }
        }
    }

    private void markRookAsMoved(int row, int col, PieceColor color) {
        if (color == PieceColor.WHITE && row == 7) {
            if (col == 0) whiteLeftRookMoved = true;
            if (col == 7) whiteRightRookMoved = true;
        } else if (color == PieceColor.BLACK && row == 0) {
            if (col == 0) blackLeftRookMoved = true;
            if (col == 7) blackRightRookMoved = true;
        }
    }

    /**
     * Ключ позиции для проверки троекратного повторения.
     * Учитывает фигуры, очередь хода, права на рокировку и доступное en passant.
     */
    public String getPositionKey(PieceColor sideToMove) {
        StringBuilder key = new StringBuilder();

        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Piece piece = getPiece(row, col);

                if (piece == null) {
                    key.append('.');
                } else {
                    char symbol = piece.getType().name().charAt(0);
                    if (piece.getType() == PieceType.KNIGHT) {
                        symbol = 'N';
                    }
                    if (piece.getColor() == PieceColor.BLACK) {
                        symbol = Character.toLowerCase(symbol);
                    }
                    key.append(symbol);
                }
            }
        }

        key.append('|').append(sideToMove);
        key.append('|');
        key.append(!whiteKingMoved && !whiteRightRookMoved ? 'K' : '-');
        key.append(!whiteKingMoved && !whiteLeftRookMoved ? 'Q' : '-');
        key.append(!blackKingMoved && !blackRightRookMoved ? 'k' : '-');
        key.append(!blackKingMoved && !blackLeftRookMoved ? 'q' : '-');

        // En passant учитывается только если у стороны есть пешка,
        // потенциально способная выполнить такое взятие.
        boolean canCaptureEnPassant = false;
        if (enPassantTargetRow >= 0 && enPassantTargetCol >= 0) {
            int pawnRow = enPassantTargetRow +
                    (sideToMove == PieceColor.WHITE ? 1 : -1);

            for (int dc : new int[]{-1, 1}) {
                int pawnCol = enPassantTargetCol + dc;
                if (pawnRow >= 0 && pawnRow < 8 &&
                        pawnCol >= 0 && pawnCol < 8) {
                    Piece pawn = getPiece(pawnRow, pawnCol);
                    if (pawn != null &&
                            pawn.getType() == PieceType.PAWN &&
                            pawn.getColor() == sideToMove) {
                        canCaptureEnPassant = true;
                    }
                }
            }
        }

        if (canCaptureEnPassant) {
            key.append('|').append(enPassantTargetRow)
                    .append(',').append(enPassantTargetCol);
        } else {
            key.append("|-");
        }

        return key.toString();
    }

    private void initializeBoard() {
        PieceType pawn = PieceType.PAWN;
        PieceColor black = PieceColor.BLACK;
        PieceColor white = PieceColor.WHITE;

        PieceType[] backRank = {
                PieceType.ROOK,
                PieceType.KNIGHT,
                PieceType.BISHOP,
                PieceType.QUEEN,
                PieceType.KING,
                PieceType.BISHOP,
                PieceType.KNIGHT,
                PieceType.ROOK
        };

        for (int col = 0; col < 8; col++) {
            // Чёрные фигуры
            setPiece(1, col, new Piece(pawn, black));
            setPiece(0, col, new Piece(backRank[col], black));

            // Белые фигуры
            setPiece(6, col, new Piece(pawn, white));
            setPiece(7, col, new Piece(backRank[col], white));
        }
    }

    public Board() {
        board = new Piece[8][8];
        initializeBoard();
    }

    public Piece getPiece(int row, int col) {
        return board[row][col];
    }

    public void setPiece(int row, int col, Piece piece) {
        this.board[row][col] = piece;
    }


    public int[] findKing(PieceColor color) {
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Piece piece = getPiece(row, col);

                if (piece != null &&
                        piece.getType() == PieceType.KING &&
                        piece.getColor() == color) {
                    return new int[]{row, col};
                }
            }
        }

        return null;
    }
    public boolean isWhiteKingMoved() {
        return whiteKingMoved;
    }
    public int getEnPassantTargetRow() {
        return enPassantTargetRow;
    }

    public int getEnPassantTargetCol() {
        return enPassantTargetCol;
    }
    public int getHalfMoveClock() {
        return halfMoveClock;
    }

    public int getFullMoveNumber() {
        return fullMoveNumber;
    }
    public boolean isBlackKingMoved() {
        return blackKingMoved;
    }

    public boolean isWhiteLeftRookMoved() {
        return whiteLeftRookMoved;
    }

    public boolean isWhiteRightRookMoved() {
        return whiteRightRookMoved;
    }

    public boolean isBlackLeftRookMoved() {
        return blackLeftRookMoved;
    }

    public boolean isBlackRightRookMoved() {
        return blackRightRookMoved;
    }
    public void copyFrom(Board source) {

        // Копирование расположения фигур
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                this.board[row][col] = source.board[row][col];
            }
        }

        // Копирование прав на рокировку
        this.whiteKingMoved = source.whiteKingMoved;
        this.blackKingMoved = source.blackKingMoved;

        this.whiteLeftRookMoved = source.whiteLeftRookMoved;
        this.whiteRightRookMoved = source.whiteRightRookMoved;

        this.blackLeftRookMoved = source.blackLeftRookMoved;
        this.blackRightRookMoved = source.blackRightRookMoved;
        this.enPassantTargetRow = source.enPassantTargetRow;
        this.enPassantTargetCol = source.enPassantTargetCol;
        this.halfMoveClock = source.halfMoveClock;
        this.fullMoveNumber = source.fullMoveNumber;
    }
    public void setWhiteKingMoved(boolean value) {
        whiteKingMoved = value;
    }

    public void setBlackKingMoved(boolean value) {
        blackKingMoved = value;
    }

    public void setWhiteLeftRookMoved(boolean value) {
        whiteLeftRookMoved = value;
    }

    public void setWhiteRightRookMoved(boolean value) {
        whiteRightRookMoved = value;
    }

    public void setBlackLeftRookMoved(boolean value) {
        blackLeftRookMoved = value;
    }

    public void setBlackRightRookMoved(boolean value) {
        blackRightRookMoved = value;
    }

    public void setEnPassantTarget(int row, int col) {
        enPassantTargetRow = row;
        enPassantTargetCol = col;
    }

    public void setHalfMoveClock(int value) {
        halfMoveClock = value;
    }

    public void setFullMoveNumber(int value) {
        fullMoveNumber = value;
    }
}

