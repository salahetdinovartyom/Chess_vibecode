package com.chess.network;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Timer;
import com.esotericsoftware.kryonet.Client;
import com.esotericsoftware.kryonet.Connection;
import com.esotericsoftware.kryonet.Server;
import com.chess.model.Board;
import com.chess.model.ChessColor;
import com.chess.model.GameState;
import com.chess.model.Move;
import com.chess.model.Piece;

public class NetworkManager {
    public static final int TCP_PORT = 54555;
    public static final int UDP_PORT = 54777;

    public static final int LEAVE_RESIGN = 0;
    public static final int LEAVE_DRAW_OFFER = 1;

    public static class JoinRequest { public String nickname; }
    public static class JoinAccepted {
        public boolean isWhite;
        public String opponentNickname;
        public Board.GameMode gameMode;
        public boolean useTimer;
        public float initialTimeSeconds;
    }
    public static class MoveRequest { public int fromRow, fromCol, toRow, toCol; }
    public static class StateSync {
        public Board board;
        public Move lastMove;
        public float whiteTimeLeft;
        public float blackTimeLeft;
        public int[] recolorIndices;
        public int recolorWhiteCount;
        public int recolorBlackCount;
    }
    public static class MoveRejected { public String reason; }
    public static class RematchRequest {}
    public static class RematchStart {}

    public static class PingPacket {
        public long ts;
        public PingPacket() {}
        public PingPacket(long ts) { this.ts = ts; }
    }
    public static class PongPacket {
        public long ts;
        public PongPacket() {}
        public PongPacket(long ts) { this.ts = ts; }
    }

    public static class LeaveRequest { public int type; }
    public static class LeaveResponse { public boolean accepted; }

    public interface NetListener {
        void onConnected(boolean isWhite);
        void onGameStateChanged();
        void onError(String msg);
        void onDisconnected();
        void onRematchRequested();
        void onRematchStart();
        default void onResigned() {}
        default void onDrawOffered() {}
        default void onDrawResponse(boolean accepted) {}
    }

    private NetListener listener;
    private Server server;
    private Client client;
    private GameState gameState;
    private boolean isHost = false;
    private boolean isWhite = false;
    private volatile int pingMs = 0;
    private Timer.Task pingTask;

    private String myNickname;
    private String opponentNickname = "Opponent";

    public void setListener(NetListener l) { this.listener = l; }
    public void setNickname(String name) { this.myNickname = name; }
    public void setGameState(GameState gameState) { this.gameState = gameState; }

    public boolean isHost() { return isHost; }
    public boolean isWhite() { return isWhite; }
    public String getOpponentNickname() { return opponentNickname; }
    public int getPingMs() { return pingMs; }

    private void post(Runnable r) { Gdx.app.postRunnable(r); }
    private void error(String msg) {
        Gdx.app.error("NET", msg);
        if (listener != null) post(() -> listener.onError(msg));
    }

    private void startPingTask() {
        if (pingTask != null) pingTask.cancel();
        pingTask = new Timer.Task() {
            @Override public void run() {
                try {
                    if (server != null) server.sendToAllTCP(new PingPacket(System.currentTimeMillis()));
                    else if (client != null) client.sendTCP(new PingPacket(System.currentTimeMillis()));
                } catch (Exception ignored) {}
            }
        };
        Timer.schedule(pingTask, 1f, 2f);
    }

    private void cancelPingTask() {
        if (pingTask != null) { pingTask.cancel(); pingTask = null; }
    }

    private void onPacketReceived(Connection connection, Object object) {
        if (object instanceof PingPacket) {
            PongPacket pong = new PongPacket();
            pong.ts = ((PingPacket) object).ts;
            connection.sendTCP(pong);
        } else if (object instanceof PongPacket) {
            long rtt = System.currentTimeMillis() - ((PongPacket) object).ts;
            pingMs = (int) rtt;
        } else if (object instanceof LeaveRequest) {
            LeaveRequest req = (LeaveRequest) object;
            if (req.type == LEAVE_RESIGN) {
                post(() -> { if (listener != null) listener.onResigned(); });
            } else if (req.type == LEAVE_DRAW_OFFER) {
                post(() -> { if (listener != null) listener.onDrawOffered(); });
            }
        } else if (object instanceof LeaveResponse) {
            LeaveResponse resp = (LeaveResponse) object;
            post(() -> { if (listener != null) listener.onDrawResponse(resp.accepted); });
        }
    }

