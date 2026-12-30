package com.chessanalyzer.engine;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/** UCI wrapper for Stockfish. All methods that read the engine output are synchronized. */
public class StockfishEngine implements AutoCloseable {

    private Process process;
    private BufferedReader reader;
    private BufferedWriter writer;

    public synchronized void start(String path) throws IOException {
        if (process != null && process.isAlive()) {
            return;
        }

        process = new ProcessBuilder(path).redirectErrorStream(true).start();
        reader = new BufferedReader(new InputStreamReader(
                process.getInputStream(), StandardCharsets.UTF_8));
        writer = new BufferedWriter(new OutputStreamWriter(
                process.getOutputStream(), StandardCharsets.UTF_8));

        sendCommand("uci");
        readUntil("uciok");
        sendCommand("setoption name MultiPV value 3");
        sendCommand("isready");
        readUntil("readyok");
    }

    public synchronized void setMultiPV(int count) throws IOException {
        ensureStarted();
        int safeCount = Math.max(1, Math.min(5, count));
        sendCommand("setoption name MultiPV value " + safeCount);
        sendCommand("isready");
        readUntil("readyok");
    }

    public synchronized String getBestMove(String fen, int depth) throws IOException {
        ensureStarted();
        sendCommand("position fen " + fen);
        sendCommand("go depth " + Math.max(1, depth));

        String line;
        while ((line = reader.readLine()) != null) {
            if (line.startsWith("bestmove")) {
                String[] parts = line.split("\\s+");
                if (parts.length < 2 || "(none)".equals(parts[1]) || "0000".equals(parts[1])) {
                    throw new IOException("Stockfish не нашёл допустимый ход.");
                }
                return parts[1];
            }
        }
        throw new IOException("Stockfish завершил работу до получения bestmove.");
    }

    /** Returns evaluation in pawns from White's point of view. */
    public synchronized double getEvaluation(String fen, int depth) throws IOException {
        ensureStarted();
        sendCommand("position fen " + fen);
        sendCommand("go depth " + Math.max(1, depth));

        double evaluation = Double.NaN;
        int bestDepth = -1;
        String line;

        while ((line = reader.readLine()) != null) {
            if (line.startsWith("info ") && line.contains(" score ")) {
                String[] parts = line.trim().split("\\s+");
                int currentDepth = 0;
                int multiPv = 1;
                double currentEvaluation = Double.NaN;

                for (int i = 0; i < parts.length - 1; i++) {
                    if ("depth".equals(parts[i])) {
                        currentDepth = parseInt(parts[i + 1], 0);
                    } else if ("multipv".equals(parts[i])) {
                        multiPv = parseInt(parts[i + 1], 1);
                    } else if ("score".equals(parts[i]) && i + 2 < parts.length) {
                        if ("cp".equals(parts[i + 1])) {
                            currentEvaluation = parseInt(parts[i + 2], 0) / 100.0;
                        } else if ("mate".equals(parts[i + 1])) {
                            int mate = parseInt(parts[i + 2], 0);
                            currentEvaluation = mate > 0 ? 1000.0 : mate < 0 ? -1000.0 : 0.0;
                        }
                    }
                }

                if (multiPv == 1 && currentDepth >= bestDepth && !Double.isNaN(currentEvaluation)) {
                    bestDepth = currentDepth;
                    evaluation = currentEvaluation;
                }
            }

            if (line.startsWith("bestmove")) {
                break;
            }
        }

        if (Double.isNaN(evaluation)) {
            throw new IOException("Не удалось получить оценку Stockfish.");
        }

        // UCI scores are relative to the side to move; convert to White's perspective.
        String[] fenParts = fen.trim().split("\\s+");
        if (fenParts.length > 1 && "b".equals(fenParts[1])) {
            evaluation = -evaluation;
        }
        return evaluation;
    }

