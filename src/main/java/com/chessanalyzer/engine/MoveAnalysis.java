package com.chessanalyzer.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Stores evaluations of the player's moves and calculates game accuracy. */
public class MoveAnalysis {

    public enum MoveQuality {
        BEST("Лучший ход"),
        EXCELLENT("Отличный ход"),
        GOOD("Хороший ход"),
        INACCURACY("Неточность"),
        MISTAKE("Ошибка"),
        BLUNDER("Зевок");

        private final String description;

        MoveQuality(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    public static final class MoveResult {
        private final String move;
        private final double evaluationBefore;
        private final double evaluationAfter;
        private final double centipawnLoss;
        private final MoveQuality quality;

        private MoveResult(String move, double evaluationBefore,
                           double evaluationAfter, double centipawnLoss,
                           MoveQuality quality) {
            this.move = move;
            this.evaluationBefore = evaluationBefore;
            this.evaluationAfter = evaluationAfter;
            this.centipawnLoss = centipawnLoss;
            this.quality = quality;
        }

        public String getMove() { return move; }
        public double getEvaluationBefore() { return evaluationBefore; }
        public double getEvaluationAfter() { return evaluationAfter; }
        public double getCentipawnLoss() { return centipawnLoss; }
        public MoveQuality getQuality() { return quality; }

        public String toDisplayString() {
            return move + " — " + quality.getDescription()
                    + " (потеря: "
                    + String.format(Locale.US, "%.2f", centipawnLoss)
                    + " пешки)";
        }
    }

    private final List<MoveResult> results = new ArrayList<>();

    /**
     * Both evaluations must be from White's point of view.
     * whiteMove identifies whose move is being evaluated.
     */
    public MoveResult analyzeMove(String move, double evaluationBefore,
                                  double evaluationAfter, boolean whiteMove) {
        if (!Double.isFinite(evaluationBefore) || !Double.isFinite(evaluationAfter)) {
            throw new IllegalArgumentException("Оценки Stockfish должны быть конечными числами.");
        }

        double loss = whiteMove
                ? evaluationBefore - evaluationAfter
                : evaluationAfter - evaluationBefore;
        loss = Math.max(0.0, loss);

        MoveQuality quality;
        if (loss <= 0.05) quality = MoveQuality.BEST;
        else if (loss <= 0.15) quality = MoveQuality.EXCELLENT;
        else if (loss <= 0.30) quality = MoveQuality.GOOD;
        else if (loss <= 0.60) quality = MoveQuality.INACCURACY;
        else if (loss <= 1.00) quality = MoveQuality.MISTAKE;
        else quality = MoveQuality.BLUNDER;

        MoveResult result = new MoveResult(move, evaluationBefore,
                evaluationAfter, loss, quality);
        results.add(result);
        return result;
    }

    public List<MoveResult> getResults() {
        return Collections.unmodifiableList(results);
    }

    public void clear() {
        results.clear();
    }

    public int getMoveCount() {
        return results.size();
    }

    public double getAccuracy() {
        if (results.isEmpty()) return 0.0;

        double total = 0.0;
        for (MoveResult result : results) {
            double centipawns = result.getCentipawnLoss() * 100.0;
            double accuracy = 103.1668 * Math.exp(-0.04354 * centipawns) - 3.1668;
            total += Math.max(0.0, Math.min(100.0, accuracy));
        }
        return total / results.size();
    }

    public String getAccuracyText() {
        return results.isEmpty()
                ? "Точность партии: —"
                : String.format(Locale.US, "Точность партии: %.1f%%", getAccuracy());
    }
}
