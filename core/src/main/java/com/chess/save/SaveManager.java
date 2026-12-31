package com.chess.save;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonWriter;
import com.chess.model.Board;
import com.chess.model.GameState;

public class SaveManager {
    private static final String SAVE_STANDARD = "chess_save_standard.json";
    private static final String SAVE_DRAFTS   = "chess_save_drafts.json";
    private static final String SAVE_GASTER   = "chess_save_gaster.json";
    private final Json json;

    public SaveManager() {
        json = new Json();
        json.setOutputType(JsonWriter.OutputType.json);
    }

    private String getFile(Board.GameMode mode) {
        switch (mode) {
            case DRAFTS: return SAVE_DRAFTS;
            case GASTER: return SAVE_GASTER;
            default: return SAVE_STANDARD;
        }
    }

    public void saveGame(GameState state) {
        Board.GameMode mode = state.board.gameMode;
        String jsonStr = json.toJson(state);
        FileHandle file = Gdx.files.local(getFile(mode));
        file.writeString(jsonStr, false);
    }

    public GameState loadGame(Board.GameMode mode) {
        FileHandle file = Gdx.files.local(getFile(mode));
        if (!file.exists()) return null;
        String jsonStr = file.readString();
        return json.fromJson(GameState.class, jsonStr);
    }

    public boolean saveExists(Board.GameMode mode) {
        return Gdx.files.local(getFile(mode)).exists();
    }
}
