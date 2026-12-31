package com.chess.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector2;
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
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Timer;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.chess.ChessGame;
import com.chess.model.Board;
import com.chess.model.ChessColor;
import com.chess.model.GameState;
import com.chess.model.Move;
import com.chess.model.Piece;
import com.chess.model.PieceType;
import com.chess.network.NetworkManager;
import com.chess.save.SaveManager;
import com.chess.utils.Fonts;
import com.chess.utils.Profile;

public class ChessScreen implements Screen {
    private final ChessGame game;
    private Stage stage;
    private Skin skin;
    private ShapeRenderer shapeRenderer;
    private SpriteBatch batch;
    private GameState gameState;
    private SaveManager saveManager;

    private NetworkManager net;
    private boolean isNetwork = false;
    private ChessColor myColor;
    private boolean disposed = false;
    private int lastSavedMoveCount = -1;
    private boolean flipBoard = false;
    private Board.GameMode currentGameMode = Board.GameMode.STANDARD;
    private boolean currentUseTimer = true;
    private float currentInitialTime = 300f;

    private BitmapFont font;
    private Texture whiteTex;

    private Label topNameLabel;
    private Label topTimeLabel;
    private Label turnLabel;
    private Label bottomTimeLabel;
    private Label pingLabel;
    private Label topCheckLabel;
    private Label bottomCheckLabel;
    private int lastPingShown = -1;
    private Label recolorInfoLabel;
    private int[] lastShownRecolorIndices = null;
    private long lastRecolorLocalTime = 0;

    private int lastDisplayedSecond = -1;

    private Drawable dimBg;
    private Drawable cardBg;

    private int selectedRow = -1, selectedCol = -1;
    private Array<Move> highlightedMoves;

    private Table confirmationOverlay;
    private Table disconnectOverlay;
    private Table gameOverOverlay;
    private Table networkMenuOverlay;
    private Table drawOfferOverlay;
    private Table drawWaitingOverlay;
    private TextButton rematchBtn;
    private Label rematchStatusLabel;
    private boolean opponentDisconnected = false;
    private boolean ignoreNextClick = false;
    private boolean gameFinished = false;

    private boolean iWantRematch = false;
    private boolean opponentWantsRematch = false;
    private boolean drawOfferSent = false;

    private boolean isAnimating = false;
    private float animTime = 0;
    private static final float ANIM_DURATION = 0.25f;
    private Move currentAnimMove;
    private int lastMoveHistorySize = 0;
    private float selectedAnimTime = 0;

    private GlyphLayout[] whiteLayouts = new GlyphLayout[6];
    private GlyphLayout[] blackLayouts = new GlyphLayout[6];
    private GlyphLayout[] whiteSelLayouts = new GlyphLayout[6];
    private GlyphLayout[] blackSelLayouts = new GlyphLayout[6];
    private GlyphLayout smallLayout = new GlyphLayout();

    private static final float WORLD_WIDTH = 480f;
    private static final float WORLD_HEIGHT = 800f;

    private float dynCellSize = 55f;
    private float dynBoardX = 20f;
    private float dynBoardY = 180f;

    private final Vector2 tmpVec = new Vector2();

    private static final Color COLOR_LIGHT = new Color(0.9f, 0.8f, 0.6f, 1);
    private static final Color COLOR_DARK = new Color(0.4f, 0.3f, 0.2f, 1);
    private static final Color COLOR_SELECTED = new Color(1, 1, 0, 0.4f);
    private static final Color COLOR_HIGHLIGHT = new Color(0, 1, 0.3f, 0.3f);
    private static final Color COLOR_LAST_MOVE = new Color(1f, 0.9f, 0f, 0.4f);
    private static final Color COLOR_MANDATORY = new Color(1f, 0.35f, 0f, 0.65f);

    private static final Color COLOR_ALERT_RED = new Color(1f, 0.22f, 0.18f, 1f);
    private static final Color COLOR_GOLD = new Color(1f, 0.84f, 0.1f, 1f);
    private static final Color COLOR_STALEMATE = new Color(0.75f, 0.85f, 1f, 1f);
    private static final Color COLOR_TIMEOUT = new Color(1f, 0.55f, 0.1f, 1f);

    private int toScreenRow(int gameRow) { return flipBoard ? gameRow : 7 - gameRow; }
    private int toScreenCol(int gameCol) { return flipBoard ? 7 - gameCol : gameCol; }
    private int toGameRow(int screenRow) { return flipBoard ? screenRow : 7 - screenRow; }
    private int toGameCol(int screenCol) { return flipBoard ? 7 - screenCol : screenCol; }

    public ChessScreen(ChessGame game, boolean loadSaved, Board.GameMode mode, boolean useTimer, float initialTimeSeconds) {
        this.game = game;
        this.isNetwork = false;
        this.flipBoard = false;
        saveManager = new SaveManager();

        if (loadSaved && saveManager.saveExists(mode)) {
            gameState = saveManager.loadGame(mode);
            lastSavedMoveCount = gameState.moveHistory.size;
        } else {
            gameState = new GameState();
            gameState.board.gameMode = mode;
            gameState.useTimer = useTimer;
            gameState.initialTimeSeconds = initialTimeSeconds;
            gameState.resetTimers();
        }

        currentGameMode = gameState.board.gameMode;
        init();
    }

    public ChessScreen(ChessGame game, boolean loadSaved, Board.GameMode mode) {
        this(game, loadSaved, mode, true, 300f);
    }

    public ChessScreen(ChessGame game, NetworkManager net, GameState gameState) {
        this.game = game;
        this.net = net;
        this.gameState = gameState;
        this.isNetwork = true;
        this.myColor = net.isWhite() ? ChessColor.WHITE : ChessColor.BLACK;
        this.flipBoard = (this.myColor == ChessColor.BLACK);
        this.currentGameMode = gameState.board.gameMode;

        net.setListener(new NetworkManager.NetListener() {
            @Override public void onConnected(boolean isWhite) {}
            @Override public void onGameStateChanged() { onNetworkStateChanged(); }
            @Override public void onError(String msg) {
                if (topNameLabel != null) topNameLabel.setText("Error: " + msg);
            }
            @Override public void onDisconnected() {
                Gdx.app.log("NET", "Opponent disconnected");
                showDisconnectOverlay();
            }
            @Override public void onRematchRequested() { handleRematchRequested(); }
            @Override public void onRematchStart() { handleRematchStart(); }
            @Override public void onResigned() { showResignedOverlay(); }
            @Override public void onDrawOffered() { showDrawOfferDialog(); }
            @Override public void onDrawResponse(boolean accepted) { handleDrawResponse(accepted); }
        });
        init();
    }