    public void startServer(GameState state) {
        this.gameState = state;
        this.isHost = true;
        this.isWhite = true;

        new Thread(() -> {
            try {
                server = new Server();
                register(server.getKryo());
                server.start();
                server.bind(TCP_PORT, UDP_PORT);

                server.addListener(new com.esotericsoftware.kryonet.Listener() {
                    @Override
                    public void received(Connection connection, Object object) {
                        if (object instanceof JoinRequest) {
                            JoinRequest req = (JoinRequest) object;
                            opponentNickname = req.nickname;
                            JoinAccepted acc = new JoinAccepted();
                            acc.isWhite = false;
                            acc.opponentNickname = myNickname;
                            acc.gameMode = gameState.board.gameMode;
                            acc.useTimer = gameState.useTimer;
                            acc.initialTimeSeconds = gameState.initialTimeSeconds;
                            connection.sendTCP(acc);
                            post(() -> { if (listener != null) listener.onConnected(true); });
                        } else if (object instanceof MoveRequest) {
                            handleClientMove((MoveRequest) object, connection);
                        } else if (object instanceof RematchRequest) {
                            post(() -> { if (listener != null) listener.onRematchRequested(); });
                        } else {
                            onPacketReceived(connection, object);
                        }
                    }

                    @Override
                    public void disconnected(Connection connection) {
                        post(() -> { if (listener != null) listener.onDisconnected(); });
                    }
                });
                startPingTask();
            } catch (Exception e) {
                error("Server error: " + e.getMessage());
            }
        }).start();
    }

    private void handleClientMove(MoveRequest req, Connection connection) {
        Board board = gameState.board;
        if (board.currentTurn != ChessColor.BLACK) {
            MoveRejected rej = new MoveRejected();
            rej.reason = "Not your turn";
            connection.sendTCP(rej);
            return;
        }
        Array<Move> legal = board.getLegalMoves(ChessColor.BLACK);
        Move found = null;
        for (Move m : legal) {
            if (m.fromRow == req.fromRow && m.fromCol == req.fromCol
                && m.toRow == req.toRow && m.toCol == req.toCol) { found = m; break; }
        }
        if (found == null) {
            MoveRejected rej = new MoveRejected();
            rej.reason = "Illegal move";
            connection.sendTCP(rej);
            return;
        }
        gameState.makeMove(found);
        gameState.processPostMove();

        StateSync sync = new StateSync();
        sync.board = gameState.board.clone();
        sync.lastMove = found;
        sync.whiteTimeLeft = gameState.whiteTimeLeft;
        sync.blackTimeLeft = gameState.blackTimeLeft;
        if (gameState.recolorHappenedThisTurn) {
            sync.recolorIndices = gameState.lastRecolorIndices;
            sync.recolorWhiteCount = gameState.lastRecolorWhiteCount;
            sync.recolorBlackCount = gameState.lastRecolorBlackCount;
        }
        connection.sendTCP(sync);

        post(() -> { if (listener != null) listener.onGameStateChanged(); });
    }

    public void notifyHostMove(Move move) {
        if (server == null) return;
        StateSync sync = new StateSync();
        sync.board = gameState.board.clone();
        sync.lastMove = move;
        sync.whiteTimeLeft = gameState.whiteTimeLeft;
        sync.blackTimeLeft = gameState.blackTimeLeft;
        if (gameState.recolorHappenedThisTurn) {
            sync.recolorIndices = gameState.lastRecolorIndices;
            sync.recolorWhiteCount = gameState.lastRecolorWhiteCount;
            sync.recolorBlackCount = gameState.lastRecolorBlackCount;
        }
        server.sendToAllTCP(sync);
    }

