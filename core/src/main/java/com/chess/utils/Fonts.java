package com.chess.utils;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;

public class Fonts {
    private static BitmapFont montserrat;
    private static BitmapFont whitePieceFont;
    private static BitmapFont blackPieceFont;
    private static BitmapFont whitePieceFontSelected;
    private static BitmapFont blackPieceFontSelected;
    private static BitmapFont whitePieceFontSmall;
    private static BitmapFont blackPieceFontSmall;

    public static BitmapFont getMontserrat() {
        if (montserrat == null) {
            FreeTypeFontGenerator generator = new FreeTypeFontGenerator(Gdx.files.internal("Montserrat-Bold.ttf"));
            FreeTypeFontGenerator.FreeTypeFontParameter parameter = new FreeTypeFontGenerator.FreeTypeFontParameter();
            parameter.size = 24;
            parameter.characters = FreeTypeFontGenerator.DEFAULT_CHARS +
                "АБВГДЕЁЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯабвгдеёжзийклмнопрстуфхцчшщъыьэюя";
            montserrat = generator.generateFont(parameter);
            generator.dispose();
        }
        return montserrat;
    }

    public static BitmapFont getWhitePieceFont() {
        if (whitePieceFont == null) whitePieceFont = generatePieceFont(Color.WHITE, Color.BLACK, 48, 1.5f);
        return whitePieceFont;
    }

    public static BitmapFont getBlackPieceFont() {
        if (blackPieceFont == null) blackPieceFont = generatePieceFont(new Color(0.15f, 0.15f, 0.15f, 1f), new Color(0.6f, 0.6f, 0.6f, 1f), 48, 1.2f);
        return blackPieceFont;
    }

    public static BitmapFont getWhitePieceFontSelected() {
        if (whitePieceFontSelected == null) whitePieceFontSelected = generatePieceFont(Color.WHITE, Color.BLACK, 60, 1.5f);
        return whitePieceFontSelected;
    }

    public static BitmapFont getBlackPieceFontSelected() {
        if (blackPieceFontSelected == null) blackPieceFontSelected = generatePieceFont(new Color(0.15f, 0.15f, 0.15f, 1f), new Color(0.6f, 0.6f, 0.6f, 1f), 60, 1.2f);
        return blackPieceFontSelected;
    }

    public static BitmapFont getWhitePieceFontSmall() {
        if (whitePieceFontSmall == null) whitePieceFontSmall = generatePieceFont(Color.WHITE, Color.BLACK, 24, 1.0f);
        return whitePieceFontSmall;
    }

    public static BitmapFont getBlackPieceFontSmall() {
        if (blackPieceFontSmall == null) blackPieceFontSmall = generatePieceFont(new Color(0.15f, 0.15f, 0.15f, 1f), new Color(0.6f, 0.6f, 0.6f, 1f), 24, 0.8f);
        return blackPieceFontSmall;
    }

    private static BitmapFont generatePieceFont(Color color, Color borderColor, int size, float borderWidth) {
        FreeTypeFontGenerator generator = new FreeTypeFontGenerator(Gdx.files.internal("DejaVuSans.ttf"));
        FreeTypeFontGenerator.FreeTypeFontParameter parameter = new FreeTypeFontGenerator.FreeTypeFontParameter();
        parameter.size = size;
        parameter.characters = FreeTypeFontGenerator.DEFAULT_CHARS + "♔♕♖♗♘♙♚♛♜♝♞♟";
        parameter.color = color;
        parameter.borderWidth = borderWidth;
        parameter.borderColor = borderColor;
        BitmapFont font = generator.generateFont(parameter);
        generator.dispose();
        return font;
    }

    public static void dispose() {
        if (montserrat != null) { montserrat.dispose(); montserrat = null; }
        if (whitePieceFont != null) { whitePieceFont.dispose(); whitePieceFont = null; }
        if (blackPieceFont != null) { blackPieceFont.dispose(); blackPieceFont = null; }
        if (whitePieceFontSelected != null) { whitePieceFontSelected.dispose(); whitePieceFontSelected = null; }
        if (blackPieceFontSelected != null) { blackPieceFontSelected.dispose(); blackPieceFontSelected = null; }
        if (whitePieceFontSmall != null) { whitePieceFontSmall.dispose(); whitePieceFontSmall = null; }
        if (blackPieceFontSmall != null) { blackPieceFontSmall.dispose(); blackPieceFontSmall = null; }
    }
}
