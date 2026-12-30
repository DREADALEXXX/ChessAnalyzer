
package com.chessanalyzer.model;

public class Move {

    private final Piece piece;
    private final int fromRow;
    private final int fromCol;
    private final int toRow;
    private final int toCol;

    private Piece capturedPiece;
    private PieceType promotionType;
    private String checkSuffix = "";

    public Move(Piece piece, int fromRow, int fromCol,
                int toRow, int toCol, Piece capturedPiece) {
        this.piece = piece;
        this.fromRow = fromRow;
        this.fromCol = fromCol;
        this.toRow = toRow;
        this.toCol = toCol;
        this.capturedPiece = capturedPiece;
    }

    public Move(Piece piece, int fromRow, int fromCol,
                int toRow, int toCol) {
        this(piece, fromRow, fromCol, toRow, toCol, null);
    }

    public Piece getPiece() { return piece; }
    public Piece getCapturedPiece() { return capturedPiece; }
    public int getFromRow() { return fromRow; }
    public int getFromCol() { return fromCol; }
    public int getToRow() { return toRow; }
    public int getToCol() { return toCol; }

    public void setPromotionType(PieceType promotionType) {
        this.promotionType = promotionType;
    }

    public PieceType getPromotionType() {
        return promotionType;
    }

    public void setCheckSuffix(String suffix) {
        this.checkSuffix = suffix;
    }

    public String getNotation() {

        if (piece.getType() == PieceType.KING &&
                Math.abs(toCol - fromCol) == 2) {
            return (toCol > fromCol ? "O-O" : "O-O-O")
                    + checkSuffix;
        }

        String pieceSymbol = "";

        switch (piece.getType()) {
            case KING: pieceSymbol = "K"; break;
            case QUEEN: pieceSymbol = "Q"; break;
            case ROOK: pieceSymbol = "R"; break;
            case BISHOP: pieceSymbol = "B"; break;
            case KNIGHT: pieceSymbol = "N"; break;
            case PAWN: pieceSymbol = ""; break;
        }

        char fromFile = (char) ('a' + fromCol);
        char toFile = (char) ('a' + toCol);
        int toRank = 8 - toRow;

        boolean capture = capturedPiece != null;
        String notation;

        if (piece.getType() == PieceType.PAWN) {
            notation = capture
                    ? "" + fromFile + "x" + toFile + toRank
                    : "" + toFile + toRank;

            if (promotionType != null) {
                switch (promotionType) {
                    case QUEEN: notation += "=Q"; break;
                    case ROOK: notation += "=R"; break;
                    case BISHOP: notation += "=B"; break;
                    case KNIGHT: notation += "=N"; break;
                }
            }
        } else {
            notation = pieceSymbol +
                    (capture ? "x" : "") +
                    toFile + toRank;
        }

        return notation + checkSuffix;
    }
}
