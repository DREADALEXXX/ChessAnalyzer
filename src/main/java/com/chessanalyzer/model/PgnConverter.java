package com.chessanalyzer.model;

import java.util.List;

public class PgnConverter {

    public String movesToPgn(List<Move> moves) {
        StringBuilder pgn = new StringBuilder();

        for (int i = 0; i < moves.size(); i += 2) {
            pgn.append(i / 2 + 1).append(". ");

            pgn.append(moves.get(i).getNotation()).append(" ");

            if (i + 1 < moves.size()) {
                pgn.append(moves.get(i + 1).getNotation()).append(" ");
            }
        }

        return pgn.toString().trim();
    }
}