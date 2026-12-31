package com.chess.utils;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.chess.model.ChessColor;
import com.chess.model.PieceType;

import java.util.EnumMap;
import java.util.Map;

public class PieceTextures {
    private final Map<PieceType, Texture> whitePieces = new EnumMap<>(PieceType.class);
    private final Map<PieceType, Texture> blackPieces = new EnumMap<>(PieceType.class);
    private final int SIZE = 128;

    public PieceTextures() {
        generateAll();
    }

    private void generateAll() {
        for (PieceType type : PieceType.values()) {
            whitePieces.put(type, createPieceTexture(type, ChessColor.WHITE));
            blackPieces.put(type, createPieceTexture(type, ChessColor.BLACK));
        }
    }

    public Texture getTexture(PieceType type, ChessColor color) {
        return color == ChessColor.WHITE ? whitePieces.get(type) : blackPieces.get(type);
    }

    private Texture createPieceTexture(PieceType type, ChessColor color) {
        Pixmap pm = new Pixmap(SIZE, SIZE, Pixmap.Format.RGBA8888);
        pm.setColor(0, 0, 0, 0); // Прозрачный фон
        pm.fill();

        Color outlineColor = new Color(0.1f, 0.1f, 0.1f, 1f); // Темный контур
        Color fillColor = (color == ChessColor.WHITE) ? new Color(0.95f, 0.95f, 0.95f, 1f) : new Color(0.2f, 0.2f, 0.2f, 1f);
        Color shadowColor = new Color(0, 0, 0, 0.25f);
        Color highlightColor = (color == ChessColor.WHITE) ? Color.WHITE : new Color(0.4f, 0.4f, 0.4f, 1f);

        // 1. Тень (смещена вправо и вниз)
        pm.setColor(shadowColor);
        drawBase(pm, type, 4, -4, 0);
        drawBody(pm, type, 4, -4, 0);

        // 2. Контур (рисуем фигуру чуть больше, чтобы создать обводку)
        pm.setColor(outlineColor);
        drawBase(pm, type, 0, 0, 3);
        drawBody(pm, type, 0, 0, 3);

        // 3. Основной цвет
        pm.setColor(fillColor);
        drawBase(pm, type, 0, 0, 0);
        drawBody(pm, type, 0, 0, 0);

        // 4. Блик (смещен влево и вверх)
        pm.setColor(highlightColor);
        drawHighlight(pm, type, -2, 2);

        Texture texture = new Texture(pm);
        pm.dispose();
        return texture;
    }

    // --- Основание фигур (общее для всех) ---
    private void drawBase(Pixmap pm, PieceType type, int dx, int dy, int t) {
        int cx = 64 + dx;
        int baseY = 20 + dy;

        // Подставка
        pm.fillRectangle(cx - 40 - t, baseY - t, 80 + t*2, 12 + t*2);
        pm.fillRectangle(cx - 30 - t, baseY + 12 - t, 60 + t*2, 16 + t*2);
        // Маленький изгиб
        pm.fillRectangle(cx - 20 - t, baseY + 28 - t, 40 + t*2, 10 + t*2);
    }

