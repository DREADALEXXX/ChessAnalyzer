package com.chessanalyzer.model;

public class FenConverter {

    public String boardToFen(Board board, PieceColor currentTurn) {

        StringBuilder fen = new StringBuilder();
        for (int row = 0; row < 8; row++) {

            int emptySquares = 0;

            for (int col = 0; col < 8; col++) {

                Piece piece = board.getPiece(row, col);

                if (piece == null) {
                    emptySquares++;
                } else {

                    if (emptySquares > 0) {
                        fen.append(emptySquares);
                        emptySquares = 0;
                    }

                    char symbol = getPieceSymbol(piece);
                    fen.append(symbol);
                }
            }

            if (emptySquares > 0) {
                fen.append(emptySquares);
            }

            if (row < 7) {
                fen.append("/");
            }
        }
        fen.append(" ");

        fen.append(currentTurn == PieceColor.WHITE ? "w" : "b");
        fen.append(" ");

        boolean canCastle = false;

        // Белая короткая рокировка
        if (!board.isWhiteKingMoved() &&
                isPiece(board, 7, 4, PieceType.KING, PieceColor.WHITE) &&
                !board.isWhiteRightRookMoved() &&
                isPiece(board, 7, 7, PieceType.ROOK, PieceColor.WHITE)) {

            fen.append("K");
            canCastle = true;
        }

// Белая длинная рокировка
        if (!board.isWhiteKingMoved() &&
                isPiece(board, 7, 4, PieceType.KING, PieceColor.WHITE) &&
                !board.isWhiteLeftRookMoved() &&
                isPiece(board, 7, 0, PieceType.ROOK, PieceColor.WHITE)) {

            fen.append("Q");
            canCastle = true;
        }

// Чёрная короткая рокировка
        if (!board.isBlackKingMoved() &&
                isPiece(board, 0, 4, PieceType.KING, PieceColor.BLACK) &&
                !board.isBlackRightRookMoved() &&
                isPiece(board, 0, 7, PieceType.ROOK, PieceColor.BLACK)) {

            fen.append("k");
            canCastle = true;
        }

// Чёрная длинная рокировка
        if (!board.isBlackKingMoved() &&
                isPiece(board, 0, 4, PieceType.KING, PieceColor.BLACK) &&
                !board.isBlackLeftRookMoved() &&
                isPiece(board, 0, 0, PieceType.ROOK, PieceColor.BLACK)) {

            fen.append("q");
            canCastle = true;
        }

        if (!canCastle) {
            fen.append("-");
        }

        fen.append(" ");

        if (board.getEnPassantTargetRow() != -1 &&
                board.getEnPassantTargetCol() != -1) {

            char file = (char) ('a' + board.getEnPassantTargetCol());
            int rank = 8 - board.getEnPassantTargetRow();

            fen.append(file).append(rank);

        } else {
            fen.append("-");
        }
        fen.append(" ");
        fen.append(board.getHalfMoveClock());

        fen.append(" ");
        fen.append(board.getFullMoveNumber());

        return fen.toString();
    }
    private char getPieceSymbol(Piece piece) {

        char symbol;

        switch (piece.getType()) {
            case KING:
                symbol = 'k';
                break;
            case QUEEN:
                symbol = 'q';
                break;
            case ROOK:
                symbol = 'r';
                break;
            case BISHOP:
                symbol = 'b';
                break;
            case KNIGHT:
                symbol = 'n';
                break;
            case PAWN:
                symbol = 'p';
                break;
            default:
                throw new IllegalArgumentException("Unknown piece type");
        }

        if (piece.getColor() == PieceColor.WHITE) {
            symbol = Character.toUpperCase(symbol);
        }

        return symbol;
    }
    private boolean isPiece(Board board,
                            int row, int col,
                            PieceType type,
                            PieceColor color) {

        Piece piece = board.getPiece(row, col);

        return piece != null &&
                piece.getType() == type &&
                piece.getColor() == color;
    }
    public FenPosition fenToBoard(String fen) {
        Board board = new Board();

        String[] parts = fen.split(" ");

        String[] rows = parts[0].split("/");

        board.resetBoard();

        for (int row = 0; row < 8; row++) {
            int col = 0;

            for (int i = 0; i < rows[row].length(); i++) {
                char symbol = rows[row].charAt(i);

                if (Character.isDigit(symbol)) {
                    col += Character.getNumericValue(symbol);
                } else {
                    Piece piece = createPiece(symbol);
                    board.setPiece(row, col, piece);
                    col++;
                }
            }
        }
        String castling = parts[2];

// Белые
        board.setWhiteKingMoved(
                !castling.contains("K") && !castling.contains("Q")
        );
        board.setWhiteRightRookMoved(!castling.contains("K"));
        board.setWhiteLeftRookMoved(!castling.contains("Q"));

// Чёрные
        board.setBlackKingMoved(
                !castling.contains("k") && !castling.contains("q")
        );
        board.setBlackRightRookMoved(!castling.contains("k"));
        board.setBlackLeftRookMoved(!castling.contains("q"));

// Взятие на проходе
        String enPassant = parts[3];

        if (!enPassant.equals("-")) {
            int col = enPassant.charAt(0) - 'a';
            int row = 8 - Character.getNumericValue(enPassant.charAt(1));

            board.setEnPassantTarget(row, col);
        }

// Счётчик полуходов
        board.setHalfMoveClock(Integer.parseInt(parts[4]));

// Номер полного хода
        board.setFullMoveNumber(Integer.parseInt(parts[5]));

        PieceColor currentTurn = parts[1].equals("w")
                ? PieceColor.WHITE
                : PieceColor.BLACK;

        return new FenPosition(board, currentTurn);
    }
    private Piece createPiece(char symbol) {
        PieceColor color = Character.isUpperCase(symbol)
                ? PieceColor.WHITE
                : PieceColor.BLACK;

        PieceType type;

        switch (Character.toLowerCase(symbol)) {
            case 'k':
                type = PieceType.KING;
                break;
            case 'q':
                type = PieceType.QUEEN;
                break;
            case 'r':
                type = PieceType.ROOK;
                break;
            case 'b':
                type = PieceType.BISHOP;
                break;
            case 'n':
                type = PieceType.KNIGHT;
                break;
            case 'p':
                type = PieceType.PAWN;
                break;
            default:
                throw new IllegalArgumentException(
                        "Unknown FEN symbol: " + symbol
                );
        }

        return new Piece(type, color);
    }

}