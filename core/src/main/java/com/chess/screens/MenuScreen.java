package com.chess.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.chess.ChessGame;
import com.chess.model.Board;
import com.chess.save.SaveManager;
import com.chess.utils.Fonts;

public class MenuScreen implements Screen {
    private final ChessGame game;
    private Stage stage;
    private Skin skin;
    private BitmapFont font;
    private Texture whiteTex;
    private SaveManager saveManager;
    private boolean disposed = false;

    private Drawable dimBg;
    private Drawable cardBg;

    private Table currentMenu;
    private Table timerOverlay;

    private static final float WORLD_WIDTH = 480f;
    private static final float WORLD_HEIGHT = 800f;

    public MenuScreen(ChessGame game) {
        this.game = game;
        saveManager = new SaveManager();
        stage = new Stage(new ExtendViewport(WORLD_WIDTH, WORLD_HEIGHT));
        Gdx.input.setInputProcessor(stage);
        buildSkin();
        showMainMenu();
    }

    private void buildSkin() {
        skin = new Skin();
        Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pm.setColor(Color.WHITE);
        pm.fill();
        whiteTex = new Texture(pm);
        pm.dispose();
        TextureRegionDrawable white = new TextureRegionDrawable(new TextureRegion(whiteTex));

        dimBg = white.tint(new Color(0f, 0f, 0f, 0.7f));
        cardBg = white.tint(new Color(0.2f, 0.2f, 0.28f, 1f));

        font = Fonts.getMontserrat();
        font.getData().setScale(1.1f);

        TextButton.TextButtonStyle btn = new TextButton.TextButtonStyle();
        btn.font = font;
        btn.fontColor = Color.WHITE;
        btn.up = white.tint(new Color(0.22f, 0.32f, 0.75f, 1));
        btn.over = white.tint(new Color(0.30f, 0.42f, 0.88f, 1));
        btn.down = white.tint(new Color(0.14f, 0.20f, 0.50f, 1));
        btn.disabled = white.tint(new Color(0.3f, 0.3f, 0.3f, 1));
        skin.add("default", btn);

        Label.LabelStyle lbl = new Label.LabelStyle();
        lbl.font = font;
        lbl.fontColor = Color.WHITE;
        skin.add("default", lbl);
    }

    private void setCurrentMenu(Table newMenu) {
        if (currentMenu != null) currentMenu.remove();
        currentMenu = newMenu;
        stage.addActor(currentMenu);
    }

