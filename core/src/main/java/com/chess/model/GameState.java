package com.chess.model;

import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.IntArray;

public class GameState {
    public Board board;
    public Array<Move> moveHistory;

    public boolean useTimer = true;
    public float initialTimeSeconds = 300f;
    public float whiteTimeLeft = 300f;
    public float blackTimeLeft = 300f;

    // GASTER
    public int movesSinceRecolor = 0;
    public int recolorInterval = 4;

    // Индикация перекраски
    public int[] lastRecolorIndices = null;
    public int lastRecolorWhiteCount = 0;
    public int lastRecolorBlackCount = 0;
    public boolean recolorHappenedThisTurn = false;

    public GameState() {
        board = new Board();
        moveHistory = new Array<>();
    }

    public void makeMove(Move move) {
        board.executeMove(move);
        moveHistory.add(move);
    }

    public void resetTimers() {
        whiteTimeLeft = initialTimeSeconds;
        blackTimeLeft = initialTimeSeconds;
    }

    public void processPostMove() {
        recolorHappenedThisTurn = false;
        if (board.gameMode != Board.GameMode.GASTER) return;
        movesSinceRecolor++;
        if (movesSinceRecolor < recolorInterval) return;
        movesSinceRecolor = 0;
        applyRecolor();
        recolorHappenedThisTurn = true;
    }

    private void applyRecolor() {
        IntArray whiteIdx = new IntArray();
        IntArray blackIdx = new IntArray();
        for (int r = 0; r < Board.SIZE; r++) {
            for (int c = 0; c < Board.SIZE; c++) {
                Piece p = board.getPiece(r, c);
                if (p == null || p.type == PieceType.KING) continue;
                int idx = r * Board.SIZE + c;
                if (p.color == ChessColor.WHITE) whiteIdx.add(idx);
                else blackIdx.add(idx);
            }
        }
        int A = pickCount(whiteIdx.size);
        int B = pickCount(blackIdx.size);

        shuffle(whiteIdx);
        shuffle(blackIdx);

        IntArray toBlack = new IntArray();
        IntArray toWhite = new IntArray();

        for (int i = 0; i < A; i++) {
            int idx = whiteIdx.get(i);
            Piece p = board.getPiece(idx / Board.SIZE, idx % Board.SIZE);
            if (p != null) { p.color = ChessColor.BLACK; toBlack.add(idx); }
        }
        for (int i = 0; i < B; i++) {
            int idx = blackIdx.get(i);
            Piece p = board.getPiece(idx / Board.SIZE, idx % Board.SIZE);
            if (p != null) { p.color = ChessColor.WHITE; toWhite.add(idx); }
        }

        int[] combined = new int[toBlack.size + toWhite.size];
        for (int i = 0; i < toBlack.size; i++) combined[i] = toBlack.get(i);
        for (int i = 0; i < toWhite.size; i++) combined[toBlack.size + i] = toWhite.get(i);

        lastRecolorIndices = combined;
        lastRecolorWhiteCount = toBlack.size;
        lastRecolorBlackCount = toWhite.size;
    }

    private int pickCount(int max) {
        if (max <= 0) return 0;
        int k = 1;
        while (k < max && Math.random() < 0.5) k++;
        return k;
    }

    private void shuffle(IntArray arr) {
        for (int i = arr.size - 1; i > 0; i--) {
            int j = (int) (Math.random() * (i + 1));
            int tmp = arr.get(i);
            arr.set(i, arr.get(j));
            arr.set(j, tmp);
        }
    }
}
