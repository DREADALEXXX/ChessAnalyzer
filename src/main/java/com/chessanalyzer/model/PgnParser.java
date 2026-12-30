
package com.chessanalyzer.model;

import java.util.ArrayList;
import java.util.List;

public class PgnParser {


    public List<String> parseMoves(String pgn) {

        List<String> moves = new ArrayList<>();

        if (pgn == null || pgn.isBlank()) {
            return moves;
        }

        // Удаляем заголовки PGN
        pgn = pgn.replaceAll("(?m)^\\s*\\[.*?\\]\\s*$", " ");

        // Удаляем комментарии в фигурных скобках
        pgn = pgn.replaceAll("\\{[^}]*}", " ");

        // Удаляем комментарии после ;
        pgn = pgn.replaceAll("(?m);.*$", " ");

        // Удаляем варианты ходов в скобках
        pgn = removeVariations(pgn);

        // Удаляем номера ходов
        pgn = pgn.replaceAll("\\d+\\.(\\.\\.)?", " ");

        // Удаляем оценки ходов
        pgn = pgn.replaceAll("\\$\\d+", " ");

        String[] tokens = pgn.trim().split("\\s+");

        for (String token : tokens) {

            if (token.isBlank()) {
                continue;
            }

            // Пропускаем результат партии
            if (token.equals("1-0") ||
                    token.equals("0-1") ||
                    token.equals("1/2-1/2") ||
                    token.equals("*")) {
                continue;
            }

            moves.add(token);
        }

        return moves;
    }

    private String removeVariations(String pgn) {

        StringBuilder result = new StringBuilder();
        int depth = 0;

        for (int i = 0; i < pgn.length(); i++) {

            char c = pgn.charAt(i);

            if (c == '(') {
                depth++;
            } else if (c == ')') {
                depth = Math.max(0, depth - 1);
            } else if (depth == 0) {
                result.append(c);
            }
        }

        return result.toString();
    }
}
