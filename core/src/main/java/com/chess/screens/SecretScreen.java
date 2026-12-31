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
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Timer;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.chess.ChessGame;
import com.chess.model.Board;
import com.chess.model.GameState;
import com.chess.network.LanDiscovery;
import com.chess.network.NetworkManager;
import com.chess.utils.Fonts;
import com.chess.utils.Profile;

public class SecretScreen implements Screen {
    private final ChessGame game;
    private Stage stage;
    private Skin skin;
    private BitmapFont font;
    private Texture whiteTex;

    private Drawable dimBg;
    private Drawable cardBg;
    private Table timerOverlay;
    private Table modeOverlay;

    private Label statusLabel;
    private TextField nicknameField;
    private NetworkManager net;
    private boolean transferred = false;
    private boolean disposed = false;
    private boolean isScanning = false;

    private TextButton hostBtn;
    private Table serversTable;
    private ScrollPane scrollPane;
    private Timer.Task scanTask;

    private static final float WORLD_WIDTH = 480f;
    private static final float WORLD_HEIGHT = 800f;

    public SecretScreen(ChessGame game) {
        this.game = game;
        stage = new Stage(new ExtendViewport(WORLD_WIDTH, WORLD_HEIGHT));
        Gdx.input.setInputProcessor(stage);
        buildSkin();
        buildUI();
        startAutoScan();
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
        font.getData().setScale(0.95f);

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

        ScrollPane.ScrollPaneStyle scrollStyle = new ScrollPane.ScrollPaneStyle();
        scrollStyle.vScroll = white.tint(new Color(0.2f, 0.2f, 0.2f, 1));
        scrollStyle.vScrollKnob = white.tint(new Color(0.5f, 0.5f, 0.5f, 1));
        skin.add("default", scrollStyle);

        TextField.TextFieldStyle tf = new TextField.TextFieldStyle();
        tf.font = font;
        tf.fontColor = Color.WHITE;
        tf.background = white.tint(new Color(0.15f, 0.15f, 0.2f, 1));
        tf.cursor = white.tint(Color.WHITE);
        tf.selection = white.tint(new Color(0.3f, 0.4f, 0.8f, 0.6f));
        skin.add("default", tf);
    }

