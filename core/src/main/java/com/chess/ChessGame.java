package com.chess;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.chess.network.MulticastController;
import com.chess.network.MulticastControllerStub;
import com.chess.screens.MenuScreen;
import com.chess.utils.Fonts;

public class ChessGame extends Game {
    public static MulticastController multicastController = new MulticastControllerStub();

    @Override
    public void create() {
        setScreen(new MenuScreen(this));
    }

    @Override
    public void dispose() {
        if (getScreen() != null) getScreen().dispose();
        Fonts.dispose();
        super.dispose();
        Gdx.app.exit();
    }
}