    private void drawBody(Pixmap pm, PieceType type, int dx, int dy, int t) {
        int cx = 64 + dx;
        int baseY = 38 + dy;

        switch (type) {
            case PAWN:
                // Тело пешки
                pm.fillTriangle(cx - 15 - t, baseY - t, cx + 15 + t, baseY - t, cx, baseY + 35 + t);
                // Голова
                pm.fillCircle(cx, baseY + 45, 20 + t);
                break;

            case ROOK:
                // Тело ладьи
                pm.fillRectangle(cx - 25 - t, baseY - t, 50 + t*2, 45 + t*2);
                // Верхняя часть (крепость)
                pm.fillRectangle(cx - 32 - t, baseY + 45 - t, 64 + t*2, 15 + t*2);
                // Зубцы (3 штуки)
                pm.fillRectangle(cx - 30 - t, baseY + 60 - t, 14 + t*2, 15 + t*2);
                pm.fillRectangle(cx - 7 - t, baseY + 60 - t, 14 + t*2, 15 + t*2);
                pm.fillRectangle(cx + 16 - t, baseY + 60 - t, 14 + t*2, 15 + t*2);
                break;

            case KNIGHT:
                // Шея (основа)
                pm.fillTriangle(cx - 15 - t, baseY - t, cx + 15 + t, baseY - t, cx + 20 + t, baseY + 50 + t);
                // Задняя часть головы
                pm.fillTriangle(cx - 15 - t, baseY - t, cx + 20 + t, baseY + 50 + t, cx - 10 + t, baseY + 60 + t);
                // Морда (вытянутая)
                pm.fillTriangle(cx + 20 + t, baseY + 50 + t, cx + 45 + t, baseY + 45 + t, cx + 10 + t, baseY + 70 + t);
                // Уши
                pm.fillTriangle(cx + 5 - t, baseY + 60 - t, cx + 15 + t, baseY + 85 + t, cx + 20 + t, baseY + 60 + t);
                break;

            case BISHOP:
                // Тело (митра)
                pm.fillTriangle(cx - 25 - t, baseY - t, cx + 25 + t, baseY - t, cx, baseY + 70 + t);
                // Верхний шарик
                pm.fillCircle(cx, baseY + 75, 14 + t);
                break;

            case QUEEN:
                // Тело (трапеция)
                pm.fillTriangle(cx - 25 - t, baseY - t, cx + 25 + t, baseY - t, cx + 35 + t, baseY + 55 + t);
                pm.fillTriangle(cx - 25 - t, baseY - t, cx + 35 + t, baseY + 55 + t, cx - 35 + t, baseY + 55 + t);
                // Корона (основа)
                pm.fillRectangle(cx - 40 - t, baseY + 55 - t, 80 + t*2, 12 + t*2);
                // Зубцы короны
                pm.fillCircle(cx - 30, baseY + 67, 10 + t);
                pm.fillCircle(cx - 15, baseY + 72, 10 + t);
                pm.fillCircle(cx, baseY + 75, 10 + t);
                pm.fillCircle(cx + 15, baseY + 72, 10 + t);
                pm.fillCircle(cx + 30, baseY + 67, 10 + t);
                break;

            case KING:
                // Тело (трапеция)
                pm.fillTriangle(cx - 25 - t, baseY - t, cx + 25 + t, baseY - t, cx + 30 + t, baseY + 50 + t);
                pm.fillTriangle(cx - 25 - t, baseY - t, cx + 30 + t, baseY + 50 + t, cx - 30 + t, baseY + 50 + t);
                // Корона (основа)
                pm.fillRectangle(cx - 32 - t, baseY + 50 - t, 64 + t*2, 12 + t*2);
                // Верхушка короны
                pm.fillCircle(cx, baseY + 62, 18 + t);
                // Крест
                pm.fillRectangle(cx - 5 - t, baseY + 75 - t, 10 + t*2, 30 + t*2);
                pm.fillRectangle(cx - 15 - t, baseY + 83 - t, 30 + t*2, 10 + t*2);
                break;
        }
    }

    // Легкий блик для объема
    private void drawHighlight(Pixmap pm, PieceType type, int dx, int dy) {
        int cx = 64 + dx;
        int baseY = 38 + dy;

        switch (type) {
            case PAWN: pm.fillCircle(cx - 6, baseY + 50, 6); break;
            case ROOK: pm.fillRectangle(cx - 15, baseY + 10, 6, 25); break;
            case KNIGHT: pm.fillTriangle(cx - 5, baseY + 20, cx + 10, baseY + 40, cx - 5, baseY + 50); break;
            case BISHOP: pm.drawLine(cx - 5, baseY + 10, cx - 5, baseY + 40); break;
            case QUEEN:
                pm.fillCircle(cx - 15, baseY + 72, 3);
                pm.fillCircle(cx + 5, baseY + 75, 3);
                pm.fillRectangle(cx - 20, baseY + 15, 6, 20);
                break;
            case KING:
                pm.fillCircle(cx - 8, baseY + 60, 5);
                pm.fillRectangle(cx - 20, baseY + 15, 6, 20);
                break;
        }
    }

    public void dispose() {
        for (Texture t : whitePieces.values()) t.dispose();
        for (Texture t : blackPieces.values()) t.dispose();
        whitePieces.clear();
        blackPieces.clear();
    }
}