    private void buildUI() {
        Table mainTable = new Table();
        mainTable.setFillParent(true);
        mainTable.top().padTop(15f);

        Label title = new Label("Network Lobby", skin);
        title.setFontScale(1.7f);
        mainTable.add(title).padBottom(10f).row();

        mainTable.add(new Label("Your Nickname:", skin)).padBottom(4f).row();
        nicknameField = new TextField(Profile.getNickname(), skin);
        nicknameField.setMaxLength(15);
        mainTable.add(nicknameField).width(300).height(46).padBottom(12f).row();

        hostBtn = new TextButton("Host Game", skin);
        hostBtn.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                showModeDialog();
            }
        });
        mainTable.add(hostBtn).width(300).height(54).padBottom(10f).row();

        mainTable.add(new Label("--- OR ---", skin)).padBottom(10f).row();

        serversTable = new Table();
        serversTable.top();
        scrollPane = new ScrollPane(serversTable, skin);
        scrollPane.setFadeScrollBars(false);
        mainTable.add(scrollPane).width(400).height(240).padBottom(8f).row();

        statusLabel = new Label("Searching for games...", skin);
        statusLabel.setAlignment(Align.center);
        statusLabel.setWrap(true);
        mainTable.add(statusLabel).width(400).height(50).padBottom(10f).row();

        TextButton backBtn = new TextButton("Back", skin);
        backBtn.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                game.setScreen(new MenuScreen(game));
                dispose();
            }
        });
        mainTable.add(backBtn).width(200).height(48);

        stage.addActor(mainTable);
    }

    private void showModeDialog() {
        if (modeOverlay != null) return;
        modeOverlay = new Table();
        modeOverlay.setFillParent(true);
        modeOverlay.setBackground(dimBg);

        Table card = new Table();
        card.setBackground(cardBg);
        card.pad(24f);

        Label msg = new Label("Choose mode", skin);
        msg.setAlignment(Align.center);
        card.add(msg).width(340).padBottom(18f).row();

        TextButton stdBtn = new TextButton("Standard", skin);
        TextButton draftsBtn = new TextButton("Drafts", skin);
        TextButton gasterBtn = new TextButton("GASTER", skin);
        TextButton cancelBtn = new TextButton("Cancel", skin);

        stdBtn.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                closeModeDialog();
                showTimerDialog(Board.GameMode.STANDARD);
            }
        });
        draftsBtn.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                closeModeDialog();
                showTimerDialog(Board.GameMode.DRAFTS);
            }
        });
        gasterBtn.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                closeModeDialog();
                showTimerDialog(Board.GameMode.GASTER);
            }
        });
        cancelBtn.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                closeModeDialog();
            }
        });

        card.add(stdBtn).width(240).height(52).padBottom(8f).row();
        card.add(draftsBtn).width(240).height(52).padBottom(8f).row();
        card.add(gasterBtn).width(240).height(52).padBottom(12f).row();
        card.add(cancelBtn).width(200).height(48);

        modeOverlay.add(card);
        stage.addActor(modeOverlay);
    }

    private void closeModeDialog() {
        if (modeOverlay != null) {
            modeOverlay.remove();
            modeOverlay = null;
        }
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
                startHostWithTimer(mode, false, 300f);
            }
        });
        t3.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                startHostWithTimer(mode, true, 180f);
            }
        });
        t5.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                startHostWithTimer(mode, true, 300f);
            }
        });
        t10.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                startHostWithTimer(mode, true, 600f);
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

    private void startHostWithTimer(Board.GameMode mode, boolean useTimer, float seconds) {
        closeTimerDialog();
        startHost(mode, useTimer, seconds);
    }

    private void closeTimerDialog() {
        if (timerOverlay != null) {
            timerOverlay.remove();
            timerOverlay = null;
        }
    }

    private void startAutoScan() {
        if (scanTask != null) scanTask.cancel();
        scanTask = new Timer.Task() {
            @Override
            public void run() {
                if (!disposed && !transferred && net == null) startScan();
            }
        };
        Timer.schedule(scanTask, 0.5f, 3f);
    }

    private void startScan() {
        if (isScanning) return;
        isScanning = true;

        LanDiscovery.scanNetwork(foundServers -> {
            isScanning = false;
            if (disposed || transferred || net != null) return;

            serversTable.clear();
            if (foundServers.size == 0) {
                statusLabel.setText("No games found. Waiting...");
            } else {
                statusLabel.setText("Found " + foundServers.size + " game(s). Tap to join.");
                for (LanDiscovery.ServerInfo server : foundServers) {
                    TextButton joinBtn = new TextButton("Join: " + server.nickname, skin);
                    joinBtn.addListener(new ClickListener() {
                        @Override public void clicked(InputEvent event, float x, float y) {
                            startClient(server.ip);
                        }
                    });
                    serversTable.add(joinBtn).width(360).height(48).pad(4).row();
                }
            }
        });
    }

    private void startHost(Board.GameMode mode, boolean useTimer, float seconds) {
        if (net != null) return;
        if (scanTask != null) scanTask.cancel();

        Profile.setNickname(nicknameField.getText());
        nicknameField.setDisabled(true);
        hostBtn.setDisabled(true);

        final GameState gs = new GameState();
        gs.board.gameMode = mode;
        gs.useTimer = useTimer;
        gs.initialTimeSeconds = seconds;
        gs.resetTimers();

        net = new NetworkManager();
        net.setNickname(Profile.getDisplayName());

        net.setListener(new NetworkManager.NetListener() {
            @Override public void onConnected(boolean isWhite) {
                if (transferred || disposed) return;
                transferred = true;
                LanDiscovery.stopBroadcasting();
                game.setScreen(new ChessScreen(game, net, gs));
                dispose();
            }
            @Override public void onGameStateChanged() {}
            @Override public void onError(String msg) {
                statusLabel.setText("Error: " + msg);
                nicknameField.setDisabled(false);
                hostBtn.setDisabled(false);
                LanDiscovery.stopBroadcasting();
                net = null;
                startAutoScan();
            }
            @Override public void onDisconnected() {}
            @Override public void onRematchRequested() {}
            @Override public void onRematchStart() {}
        });

        net.startServer(gs);
        LanDiscovery.startBroadcasting(Profile.getDisplayName());
        statusLabel.setText("Waiting for opponent (" + mode.name() + ")...");
        serversTable.clear();
    }

    private void startClient(String ip) {
        if (scanTask != null) scanTask.cancel();

        Profile.setNickname(nicknameField.getText());
        nicknameField.setDisabled(true);
        hostBtn.setDisabled(true);
        serversTable.clear();
        statusLabel.setText("Connecting...");

        final GameState gs = new GameState();
        net = new NetworkManager();
        net.setNickname(Profile.getDisplayName());

        net.setListener(new NetworkManager.NetListener() {
            @Override public void onConnected(boolean isWhite) {
                if (transferred || disposed) return;
                transferred = true;
                game.setScreen(new ChessScreen(game, net, gs));
                dispose();
            }
            @Override public void onGameStateChanged() {}
            @Override public void onError(String msg) {
                statusLabel.setText("Error: " + msg);
                nicknameField.setDisabled(false);
                hostBtn.setDisabled(false);
                net = null;
                startAutoScan();
            }
            @Override public void onDisconnected() {}
            @Override public void onRematchRequested() {}
            @Override public void onRematchStart() {}
        });
        net.connectClient(ip, gs);
    }

    @Override
    public void render(float delta) {
        Gdx.gl.glClearColor(0.12f, 0.12f, 0.14f, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        stage.act(delta);
        stage.draw();
    }

    @Override public void show() {}
    @Override public void resize(int w, int h) { stage.getViewport().update(w, h, true); }
    @Override public void pause() {}
    @Override public void resume() {}
    @Override public void hide() {}

    @Override
    public void dispose() {
        if (disposed) return;
        disposed = true;

        if (scanTask != null) scanTask.cancel();
        LanDiscovery.stopBroadcasting();
        if (!transferred && net != null) net.stop();

        if (stage != null) { stage.dispose(); stage = null; }
        if (skin != null) { skin.dispose(); skin = null; }
        if (whiteTex != null) { whiteTex.dispose(); whiteTex = null; }
    }
}