    private void showMainMenu() {
        Table table = new Table();
        table.setFillParent(true);
        table.center();

        Label title = new Label("Chess", skin);
        title.setFontScale(2.3f);
        table.add(title).padBottom(30f).row();

        TextButton standardBtn = new TextButton("Standard", skin);
        standardBtn.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                showStandardMenu();
            }
        });
        table.add(standardBtn).width(300).height(60).padBottom(12f).row();

        TextButton minigamesBtn = new TextButton("Minigames", skin);
        minigamesBtn.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                showMinigamesMenu();
            }
        });
        table.add(minigamesBtn).width(300).height(60).padBottom(16f).row();

        TextButton secretBtn = new TextButton("Network / Secret", skin);
        secretBtn.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                game.setScreen(new SecretScreen(game));
                dispose();
            }
        });
        table.add(secretBtn).width(300).height(60);

        setCurrentMenu(table);
    }

    private void showStandardMenu() {
        Table table = new Table();
        table.setFillParent(true);
        table.center();

        Label title = new Label("Standard", skin);
        title.setFontScale(1.8f);
        table.add(title).padBottom(24f).row();

        TextButton newGameBtn = new TextButton("New Game", skin);
        newGameBtn.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                showTimerDialog(Board.GameMode.STANDARD);
            }
        });
        table.add(newGameBtn).width(300).height(60).padBottom(12f).row();

        TextButton continueBtn = new TextButton("Continue", skin);
        if (!saveManager.saveExists(Board.GameMode.STANDARD)) {
            continueBtn.setDisabled(true);
            continueBtn.getLabel().setColor(Color.GRAY);
        }
        continueBtn.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (saveManager.saveExists(Board.GameMode.STANDARD)) {
                    game.setScreen(new ChessScreen(game, true, Board.GameMode.STANDARD));
                    dispose();
                }
            }
        });
        table.add(continueBtn).width(300).height(60).padBottom(20f).row();

        TextButton backBtn = new TextButton("Back", skin);
        backBtn.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                showMainMenu();
            }
        });
        table.add(backBtn).width(200).height(50);

        setCurrentMenu(table);
    }

    private void showMinigamesMenu() {
        Table table = new Table();
        table.setFillParent(true);
        table.center();

        Label title = new Label("Minigames", skin);
        title.setFontScale(1.8f);
        table.add(title).padBottom(24f).row();

        TextButton draftsBtn = new TextButton("Drafts", skin);
        draftsBtn.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                showTimerDialog(Board.GameMode.DRAFTS);
            }
        });
        table.add(draftsBtn).width(300).height(56).padBottom(8f).row();

        TextButton contDrafts = new TextButton("Continue Drafts", skin);
        if (!saveManager.saveExists(Board.GameMode.DRAFTS)) {
            contDrafts.setDisabled(true);
            contDrafts.getLabel().setColor(Color.GRAY);
        }
        contDrafts.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (saveManager.saveExists(Board.GameMode.DRAFTS)) {
                    game.setScreen(new ChessScreen(game, true, Board.GameMode.DRAFTS));
                    dispose();
                }
            }
        });
        table.add(contDrafts).width(300).height(50).padBottom(12f).row();

        TextButton gasterBtn = new TextButton("GASTER", skin);
        gasterBtn.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                showTimerDialog(Board.GameMode.GASTER);
            }
        });
        table.add(gasterBtn).width(300).height(56).padBottom(8f).row();

        TextButton contGaster = new TextButton("Continue GASTER", skin);
        if (!saveManager.saveExists(Board.GameMode.GASTER)) {
            contGaster.setDisabled(true);
            contGaster.getLabel().setColor(Color.GRAY);
        }
        contGaster.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (saveManager.saveExists(Board.GameMode.GASTER)) {
                    game.setScreen(new ChessScreen(game, true, Board.GameMode.GASTER));
                    dispose();
                }
            }
        });
        table.add(contGaster).width(300).height(50).padBottom(20f).row();

        TextButton backBtn = new TextButton("Back", skin);
        backBtn.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                showMainMenu();
            }
        });
        table.add(backBtn).width(200).height(50);

        setCurrentMenu(table);
    }

    private void showTimerDialog(Board.GameMode mode) {
        if (timerOverlay != null) return;
        timerOverlay = new Table();
        timerOverlay.setFillParent(true);
        timerOverlay.setBackground(dimBg);

        Table card = new Table();
        card.setBackground(cardBg);
        card.pad(24f);

        Label msg = new Label("Choose timer", skin);
        msg.setAlignment(Align.center);
        card.add(msg).width(360).padBottom(18f).row();

        TextButton noTimer = new TextButton("No Timer", skin);
        TextButton t3 = new TextButton("3 min", skin);
        TextButton t5 = new TextButton("5 min", skin);
        TextButton t10 = new TextButton("10 min", skin);
        TextButton cancel = new TextButton("Cancel", skin);

        noTimer.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                startLocalGame(mode, false, 300f);
            }
        });
        t3.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                startLocalGame(mode, true, 180f);
            }
        });
        t5.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                startLocalGame(mode, true, 300f);
            }
        });
        t10.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                startLocalGame(mode, true, 600f);
            }
        });
        cancel.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                closeTimerDialog();
            }
        });

        Table row1 = new Table();
        row1.add(noTimer).width(160).height(52).pad(6);
        row1.add(t3).width(160).height(52).pad(6);
        card.add(row1).padBottom(8f).row();

        Table row2 = new Table();
        row2.add(t5).width(160).height(52).pad(6);
        row2.add(t10).width(160).height(52).pad(6);
        card.add(row2).padBottom(12f).row();

        card.add(cancel).width(200).height(50);

        timerOverlay.add(card);
        stage.addActor(timerOverlay);
    }

    private void startLocalGame(Board.GameMode mode, boolean useTimer, float seconds) {
        closeTimerDialog();
        game.setScreen(new ChessScreen(game, false, mode, useTimer, seconds));
        dispose();
    }

    private void closeTimerDialog() {
        if (timerOverlay != null) {
            timerOverlay.remove();
            timerOverlay = null;
        }
    }

    @Override
    public void render(float delta) {
        Gdx.gl.glClearColor(0.12f, 0.12f, 0.14f, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        stage.act(delta);
        stage.draw();
    }

    @Override public void show() {}
    @Override public void resize(int width, int height) { stage.getViewport().update(width, height, true); }
    @Override public void pause() {}
    @Override public void resume() {}
    @Override public void hide() {}

    @Override
    public void dispose() {
        if (disposed) return;
        disposed = true;
        if (stage != null) { stage.dispose(); stage = null; }
        if (skin != null) { skin.dispose(); skin = null; }
        if (whiteTex != null) { whiteTex.dispose(); whiteTex = null; }
    }
}
