package com.chessanalyzer.model;

public class FenPosition {

    private final Board board;
    private final PieceColor currentTurn;

    public FenPosition(Board board, PieceColor currentTurn) {
        this.board = board;
        this.currentTurn = currentTurn;
    }

    public Board getBoard() {
        return board;
    }

    public PieceColor getCurrentTurn() {
        return currentTurn;
    }
}