    private void init() {
        currentUseTimer = gameState.useTimer;
        currentInitialTime = gameState.initialTimeSeconds;

        shapeRenderer = new ShapeRenderer();
        batch = new SpriteBatch();

        stage = new Stage(new ExtendViewport(WORLD_WIDTH, WORLD_HEIGHT));
        Gdx.input.setInputProcessor(stage);
        buildSkin();
        buildUI();
        updateLayout();
        updateUI();
        autoSelectMandatory();

        lastMoveHistorySize = gameState.moveHistory.size;

        String[] symbols = {"♚", "♛", "♜", "♝", "♞", "♟"};
        for (int i = 0; i < 6; i++) {
            whiteLayouts[i] = new GlyphLayout(Fonts.getWhitePieceFont(), symbols[i]);
            blackLayouts[i] = new GlyphLayout(Fonts.getBlackPieceFont(), symbols[i]);
            whiteSelLayouts[i] = new GlyphLayout(Fonts.getWhitePieceFontSelected(), symbols[i]);
            blackSelLayouts[i] = new GlyphLayout(Fonts.getBlackPieceFontSelected(), symbols[i]);
        }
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
        font.getData().setScale(1.0f);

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

    private void buildUI() {
        topNameLabel = new Label("", skin);
        topTimeLabel = new Label("", skin);
        turnLabel = new Label("", skin);
        bottomTimeLabel = new Label("", skin);
        pingLabel = new Label("", skin);

        topNameLabel.setAlignment(Align.right);
        topTimeLabel.setAlignment(Align.right);
        turnLabel.setAlignment(Align.left);
        bottomTimeLabel.setAlignment(Align.right);
        pingLabel.setAlignment(Align.left);

        // Крупные надписи CHECK! с фиксированным текстом, но скрытые.
        // Благодаря фиксированному тексту место под них резервируется всегда —
        // при появлении шаха ничего не «прыгает».
        topCheckLabel = new Label("CHECK!", skin);
        topCheckLabel.setAlignment(Align.center);
        topCheckLabel.setFontScale(1.6f);
        topCheckLabel.setColor(COLOR_ALERT_RED);
        topCheckLabel.setVisible(false);

        bottomCheckLabel = new Label("CHECK!", skin);
        bottomCheckLabel.setAlignment(Align.center);
        bottomCheckLabel.setFontScale(1.6f);
        bottomCheckLabel.setColor(COLOR_ALERT_RED);
        bottomCheckLabel.setVisible(false);

        Table topRightInfo = new Table();
        topRightInfo.add(topTimeLabel).right().padBottom(2f).row();
        topRightInfo.add(topNameLabel).right();

        Table topInfoRow = new Table();
        topInfoRow.add(pingLabel).left().expandX();
        topInfoRow.add(topRightInfo).right();

        // Верхняя панель: строка 1 — ping/ник/время, строка 2 — CHECK!
        recolorInfoLabel = new Label("", skin);
        recolorInfoLabel.setAlignment(Align.center);
        recolorInfoLabel.setFontScale(1.25f);
        recolorInfoLabel.setColor(new Color(0.85f, 0.55f, 1f, 1f));
        recolorInfoLabel.setVisible(false);

        Table topPanel = new Table();
        topPanel.setFillParent(true);
        topPanel.top().padTop(12f).padLeft(15f).padRight(15f);
        topPanel.add(topInfoRow).width(450f).row();
        topPanel.add(topCheckLabel).padTop(4f).row();
        topPanel.add(recolorInfoLabel).padTop(4f).row();
        stage.addActor(topPanel);

        TextButton menuBtn = new TextButton("Menu", skin);
        TextButton saveBtn = new TextButton("Save", skin);

        menuBtn.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (isNetwork) {
                    if (isGameOver() || gameFinished) {
                        if (net != null) net.stop();
                        game.setScreen(new MenuScreen(game));
                        dispose();
                    } else {
                        showNetworkMenu();
                    }
                } else if (isGameOver() || !hasUnsavedMoves()) {
                    game.setScreen(new MenuScreen(game));
                    dispose();
                } else {
                    showLeaveConfirmation();
                }
            }
        });

        saveBtn.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (saveManager != null) {
                    saveManager.saveGame(gameState);
                    lastSavedMoveCount = gameState.moveHistory.size;
                    turnLabel.setText("Game saved");
                }
            }
        });

        // Нижняя панель: строка 1 — ход/время, строка 2 — CHECK!, строка 3 — кнопки
        Table bottomInfoRow = new Table();
        bottomInfoRow.add(turnLabel).left().expandX();
        bottomInfoRow.add(bottomTimeLabel).right();

        Table btnTable = new Table();
        btnTable.add(menuBtn).width(105).height(46).padRight(10);
        if (!isNetwork) btnTable.add(saveBtn).width(105).height(46);

        Table bottomPanel = new Table();
        bottomPanel.setFillParent(true);
        bottomPanel.bottom().padBottom(12f).padLeft(15f).padRight(15f);
        bottomPanel.add(bottomInfoRow).width(450f).padBottom(4f).row();
        bottomPanel.add(bottomCheckLabel).padBottom(4f).row();
        bottomPanel.add(btnTable);

        stage.addActor(bottomPanel);
    }

    private void updateLayout() {
        float worldW = stage.getViewport().getWorldWidth();
        float worldH = stage.getViewport().getWorldHeight();

        // Верх: ping/ник/время + отдельная строка CHECK!
        float topReserve = 185f;
//        Низ: ход/время + строка CHECK! + кнопки
        float bottomReserve = 190f;

        float availW = worldW - 20f;
        float availH = worldH - topReserve - bottomReserve;

        dynCellSize = Math.min(availW / 8f, availH / 8f);
        if (dynCellSize > 65f) dynCellSize = 65f;

        dynBoardX = (worldW - 8f * dynCellSize) / 2f;
        dynBoardY = bottomReserve + (availH - 8f * dynCellSize) / 2f;
    }

    private boolean isGameOver() {
        Board b = gameState.board;
        if (gameState.useTimer && (gameState.whiteTimeLeft <= 0 || gameState.blackTimeLeft <= 0)) return true;
        if (b.gameMode == Board.GameMode.DRAFTS) return b.isGameOverDrafts();
        ChessColor t = b.currentTurn;
        return b.isCheckmate(t) || b.isStalemate(t);
    }

    private boolean hasMandatoryCapture() {
        Board b = gameState.board;
        if (b.gameMode != Board.GameMode.DRAFTS || b.chainInProgress || isGameOver()) return false;
        Array<Move> legal = b.getLegalMoves(b.currentTurn);
        for (Move m : legal) {
            if (m.captured != null) return true;
        }
        return false;
    }

    private void autoSelectMandatory() {
        selectedRow = -1;
        selectedCol = -1;
        highlightedMoves = null;
        Board b = gameState.board;
        if (b.gameMode != Board.GameMode.DRAFTS || isGameOver()) return;

        if (b.chainInProgress) {
            if (!isNetwork || b.currentTurn == myColor) {
                selectedRow = b.chainRow;
                selectedCol = b.chainCol;
                highlightedMoves = getLegalMovesFor(selectedRow, selectedCol);
            }
            return;
        }

        if (hasMandatoryCapture()) {
            if (!isNetwork || b.currentTurn == myColor) {
                Array<Move> legal = b.getLegalMoves(b.currentTurn);
                for (Move m : legal) {
                    if (m.captured != null) {
                        selectedRow = m.fromRow;
                        selectedCol = m.fromCol;
                        highlightedMoves = getLegalMovesFor(selectedRow, selectedCol);
                        selectedAnimTime = 0;
                        break;
                    }
                }
            }
        }
    }

    private boolean hasUnsavedMoves() {
        if (gameState.moveHistory.size == 0) return false;
        return gameState.moveHistory.size != lastSavedMoveCount;
    }

    private void showLeaveConfirmation() {
        if (confirmationOverlay != null) return;
        confirmationOverlay = new Table();
        confirmationOverlay.setFillParent(true);
        confirmationOverlay.setBackground(dimBg);

        Table card = new Table();
        card.setBackground(cardBg);
        card.pad(24f);

        Label msg = new Label("Leave the game?\nUnsaved progress will be lost.", skin);
        msg.setWrap(true);
        msg.setAlignment(Align.center);
        card.add(msg).width(380).padBottom(24f).row();

        TextButton leaveBtn = new TextButton("Leave", skin);
        TextButton stayBtn = new TextButton("Stay", skin);

        leaveBtn.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                game.setScreen(new MenuScreen(game));
                dispose();
            }
        });
        stayBtn.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                closeConfirmation();
            }
        });

        Table btnRow = new Table();
        btnRow.add(leaveBtn).width(160).height(56).pad(8);
        btnRow.add(stayBtn).width(160).height(56).pad(8);
        card.add(btnRow);

        confirmationOverlay.add(card);
        stage.addActor(confirmationOverlay);
    }

    private void closeConfirmation() {
        if (confirmationOverlay != null) {
            confirmationOverlay.remove();
            confirmationOverlay = null;
            ignoreNextClick = true;
        }
    }

    private void showNetworkMenu() {
        if (networkMenuOverlay != null) return;
        networkMenuOverlay = new Table();
        networkMenuOverlay.setFillParent(true);
        networkMenuOverlay.setBackground(dimBg);

        Table card = new Table();
        card.setBackground(cardBg);
        card.pad(24f);

        Label msg = new Label("End game", skin);
        msg.setAlignment(Align.center);
        card.add(msg).width(380).padBottom(20f).row();

        TextButton resignBtn = new TextButton("Resign (I lose)", skin);
        TextButton drawBtn = new TextButton("Offer Draw", skin);
        TextButton cancelBtn = new TextButton("Cancel", skin);

        resignBtn.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                gameFinished = true;
                if (net != null) net.sendResign();
                Timer.schedule(new Timer.Task() {
                    @Override public void run() {
                        if (disposed) return;
                        if (net != null) net.stop();
                        game.setScreen(new MenuScreen(game));
                        dispose();
                    }
                }, 0.3f);
            }
        });
        drawBtn.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (drawOfferSent) return;
                drawOfferSent = true;
                if (net != null) net.sendDrawOffer();
                if (networkMenuOverlay != null) {
                    networkMenuOverlay.remove();
                    networkMenuOverlay = null;
                }
                showDrawWaitingOverlay();
            }
        });
        cancelBtn.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (networkMenuOverlay != null) {
                    networkMenuOverlay.remove();
                    networkMenuOverlay = null;
                }
            }
        });

        card.add(resignBtn).width(240).height(52).padBottom(10f).row();
        card.add(drawBtn).width(240).height(52).padBottom(10f).row();
        card.add(cancelBtn).width(240).height(52);

        networkMenuOverlay.add(card);
        stage.addActor(networkMenuOverlay);
    }

    private void showDrawWaitingOverlay() {
        if (drawWaitingOverlay != null) return;
        drawWaitingOverlay = new Table();
        drawWaitingOverlay.setFillParent(true);
        drawWaitingOverlay.setBackground(dimBg);

        Table card = new Table();
        card.setBackground(cardBg);
        card.pad(24f);

        Label msg = new Label("Draw offer sent...\nWaiting for opponent response", skin);
        msg.setAlignment(Align.center);
        msg.setWrap(true);
        card.add(msg).width(380).padBottom(20f).row();

        TextButton withdrawBtn = new TextButton("Withdraw", skin);
        withdrawBtn.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (net != null) net.sendDrawResponse(false);
                drawOfferSent = false;
                if (drawWaitingOverlay != null) {
                    drawWaitingOverlay.remove();
                    drawWaitingOverlay = null;
                }
            }
        });
        card.add(withdrawBtn).width(200).height(52);

        drawWaitingOverlay.add(card);
        stage.addActor(drawWaitingOverlay);
    }

    private void showDrawOfferDialog() {
        if (drawOfferOverlay != null) return;
        drawOfferOverlay = new Table();
        drawOfferOverlay.setFillParent(true);
        drawOfferOverlay.setBackground(dimBg);

        Table card = new Table();
        card.setBackground(cardBg);
        card.pad(24f);

        Label msg = new Label("Opponent offers a draw.\nAccept?", skin);
        msg.setAlignment(Align.center);
        msg.setWrap(true);
        card.add(msg).width(380).padBottom(20f).row();

        TextButton acceptBtn = new TextButton("Accept", skin);
        TextButton declineBtn = new TextButton("Decline", skin);

        acceptBtn.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (net != null) net.sendDrawResponse(true);
                if (drawOfferOverlay != null) {
                    drawOfferOverlay.remove();
                    drawOfferOverlay = null;
                }
                showDrawResultOverlay(true);
            }
        });
        declineBtn.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (net != null) net.sendDrawResponse(false);
                if (drawOfferOverlay != null) {
                    drawOfferOverlay.remove();
                    drawOfferOverlay = null;
                }
            }
        });

        Table btnRow = new Table();
        btnRow.add(acceptBtn).width(160).height(56).pad(8);
        btnRow.add(declineBtn).width(160).height(56).pad(8);
        card.add(btnRow);

        drawOfferOverlay.add(card);
        stage.addActor(drawOfferOverlay);
    }

    private void handleDrawResponse(boolean accepted) {
        if (drawWaitingOverlay != null) {
            drawWaitingOverlay.remove();
            drawWaitingOverlay = null;
        }
        if (!accepted) {
            if (drawOfferOverlay != null) {
                drawOfferOverlay.remove();
                drawOfferOverlay = null;
            }
            drawOfferSent = false;
            return;
        }
        if (drawOfferSent) {
            drawOfferSent = false;
            showDrawResultOverlay(true);
        }
    }

    private void showDrawResultOverlay(boolean accepted) {
        if (gameOverOverlay != null) return;
        if (accepted) gameFinished = true;
        gameOverOverlay = new Table();
        gameOverOverlay.setFillParent(true);
        gameOverOverlay.setBackground(dimBg);

        Table card = new Table();
        card.setBackground(cardBg);
        card.pad(24f);

        Label msgLabel = new Label(accepted ? "DRAW AGREED" : "Draw declined", skin);
        msgLabel.setAlignment(Align.center);
        if (accepted) {
            msgLabel.setFontScale(2.0f);
            msgLabel.setColor(COLOR_STALEMATE);
        }
        card.add(msgLabel).width(380).padBottom(20f).row();

        TextButton menuBtn = new TextButton("Menu", skin);
        menuBtn.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (net != null) net.stop();
                game.setScreen(new MenuScreen(game));
                dispose();
            }
        });
        card.add(menuBtn).width(200).height(56);

        gameOverOverlay.add(card);
        stage.addActor(gameOverOverlay);
    }

    private void showResignedOverlay() {
        gameFinished = true;
        if (gameOverOverlay != null) {
            gameOverOverlay.remove();
            gameOverOverlay = null;
        }
        gameOverOverlay = new Table();
        gameOverOverlay.setFillParent(true);
        gameOverOverlay.setBackground(dimBg);

        Table card = new Table();
        card.setBackground(cardBg);
        card.pad(24f);

        Label msgLabel = new Label("Opponent resigned.\nYOU WIN!", skin);
        msgLabel.setAlignment(Align.center);
        msgLabel.setFontScale(2.0f);
        msgLabel.setColor(COLOR_GOLD);
        card.add(msgLabel).width(380).padBottom(20f).row();

        TextButton menuBtn = new TextButton("Menu", skin);
        menuBtn.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (net != null) net.stop();
                game.setScreen(new MenuScreen(game));
                dispose();
            }
        });
        card.add(menuBtn).width(200).height(56);

        gameOverOverlay.add(card);
        stage.addActor(gameOverOverlay);
    }

    private void showDisconnectOverlay() {
        if (disconnectOverlay != null || disposed) return;
        if (gameFinished || isGameOver()) {
            opponentDisconnected = true;
            if (gameOverOverlay != null) return;
            updateUI();
            return;
        }

        if (gameOverOverlay != null) { gameOverOverlay.remove(); gameOverOverlay = null; }
        if (drawOfferOverlay != null) { drawOfferOverlay.remove(); drawOfferOverlay = null; }
        if (drawWaitingOverlay != null) { drawWaitingOverlay.remove(); drawWaitingOverlay = null; }
        if (networkMenuOverlay != null) { networkMenuOverlay.remove(); networkMenuOverlay = null; }

        opponentDisconnected = true;
        disconnectOverlay = new Table();
        disconnectOverlay.setFillParent(true);
        disconnectOverlay.setBackground(dimBg);

        Table card = new Table();
        card.setBackground(cardBg);
        card.pad(24f);

        Label msg = new Label("Opponent lost connection\n(timeout).\nYOU WIN!", skin);
        msg.setAlignment(Align.center);
        msg.setWrap(true);
        msg.setFontScale(1.8f);
        msg.setColor(COLOR_GOLD);
        card.add(msg).width(380).padBottom(24f).row();

        TextButton menuBtn = new TextButton("Menu", skin);
        menuBtn.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                game.setScreen(new MenuScreen(game));
                dispose();
            }
        });
        card.add(menuBtn).width(200).height(56);

        disconnectOverlay.add(card);
        stage.addActor(disconnectOverlay);
    }

    private float cellSize() { return dynCellSize; }
    private float boardOffsetX() { return dynBoardX; }
    private float boardOffsetY() { return dynBoardY; }

    private String formatTime(float time) {
        if (time < 0) time = 0;
        int mins = (int) (time / 60);
        int secs = (int) (time % 60);
        return (mins < 10 ? "0" : "") + mins + ":" + (secs < 10 ? "0" : "") + secs;
    }

    private void setCheckLabelsVisible(boolean visible) {
        topCheckLabel.setVisible(visible);
        bottomCheckLabel.setVisible(visible);
    }

    private void updateUI() {
        if (topNameLabel == null) return;
        Board b = gameState.board;
        ChessColor t = b.currentTurn;

        if (isGameOver()) {
            if (gameOverOverlay == null) showGameOverOverlay();
        } else if (gameOverOverlay != null && !gameFinished) {
            gameOverOverlay.remove();
            gameOverOverlay = null;
        }

        String whiteName = isNetwork ? (myColor == ChessColor.WHITE ? Profile.getDisplayName() : net.getOpponentNickname()) : "White";
        String blackName = isNetwork ? (myColor == ChessColor.BLACK ? Profile.getDisplayName() : net.getOpponentNickname()) : "Black";

        String topName = flipBoard ? whiteName : blackName;
        float topTime = flipBoard ? gameState.whiteTimeLeft : gameState.blackTimeLeft;
        float bottomTime = flipBoard ? gameState.blackTimeLeft : gameState.whiteTimeLeft;

        topNameLabel.setText(topName);

        if (gameState.useTimer) {
            topTimeLabel.setText(formatTime(topTime));
            bottomTimeLabel.setText(formatTime(bottomTime));
            boolean isTopTurn = t == (flipBoard ? ChessColor.WHITE : ChessColor.BLACK);
            topTimeLabel.setColor(isTopTurn ? Color.GREEN : Color.WHITE);
            bottomTimeLabel.setColor(!isTopTurn ? Color.GREEN : Color.WHITE);
        } else {
            topTimeLabel.setText("");
            bottomTimeLabel.setText("");
            topTimeLabel.setColor(Color.WHITE);
            bottomTimeLabel.setColor(Color.WHITE);
        }

        String currentPlayerName = (t == ChessColor.WHITE) ? whiteName : blackName;
        boolean isMyTurn = !isNetwork || t == myColor;

        turnLabel.setColor(Color.WHITE);
        setCheckLabelsVisible(false);

        if (gameState.useTimer && gameState.whiteTimeLeft <= 0) {
            turnLabel.setText("Timeout! " + blackName + " wins");
            turnLabel.setColor(COLOR_TIMEOUT);
        } else if (gameState.useTimer && gameState.blackTimeLeft <= 0) {
            turnLabel.setText("Timeout! " + whiteName + " wins");
            turnLabel.setColor(COLOR_TIMEOUT);
        } else if (b.gameMode == Board.GameMode.DRAFTS) {
            ChessColor winner = b.getWinnerDrafts();
            if (winner != null) {
                turnLabel.setText((winner == ChessColor.WHITE ? whiteName : blackName) + " wins!");
                turnLabel.setColor(COLOR_GOLD);
            } else if (b.chainInProgress && (!isNetwork || t == myColor)) {
                turnLabel.setText("Continue capture!");
                turnLabel.setColor(COLOR_MANDATORY);
            } else if (hasMandatoryCapture()) {
                if (isNetwork) {
                    turnLabel.setText(isMyTurn ? "Your turn — mandatory capture!" : "Opponent's turn — capture!");
                } else {
                    turnLabel.setText(currentPlayerName + " — mandatory capture!");
                }
                turnLabel.setColor(COLOR_MANDATORY);
            } else {
                turnLabel.setText(isNetwork ? (isMyTurn ? "Your turn" : "Opponent's turn") : currentPlayerName + "'s turn");
            }
        } else if (b.isCheckmate(t)) {
            String winner = (t == ChessColor.WHITE) ? "Black" : "White";
            turnLabel.setText("CHECKMATE! " + winner + " wins");
            turnLabel.setColor(COLOR_GOLD);
        } else if (b.isStalemate(t)) {
            turnLabel.setText("STALEMATE - DRAW");
            turnLabel.setColor(COLOR_STALEMATE);
        } else if (b.isKingInCheck(t)) {
            turnLabel.setText(currentPlayerName + " — CHECK!");
            turnLabel.setColor(COLOR_ALERT_RED);
            setCheckLabelsVisible(true);
        } else {
            turnLabel.setText(isNetwork ? (isMyTurn ? "Your turn" : "Opponent's turn") : currentPlayerName + "'s turn");
        }
    }

    private void showGameOverOverlay() {
        gameFinished = true;
        gameOverOverlay = new Table();
        gameOverOverlay.setFillParent(true);
        gameOverOverlay.setBackground(dimBg);

        Table card = new Table();
        card.setBackground(cardBg);
        card.pad(24f);

        String msg = "";
        Color msgColor = Color.WHITE;
        Board b = gameState.board;

        if (gameState.useTimer && gameState.whiteTimeLeft <= 0) {
            msg = "TIMEOUT!\nBlack wins";
            msgColor = COLOR_TIMEOUT;
        } else if (gameState.useTimer && gameState.blackTimeLeft <= 0) {
            msg = "TIMEOUT!\nWhite wins";
            msgColor = COLOR_TIMEOUT;
        } else if (b.gameMode == Board.GameMode.DRAFTS) {
            ChessColor winner = b.getWinnerDrafts();
            if (winner != null) {
                msg = (winner == ChessColor.WHITE ? "White" : "Black") + " WINS!\nDrafts";
                msgColor = COLOR_GOLD;
            }
        } else {
            ChessColor t = b.currentTurn;
            if (b.isCheckmate(t)) {
                String winner = (t == ChessColor.WHITE) ? "Black" : "White";
                msg = "CHECKMATE!\n" + winner + " wins";
                msgColor = COLOR_GOLD;
            } else if (b.isStalemate(t)) {
                msg = "STALEMATE!\nDraw";
                msgColor = COLOR_STALEMATE;
            }
        }

        Label msgLabel = new Label(msg, skin);
        msgLabel.setAlignment(Align.center);
        msgLabel.setFontScale(2.0f);
        msgLabel.setColor(msgColor);
        card.add(msgLabel).width(380).padBottom(20f).row();

        rematchBtn = new TextButton("Rematch", skin);
        rematchBtn.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) { requestRematch(); }
        });
        card.add(rematchBtn).width(200).height(56).padBottom(10f).row();

        rematchStatusLabel = new Label("", skin);
        rematchStatusLabel.setAlignment(Align.center);
        card.add(rematchStatusLabel).width(380).padBottom(10f).row();
        if (opponentWantsRematch) rematchStatusLabel.setText("Opponent wants a rematch!");

        TextButton menuBtn = new TextButton("Menu", skin);
        menuBtn.addListener(new ClickListener() {
            @Override public void clicked(InputEvent event, float x, float y) {
                if (isNetwork && net != null) net.stop();
                game.setScreen(new MenuScreen(game));
                dispose();
            }
        });
        card.add(menuBtn).width(200).height(56);

        gameOverOverlay.add(card);
        stage.addActor(gameOverOverlay);
    }

    private void requestRematch() {
        if (iWantRematch) return;
        iWantRematch = true;
        if (rematchBtn != null) rematchBtn.setDisabled(true);
        if (isNetwork && net != null) {
            net.sendRematchRequest();
            if (opponentWantsRematch) {
                if (rematchStatusLabel != null) rematchStatusLabel.setText("Starting rematch...");
                if (net.isHost()) startRematch();
            } else {
                if (rematchStatusLabel != null) rematchStatusLabel.setText("Waiting for opponent...");
            }
        } else startRematch();
    }

    private void handleRematchRequested() {
        opponentWantsRematch = true;
        if (gameOverOverlay == null) return;
        if (iWantRematch) {
            if (rematchStatusLabel != null) rematchStatusLabel.setText("Starting rematch...");
            if (net != null && net.isHost()) startRematch();
        } else {
            if (rematchStatusLabel != null) rematchStatusLabel.setText("Opponent wants a rematch!");
        }
    }

    private void handleRematchStart() {
        boolean ut = gameState.useTimer;
        float init = gameState.initialTimeSeconds;
        gameState = new GameState();
        gameState.board.gameMode = currentGameMode;
        gameState.useTimer = ut;
        gameState.initialTimeSeconds = init;
        gameState.resetTimers();
        if (isNetwork && net != null) net.setGameState(gameState);
        resetGameState();
    }

    private void startRematch() {
        boolean ut = gameState.useTimer;
        float init = gameState.initialTimeSeconds;
        gameState = new GameState();
        gameState.board.gameMode = currentGameMode;
        gameState.useTimer = ut;
        gameState.initialTimeSeconds = init;
        gameState.resetTimers();
        if (isNetwork && net != null) {
            net.setGameState(gameState);
            net.sendRematchStart();
        }
        resetGameState();
    }

    private void resetGameState() {
        iWantRematch = false;
        opponentWantsRematch = false;
        gameFinished = false;
        lastMoveHistorySize = 0;
        isAnimating = false;
        currentAnimMove = null;
        selectedRow = -1;
        selectedCol = -1;
        highlightedMoves = null;
        ignoreNextClick = true;
        lastDisplayedSecond = -1;
        if (gameOverOverlay != null) { gameOverOverlay.remove(); gameOverOverlay = null; }
        updateUI();
        autoSelectMandatory();
    }

    private void afterMoveApplied() {
        Board b = gameState.board;
        if (b.gameMode == Board.GameMode.DRAFTS && b.chainInProgress) {
            selectedRow = b.chainRow;
            selectedCol = b.chainCol;
            highlightedMoves = getLegalMovesFor(selectedRow, selectedCol);
            selectedAnimTime = 0;
        } else {
            autoSelectMandatory();
        }
        updateUI();
    }

    private void onNetworkStateChanged() {
        updateUI();
        autoSelectMandatory();
    }
    private void checkRecolorNotice() {
        if (gameState.lastRecolorIndices == null || gameState.lastRecolorIndices.length == 0) return;
        if (gameState.lastRecolorIndices != lastShownRecolorIndices) {
            lastShownRecolorIndices = gameState.lastRecolorIndices;
            lastRecolorLocalTime = System.currentTimeMillis();
            recolorInfoLabel.setText("GASTER: " + gameState.lastRecolorWhiteCount + " → Black, "
                + gameState.lastRecolorBlackCount + " → White");
            recolorInfoLabel.setVisible(true);
        }
    }

    private void updateRecolorLabel() {
        if (lastRecolorLocalTime == 0) return;
        long elapsed = System.currentTimeMillis() - lastRecolorLocalTime;
        if (elapsed >= 2500) {
            recolorInfoLabel.setVisible(false);
            lastRecolorLocalTime = 0;
        }
    }

    @Override
    public void render(float delta) {
        Gdx.gl.glClearColor(0.12f, 0.12f, 0.14f, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        checkRecolorNotice();
        updateRecolorLabel();

        if (isNetwork && net != null) {
            int p = net.getPingMs();
            if (p != lastPingShown) {
                lastPingShown = p;
                pingLabel.setText("Ping: " + p + " ms");
                if (p < 50) pingLabel.setColor(Color.GREEN);
                else if (p < 150) pingLabel.setColor(Color.YELLOW);
                else pingLabel.setColor(Color.RED);
            }
        } else if (pingLabel != null && pingLabel.getText().length() > 0) {
            pingLabel.setText("");
        }

        if (!isGameOver() && confirmationOverlay == null && disconnectOverlay == null && gameOverOverlay == null) {
            if (gameState.useTimer) {
                if (gameState.board.currentTurn == ChessColor.WHITE) {
                    gameState.whiteTimeLeft -= delta;
                    if (gameState.whiteTimeLeft < 0) gameState.whiteTimeLeft = 0;
                } else {
                    gameState.blackTimeLeft -= delta;
                    if (gameState.blackTimeLeft < 0) gameState.blackTimeLeft = 0;
                }
                int currentSec = (int) (gameState.board.currentTurn == ChessColor.WHITE ? gameState.whiteTimeLeft : gameState.blackTimeLeft);
                if (currentSec != lastDisplayedSecond) {
                    lastDisplayedSecond = currentSec;
                    updateUI();
                }
            }
        }

        if (isGameOver() && gameOverOverlay == null && confirmationOverlay == null && disconnectOverlay == null) {
            updateUI();
        }

        if (Gdx.input.justTouched()) {
            if (ignoreNextClick) {
                ignoreNextClick = false;
            } else if (confirmationOverlay == null && disconnectOverlay == null && gameOverOverlay == null
                && networkMenuOverlay == null && drawOfferOverlay == null && drawWaitingOverlay == null) {
                tmpVec.set(Gdx.input.getX(), Gdx.input.getY());
                stage.screenToStageCoordinates(tmpVec);
                handleClick(tmpVec.x, tmpVec.y);
            }
        }

        if (gameState.moveHistory.size != lastMoveHistorySize) {
            lastMoveHistorySize = gameState.moveHistory.size;
            if (lastMoveHistorySize > 0) {
                currentAnimMove = gameState.moveHistory.peek();
                isAnimating = true;
                animTime = 0;
            }
        }

        if (isAnimating) {
            animTime += delta;
            if (animTime >= ANIM_DURATION) { isAnimating = false; currentAnimMove = null; }
        }

        if (selectedRow != -1 && selectedCol != -1 && !isAnimating) selectedAnimTime += delta;
        else selectedAnimTime = 0;

        shapeRenderer.setProjectionMatrix(stage.getCamera().combined);
        drawBoard();

        batch.setProjectionMatrix(stage.getCamera().combined);
        batch.begin();
        drawPiecesWithTextures();
        drawCapturedPieces();
        batch.end();

        stage.act(delta);
        stage.draw();
    }

    private void handleClick(float x, float y) {
        if (opponentDisconnected || isAnimating || isGameOver()) return;
        Board board = gameState.board;
        if (isNetwork && board.currentTurn != myColor) return;

        float cell = cellSize();
        float ox = boardOffsetX();
        float oy = boardOffsetY();

        int sCol = (int) ((x - ox) / cell);
        int r = (int) ((y - oy) / cell);
        if (sCol < 0 || sCol >= 8 || r < 0 || r >= 8) return;

        int col = toGameCol(sCol);
        int row = toGameRow(r);

        Piece clicked = board.getPiece(row, col);

        if (selectedRow != -1 && selectedCol != -1) {
            Move move = findMove(selectedRow, selectedCol, row, col);
            if (move != null) {
                if (isNetwork) {
                    if (net.isHost()) {
                        gameState.makeMove(move);
                        gameState.processPostMove();
                        afterMoveApplied();
                        net.notifyHostMove(move);
                    } else {
                        net.sendMove(move.fromRow, move.fromCol, move.toRow, move.toCol);
                        selectedRow = -1; selectedCol = -1; highlightedMoves = null;
                    }
                } else {
                    gameState.makeMove(move);
                    gameState.processPostMove();
                    afterMoveApplied();
                }
                return;
            } else {
                if (clicked != null && clicked.color == board.currentTurn) {
                    Array<Move> newMoves = getLegalMovesFor(row, col);
                    if (board.gameMode == Board.GameMode.DRAFTS && newMoves.size == 0 && hasMandatoryCapture()) {
                        autoSelectMandatory();
                        return;
                    }
                    selectedRow = row; selectedCol = col;
                    highlightedMoves = newMoves;
                    selectedAnimTime = 0;
                } else {
                    selectedRow = -1; selectedCol = -1; highlightedMoves = null;
                }
                return;
            }
        }

        if (clicked != null && clicked.color == board.currentTurn) {
            Array<Move> newMoves = getLegalMovesFor(row, col);
            if (board.gameMode == Board.GameMode.DRAFTS && newMoves.size == 0 && hasMandatoryCapture()) {
                autoSelectMandatory();
                return;
            }
            selectedRow = row; selectedCol = col;
            highlightedMoves = newMoves;
            selectedAnimTime = 0;
        }
    }

    private Array<Move> getLegalMovesFor(int row, int col) {
        Board board = gameState.board;
        Array<Move> allLegal = board.getLegalMoves(board.currentTurn);
        Array<Move> result = new Array<>();
        for (Move m : allLegal) {
            if (m.fromRow == row && m.fromCol == col) result.add(m);
        }
        return result;
    }

    private Move findMove(int fromRow, int fromCol, int toRow, int toCol) {
        if (highlightedMoves == null) return null;
        for (Move m : highlightedMoves) {
            if (m.toRow == toRow && m.toCol == toCol) return m;
        }
        return null;
    }

    private void drawBoard() {
        float cell = cellSize();
        float ox = boardOffsetX();
        float oy = boardOffsetY();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        for (int sr = 0; sr < 8; sr++) {
            for (int sc = 0; sc < 8; sc++) {
                int gameRow = toGameRow(sr);
                int gameCol = toGameCol(sc);
                float x = ox + sc * cell;
                float y = oy + sr * cell;
                shapeRenderer.setColor(((gameRow + gameCol) % 2 == 0) ? COLOR_LIGHT : COLOR_DARK);
                shapeRenderer.rect(x, y, cell, cell);
            }
        }

        if (!gameState.moveHistory.isEmpty()) {
            Move lastMove = gameState.moveHistory.peek();
            int fRow = toScreenRow(lastMove.fromRow);
            int fCol = toScreenCol(lastMove.fromCol);
            shapeRenderer.setColor(COLOR_LAST_MOVE);
            shapeRenderer.rect(ox + fCol * cell, oy + fRow * cell, cell, cell);

            int tRow = toScreenRow(lastMove.toRow);
            int tCol = toScreenCol(lastMove.toCol);
            shapeRenderer.rect(ox + tCol * cell, oy + tRow * cell, cell, cell);
        }

        if (gameState.board.gameMode == Board.GameMode.DRAFTS && !isGameOver()
            && (!isNetwork || gameState.board.currentTurn == myColor)) {
            Array<Move> legal = gameState.board.getLegalMoves(gameState.board.currentTurn);
            boolean hasCapture = false;
            for (Move m : legal) {
                if (m.captured != null) { hasCapture = true; break; }
            }
            if (hasCapture) {
                for (Move m : legal) {
                    if (m.captured != null) {
                        int fr = toScreenRow(m.fromRow);
                        int fc = toScreenCol(m.fromCol);
                        int tr = toScreenRow(m.toRow);
                        int tc = toScreenCol(m.toCol);

                        shapeRenderer.setColor(COLOR_MANDATORY);
                        float t = 3f;
                        float fx = ox + fc * cell;
                        float fy = oy + fr * cell;
                        shapeRenderer.rect(fx, fy, cell, t);
                        shapeRenderer.rect(fx, fy + cell - t, cell, t);
                        shapeRenderer.rect(fx, fy, t, cell);
                        shapeRenderer.rect(fx + cell - t, fy, t, cell);

                        shapeRenderer.circle(ox + tc * cell + cell / 2f, oy + tr * cell + cell / 2f, cell / 3f, 20);
                    }
                }
            }
        }

        if (selectedRow != -1 && selectedCol != -1) {
            int sr = toScreenRow(selectedRow);
            int sc = toScreenCol(selectedCol);
            shapeRenderer.setColor(COLOR_SELECTED);
            shapeRenderer.rect(ox + sc * cell, oy + sr * cell, cell, cell);
        }

        if (highlightedMoves != null) {
            for (Move m : highlightedMoves) {
                int sr = toScreenRow(m.toRow);
                int sc = toScreenCol(m.toCol);
                shapeRenderer.setColor(COLOR_HIGHLIGHT);
                shapeRenderer.circle(ox + sc * cell + cell / 2f, oy + sr * cell + cell / 2f, cell / 4f, 16);
            }
        }

        // GASTER: рамки на перекрашенных клетках
        if (lastRecolorLocalTime > 0 && gameState.lastRecolorIndices != null) {
            long elapsed = System.currentTimeMillis() - lastRecolorLocalTime;
            if (elapsed < 5000) {
                float alpha = 1f - (elapsed / 2500f);
                shapeRenderer.setColor(0.85f, 0.4f, 1f, alpha * 0.8f);
                float t = 4f;
                for (int idx : gameState.lastRecolorIndices) {
                    int gr = idx / Board.SIZE;
                    int gc = idx % Board.SIZE;
                    int sr = toScreenRow(gr);
                    int sc = toScreenCol(gc);
                    float fx = ox + sc * cell;
                    float fy = oy + sr * cell;
                    shapeRenderer.rect(fx, fy, cell, t);
                    shapeRenderer.rect(fx, fy + cell - t, cell, t);
                    shapeRenderer.rect(fx, fy, t, cell);
                    shapeRenderer.rect(fx + cell - t, fy, t, cell);
                }
            }
        }

        shapeRenderer.end();
    }

    private void drawPiecesWithTextures() {
        float cell = cellSize();
        float ox = boardOffsetX();
        float oy = boardOffsetY();

        if (isAnimating && currentAnimMove != null && currentAnimMove.captured != null) {
            int capR = currentAnimMove.isEnPassant ? currentAnimMove.fromRow : currentAnimMove.toRow;
            int capC = currentAnimMove.toCol;
            float progress = animTime / ANIM_DURATION;
            int sr = toScreenRow(capR);
            int sc = toScreenCol(capC);
            drawPieceAtFloat(sr, sc, currentAnimMove.captured, 1f - progress, cell, ox, oy, false);
        }

        Board board = gameState.board;
        for (int gameRow = 0; gameRow < 8; gameRow++) {
            for (int gameCol = 0; gameCol < 8; gameCol++) {
                if (isAnimating && currentAnimMove != null && gameRow == currentAnimMove.toRow && gameCol == currentAnimMove.toCol) continue;
                if (isAnimating && currentAnimMove != null && currentAnimMove.captured != null) {
                    int capR = currentAnimMove.isEnPassant ? currentAnimMove.fromRow : currentAnimMove.toRow;
                    int capC = currentAnimMove.toCol;
                    if (gameRow == capR && gameCol == capC) continue;
                }
                Piece piece = board.getPiece(gameRow, gameCol);
                if (piece != null) {
                    int sr = toScreenRow(gameRow);
                    int sc = toScreenCol(gameCol);
                    boolean isSel = (gameRow == selectedRow && gameCol == selectedCol);
                    drawPieceAtFloat(sr, sc, piece, 1f, cell, ox, oy, isSel);
                }
            }
        }

        if (isAnimating && currentAnimMove != null) {
            Piece movingPiece = gameState.board.getPiece(currentAnimMove.toRow, currentAnimMove.toCol);
            if (movingPiece != null) {
                float progress = Math.min(1f, animTime / ANIM_DURATION);
                float eased = Interpolation.pow2Out.apply(progress);
                float curGameRow = currentAnimMove.fromRow + (currentAnimMove.toRow - currentAnimMove.fromRow) * eased;
                float curGameCol = currentAnimMove.fromCol + (currentAnimMove.toCol - currentAnimMove.fromCol) * eased;
                float sr = flipBoard ? curGameRow : 7 - curGameRow;
                float sc = flipBoard ? 7 - curGameCol : curGameCol;
                drawPieceAtFloat(sr, sc, movingPiece, 1f, cell, ox, oy, false);
            }
        }
    }

    private void drawPieceAtFloat(float screenRow, float screenCol, Piece piece, float alpha, float cell, float ox, float oy, boolean isSelected) {
        BitmapFont currentFont;
        GlyphLayout layout;
        int idx = piece.type.ordinal();

        if (piece.color == ChessColor.WHITE) {
            currentFont = isSelected ? Fonts.getWhitePieceFontSelected() : Fonts.getWhitePieceFont();
            layout = isSelected ? whiteSelLayouts[idx] : whiteLayouts[idx];
        } else {
            currentFont = isSelected ? Fonts.getBlackPieceFontSelected() : Fonts.getBlackPieceFont();
            layout = isSelected ? blackSelLayouts[idx] : blackLayouts[idx];
        }

        float yOffset = 0f;
        if (isSelected) {
            float progress = Math.min(1f, selectedAnimTime * 6f);
            float ease = Interpolation.pow2Out.apply(progress);
            yOffset = cell * 0.15f * ease;
        }

        float x = ox + screenCol * cell + (cell - layout.width) / 2f;
        float y = oy + screenRow * cell + (cell + layout.height) / 2f + yOffset;

        Color fontColor = currentFont.getColor();
        currentFont.setColor(fontColor.r, fontColor.g, fontColor.b, alpha);

        boolean shouldRotate = !isNetwork && piece.color == ChessColor.BLACK;
        if (shouldRotate) {
            float centerX = ox + screenCol * cell + cell / 2f;
            float centerY = oy + screenRow * cell + cell / 2f + yOffset;
            Matrix4 oldTransform = batch.getTransformMatrix().cpy();
            Matrix4 transform = new Matrix4();
            transform.translate(centerX, centerY, 0);
            transform.rotate(0, 0, 1, 180);
            transform.translate(-centerX, -centerY, 0);
            batch.setTransformMatrix(transform);
            currentFont.draw(batch, layout, x, y);
            batch.setTransformMatrix(oldTransform);
        } else {
            currentFont.draw(batch, layout, x, y);
        }
        currentFont.setColor(fontColor.r, fontColor.g, fontColor.b, 1f);
    }

    private void drawCapturedPieces() {
        float boardTopY = boardOffsetY() + 8f * cellSize();
        float boardBottomY = boardOffsetY();

        ChessColor topCapturedColor = flipBoard ? ChessColor.BLACK : ChessColor.WHITE;
        drawSideCaptured(topCapturedColor, boardTopY + 6f, true);

        ChessColor bottomCapturedColor = flipBoard ? ChessColor.WHITE : ChessColor.BLACK;
        drawSideCaptured(bottomCapturedColor, boardBottomY - 34f, false);
    }

    private void drawSideCaptured(ChessColor colorOfCaptured, float baseY, boolean isTop) {
        int[] counts = new int[6];
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                Piece p = gameState.board.getPiece(r, c);
                if (p != null && p.color == colorOfCaptured) counts[p.type.ordinal()]++;
            }
        }

        int[] max = {1, 1, 2, 2, 2, 8};
        PieceType[] types = {PieceType.PAWN, PieceType.KNIGHT, PieceType.BISHOP, PieceType.ROOK, PieceType.QUEEN};

        Array<PieceType> missingList = new Array<>();
        for (PieceType type : types) {
            int missing = max[type.ordinal()] - counts[type.ordinal()];
            for (int i = 0; i < missing; i++) missingList.add(type);
        }
        if (missingList.size == 0) return;

        float spacing = 24f;
        float totalW = missingList.size * spacing;
        float worldW = stage.getViewport().getWorldWidth();
        float startX = (worldW - totalW) / 2f;

        BitmapFont smallFont = (colorOfCaptured == ChessColor.WHITE) ? Fonts.getWhitePieceFontSmall() : Fonts.getBlackPieceFontSmall();

        for (int i = 0; i < missingList.size; i++) {
            PieceType type = missingList.get(i);
            String symbol = getUnicodeSymbol(type, colorOfCaptured);
            smallLayout.setText(smallFont, symbol);
            float x = startX + i * spacing + (spacing - smallLayout.width) / 2f;
            float drawY = baseY + 24f;

            boolean rotate = !isNetwork && isTop;
            if (rotate) {
                float cx = x + smallLayout.width / 2f;
                float cy = drawY - smallLayout.height / 2f;
                Matrix4 old = batch.getTransformMatrix().cpy();
                Matrix4 tr = new Matrix4();
                tr.translate(cx, cy, 0);
                tr.rotate(0, 0, 1, 180);
                tr.translate(-cx, -cy, 0);
                batch.setTransformMatrix(tr);
                smallFont.draw(batch, smallLayout, x, drawY);
                batch.setTransformMatrix(old);
            } else {
                smallFont.draw(batch, smallLayout, x, drawY);
            }
        }
    }

    private String getUnicodeSymbol(PieceType type, ChessColor color) {
        switch (type) {
            case KING: return "♚";
            case QUEEN: return "♛";
            case ROOK: return "♜";
            case BISHOP: return "♝";
            case KNIGHT: return "♞";
            case PAWN: return "♟";
        }
        return "";
    }

    @Override public void show() {}
    @Override public void resize(int width, int height) {
        stage.getViewport().update(width, height, true);
        updateLayout();
    }
    @Override public void pause() {}
    @Override public void resume() {}
    @Override public void hide() {}

    @Override
    public void dispose() {
        if (disposed) return;
        disposed = true;
        if (isNetwork && net != null) {
            net.setListener(null);
            net.stop();
        }
        if (shapeRenderer != null) shapeRenderer.dispose();
        if (batch != null) batch.dispose();
        if (stage != null) stage.dispose();
        if (skin != null) skin.dispose();
        if (whiteTex != null) whiteTex.dispose();
    }
}