    public void connectClient(String ip, GameState state) {
        this.gameState = state;
        this.isHost = false;

        new Thread(() -> {
            try {
                client = new Client();
                register(client.getKryo());
                client.start();
                client.connect(5000, ip, TCP_PORT, UDP_PORT);

                client.addListener(new com.esotericsoftware.kryonet.Listener() {
                    @Override
                    public void disconnected(Connection connection) {
                        post(() -> { if (listener != null) listener.onDisconnected(); });
                    }

                    @Override
                    public void received(Connection connection, Object object) {
                        if (object instanceof JoinAccepted) {
                            JoinAccepted acc = (JoinAccepted) object;
                            isWhite = acc.isWhite;
                            opponentNickname = acc.opponentNickname;
                            if (acc.gameMode != null) gameState.board.gameMode = acc.gameMode;
                            gameState.useTimer = acc.useTimer;
                            gameState.initialTimeSeconds = acc.initialTimeSeconds;
                            gameState.resetTimers();
                            post(() -> { if (listener != null) listener.onConnected(isWhite); });
                        } else if (object instanceof StateSync) {
                            applyStateSync((StateSync) object);
                        } else if (object instanceof MoveRejected) {
                            MoveRejected rej = (MoveRejected) object;
                            error("Move rejected: " + rej.reason);
                        } else if (object instanceof RematchRequest) {
                            post(() -> { if (listener != null) listener.onRematchRequested(); });
                        } else if (object instanceof RematchStart) {
                            post(() -> { if (listener != null) listener.onRematchStart(); });
                        } else {
                            onPacketReceived(connection, object);
                        }
                    }
                });
                startPingTask();
                JoinRequest req = new JoinRequest();
                req.nickname = myNickname;
                client.sendTCP(req);
            } catch (Exception e) {
                error("Client error: " + e.getMessage());
            }
        }).start();
    }

    private void applyStateSync(StateSync sync) {
        gameState.board = sync.board;
        gameState.whiteTimeLeft = sync.whiteTimeLeft;
        gameState.blackTimeLeft = sync.blackTimeLeft;
        if (sync.recolorIndices != null) {
            gameState.lastRecolorIndices = sync.recolorIndices;
            gameState.lastRecolorWhiteCount = sync.recolorWhiteCount;
            gameState.lastRecolorBlackCount = sync.recolorBlackCount;
        }
        if (sync.lastMove != null) gameState.moveHistory.add(sync.lastMove);
        post(() -> { if (listener != null) listener.onGameStateChanged(); });
    }

    public void sendMove(int fromRow, int fromCol, int toRow, int toCol) {
        if (client == null) return;
        MoveRequest req = new MoveRequest();
        req.fromRow = fromRow; req.fromCol = fromCol;
        req.toRow = toRow; req.toCol = toCol;
        client.sendTCP(req);
    }

    public void sendRematchRequest() {
        if (isHost && server != null) server.sendToAllTCP(new RematchRequest());
        else if (!isHost && client != null) client.sendTCP(new RematchRequest());
    }

    public void sendRematchStart() {
        if (isHost && server != null) server.sendToAllTCP(new RematchStart());
    }

    public void sendResign() {
        LeaveRequest req = new LeaveRequest();
        req.type = LEAVE_RESIGN;
        if (isHost && server != null) server.sendToAllTCP(req);
        else if (!isHost && client != null) client.sendTCP(req);
    }

    public void sendDrawOffer() {
        LeaveRequest req = new LeaveRequest();
        req.type = LEAVE_DRAW_OFFER;
        if (isHost && server != null) server.sendToAllTCP(req);
        else if (!isHost && client != null) client.sendTCP(req);
    }

    public void sendDrawResponse(boolean accepted) {
        LeaveResponse resp = new LeaveResponse();
        resp.accepted = accepted;
        if (isHost && server != null) server.sendToAllTCP(resp);
        else if (!isHost && client != null) client.sendTCP(resp);
    }

    public void stop() {
        cancelPingTask();
        try { if (client != null) { client.stop(); client = null; } } catch (Exception ignored) {}
        try { if (server != null) { server.stop(); server = null; } } catch (Exception ignored) {}
    }

    private void register(com.esotericsoftware.kryo.Kryo kryo) {
        kryo.register(JoinRequest.class);
        kryo.register(JoinAccepted.class);
        kryo.register(MoveRequest.class);
        kryo.register(StateSync.class);
        kryo.register(MoveRejected.class);
        kryo.register(RematchRequest.class);
        kryo.register(RematchStart.class);
        kryo.register(PingPacket.class);
        kryo.register(PongPacket.class);
        kryo.register(LeaveRequest.class);
        kryo.register(LeaveResponse.class);

        kryo.register(Board.class);
        kryo.register(Board.GameMode.class);
        kryo.register(Piece.class);
        kryo.register(Move.class);
        kryo.register(ChessColor.class);
        kryo.register(com.chess.model.PieceType.class);
        kryo.register(Piece[].class);
        kryo.register(Piece[][].class);
        kryo.register(int[].class);
    }
}