    public synchronized String getAnalysis(String fen, int depth) throws IOException {
        ensureStarted();
        sendCommand("position fen " + fen);
        sendCommand("go depth " + Math.max(1, depth));

        Map<Integer, String> variations = new TreeMap<>();
        Map<Integer, Integer> depths = new TreeMap<>();
        Map<Integer, Double> scores = new TreeMap<>();
        Map<Integer, String> moves = new TreeMap<>();
        String line;

        while ((line = reader.readLine()) != null) {
            if (line.startsWith("info ") && line.contains(" pv ")) {
                String[] parts = line.trim().split("\\s+");
                int currentDepth = 0;
                int multiPv = 1;
                Double score = null;
                String pv = "";

                for (int i = 0; i < parts.length; i++) {
                    if ("depth".equals(parts[i]) && i + 1 < parts.length) {
                        currentDepth = parseInt(parts[i + 1], 0);
                    } else if ("multipv".equals(parts[i]) && i + 1 < parts.length) {
                        multiPv = parseInt(parts[i + 1], 1);
                    } else if ("score".equals(parts[i]) && i + 2 < parts.length) {
                        if ("cp".equals(parts[i + 1])) {
                            score = parseInt(parts[i + 2], 0) / 100.0;
                        } else if ("mate".equals(parts[i + 1])) {
                            int mate = parseInt(parts[i + 2], 0);
                            score = mate > 0 ? 1000.0 : mate < 0 ? -1000.0 : 0.0;
                        }
                    } else if ("pv".equals(parts[i])) {
                        StringBuilder builder = new StringBuilder();
                        for (int j = i + 1; j < parts.length; j++) {
                            if (builder.length() > 0) builder.append(' ');
                            builder.append(parts[j]);
                        }
                        pv = builder.toString();
                        break;
                    }
                }

                if (score != null && currentDepth >= depths.getOrDefault(multiPv, -1)) {
                    depths.put(multiPv, currentDepth);
                    if ("b".equals(fen.trim().split("\\s+")[1])) score = -score;
                    scores.put(multiPv, score);
                    variations.put(multiPv, pv);
                    moves.put(multiPv, pv.isBlank() ? "" : formatMove(pv.split("\\s+")[0]));
                }
            }
            if (line.startsWith("bestmove")) break;
        }

        StringBuilder result = new StringBuilder();
        if (!moves.isEmpty() && !moves.getOrDefault(1, "").isBlank()) {
            result.append("Лучший ход: ").append(moves.get(1)).append('\n');
        } else {
            result.append("Лучший ход: не найден\n");
        }

        for (Integer index : variations.keySet()) {
            result.append('\n').append(index).append(") ")
                    .append("Оценка: ")
                    .append(String.format(Locale.US, "%+.2f", scores.get(index)))
                    .append(" | Глубина: ").append(depths.get(index))
                    .append(" | Вариант: ").append(formatPv(variations.get(index)));
        }
        return result.toString();
    }

    private String formatPv(String pv) {
        if (pv == null || pv.isBlank()) return "—";
        StringBuilder result = new StringBuilder();
        for (String move : pv.split("\\s+")) {
            if (result.length() > 0) result.append(' ');
            result.append(formatMove(move));
        }
        return result.toString();
    }

    private String formatMove(String move) {
        if (move == null || move.length() < 4) return move == null ? "" : move;
        String formatted = move.substring(0, 2) + "-" + move.substring(2, 4);
        if (move.length() > 4) formatted += "=" + Character.toUpperCase(move.charAt(4));
        return formatted;
    }

    private int parseInt(String value, int fallback) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private void sendCommand(String command) throws IOException {
        ensureStarted();
        writer.write(command);
        writer.newLine();
        writer.flush();
    }

    private void readUntil(String expected) throws IOException {
        String line;
        while ((line = reader.readLine()) != null) {
            if (line.equals(expected)) return;
        }
        throw new IOException("Stockfish не ответил: " + expected);
    }

    private void ensureStarted() throws IOException {
        if (process == null || !process.isAlive() || reader == null || writer == null) {
            throw new IOException("Stockfish не запущен.");
        }
    }

    @Override
    public synchronized void close() throws IOException {
        if (process == null) return;
        if (process.isAlive() && writer != null) {
            try {
                writer.write("quit");
                writer.newLine();
                writer.flush();
            } catch (IOException ignored) {
                // Process may already be shutting down.
            }
        }
        try {
            if (!process.waitFor(2, java.util.concurrent.TimeUnit.SECONDS)) {
                process.destroy();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            process.destroyForcibly();
        }
        if (reader != null) reader.close();
        if (writer != null) writer.close();
        process = null;
        reader = null;
        writer = null;
    }
}
