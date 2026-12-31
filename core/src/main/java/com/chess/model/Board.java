package com.chess.model;

import com.badlogic.gdx.utils.Array;

public class Board {
    public static final int SIZE = 8;
    // стало:
    public enum GameMode { STANDARD, DRAFTS, GASTER }

    public Piece[][] board;
    public ChessColor currentTurn;
    public boolean whiteCanCastleKingSide;
    public boolean whiteCanCastleQueenSide;
    public boolean blackCanCastleKingSide;
    public boolean blackCanCastleQueenSide;
    public Move enPassantTarget;
    public int halfMoveClock;
    public int fullMoveNumber;

    public GameMode gameMode = GameMode.STANDARD;

    public boolean chainInProgress = false;
    // Максимум взятий за один ход (для баланса ферзя в Drafts)
    private static final int MAX_CHAIN_LENGTH = 3;
    public int chainLength = 0;
    public int chainRow = -1, chainCol = -1;

    public Board() {
        board = new Piece[SIZE][SIZE];
        currentTurn = ChessColor.WHITE;
        whiteCanCastleKingSide = true;
        whiteCanCastleQueenSide = true;
        blackCanCastleKingSide = true;
        blackCanCastleQueenSide = true;
        enPassantTarget = null;
        halfMoveClock = 0;
        fullMoveNumber = 1;
        initBoard();
    }

    private void initBoard() {
        board[0][0] = new Piece(PieceType.ROOK, ChessColor.BLACK);
        board[0][1] = new Piece(PieceType.KNIGHT, ChessColor.BLACK);
        board[0][2] = new Piece(PieceType.BISHOP, ChessColor.BLACK);
        board[0][3] = new Piece(PieceType.QUEEN, ChessColor.BLACK);
        board[0][4] = new Piece(PieceType.KING, ChessColor.BLACK);
        board[0][5] = new Piece(PieceType.BISHOP, ChessColor.BLACK);
        board[0][6] = new Piece(PieceType.KNIGHT, ChessColor.BLACK);
        board[0][7] = new Piece(PieceType.ROOK, ChessColor.BLACK);
        for (int i = 0; i < SIZE; i++) board[1][i] = new Piece(PieceType.PAWN, ChessColor.BLACK);

        board[7][0] = new Piece(PieceType.ROOK, ChessColor.WHITE);
        board[7][1] = new Piece(PieceType.KNIGHT, ChessColor.WHITE);
        board[7][2] = new Piece(PieceType.BISHOP, ChessColor.WHITE);
        board[7][3] = new Piece(PieceType.QUEEN, ChessColor.WHITE);
        board[7][4] = new Piece(PieceType.KING, ChessColor.WHITE);
        board[7][5] = new Piece(PieceType.BISHOP, ChessColor.WHITE);
        board[7][6] = new Piece(PieceType.KNIGHT, ChessColor.WHITE);
        board[7][7] = new Piece(PieceType.ROOK, ChessColor.WHITE);
        for (int i = 0; i < SIZE; i++) board[6][i] = new Piece(PieceType.PAWN, ChessColor.WHITE);
    }

    public Piece getPiece(int row, int col) { return board[row][col]; }
    public ChessColor getCurrentTurn() { return currentTurn; }

    public Array<Move> getLegalMoves(ChessColor color) {
        if (gameMode == GameMode.DRAFTS) return getLegalMovesDrafts(color);

        Array<Move> legalMoves = new Array<>();
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                Piece p = board[r][c];
                if (p != null && p.color == color) {
                    Array<Move> moves = getPseudoLegalMoves(r, c);
                    for (Move m : moves) {
                        if (!wouldBeInCheck(m, color)) legalMoves.add(m);
                    }
                }
            }
        }
        return legalMoves;
    }

    private Array<Move> getLegalMovesDrafts(ChessColor color) {
        if (chainInProgress && chainRow >= 0 && chainCol >= 0) {
            Array<Move> result = new Array<>();
            Array<Move> moves = getPseudoLegalMoves(chainRow, chainCol);
            for (Move m : moves) {
                if (m.captured != null) result.add(m);
            }
            return result;
        }

        Array<Move> all = new Array<>();
        Array<Move> captures = new Array<>();
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                Piece p = board[r][c];
                if (p != null && p.color == color) {
                    Array<Move> moves = getPseudoLegalMoves(r, c);
                    for (Move m : moves) {
                        all.add(m);
                        if (m.captured != null) captures.add(m);
                    }
                }
            }
        }
        if (captures.size > 0) return captures;
        return all;
    }

    public boolean isGameOverDrafts() {
        int whitePieces = 0, blackPieces = 0;
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                Piece p = board[r][c];
                if (p != null) {
                    if (p.color == ChessColor.WHITE) whitePieces++;
                    else blackPieces++;
                }
            }
        }
        if (whitePieces == 0 || blackPieces == 0) return true;
        return getLegalMoves(currentTurn).size == 0;
    }

    public ChessColor getWinnerDrafts() {
        int whitePieces = 0, blackPieces = 0;
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                Piece p = board[r][c];
                if (p != null) {
                    if (p.color == ChessColor.WHITE) whitePieces++;
                    else blackPieces++;
                }
            }
        }
        if (whitePieces == 0) return ChessColor.BLACK;
        if (blackPieces == 0) return ChessColor.WHITE;
        if (getLegalMoves(currentTurn).size == 0) {
            return (currentTurn == ChessColor.WHITE) ? ChessColor.BLACK : ChessColor.WHITE;
        }
        return null;
    }

    private Array<Move> getPseudoLegalMoves(int row, int col) {
        Array<Move> moves = new Array<>();
        Piece piece = board[row][col];
        if (piece == null) return moves;
        ChessColor color = piece.color;
        PieceType type = piece.type;

        switch (type) {
            case PAWN: addPawnMoves(row, col, color, moves); break;
            case KNIGHT: addKnightMoves(row, col, color, moves); break;
            case BISHOP: addSlidingMoves(row, col, color, new int[][]{{1,1},{1,-1},{-1,1},{-1,-1}}, moves); break;
            case ROOK: addSlidingMoves(row, col, color, new int[][]{{1,0},{-1,0},{0,1},{0,-1}}, moves); break;
            case QUEEN: addSlidingMoves(row, col, color, new int[][]{{1,0},{-1,0},{0,1},{0,-1},{1,1},{1,-1},{-1,1},{-1,-1}}, moves); break;
            case KING: addKingMoves(row, col, color, moves); break;
        }
        return moves;
    }

    private void addPawnMoves(int row, int col, ChessColor color, Array<Move> moves) {
        int direction = (color == ChessColor.WHITE) ? -1 : 1;
        int startRow = (color == ChessColor.WHITE) ? 6 : 1;

        if (isValid(row + direction, col) && board[row + direction][col] == null) {
            if (row + direction == 0 || row + direction == 7) {
                Move m = new Move(row, col, row + direction, col);
                m.promotion = PieceType.QUEEN;
                moves.add(m);
            } else {
                moves.add(new Move(row, col, row + direction, col));
            }
            if (row == startRow && board[row + 2 * direction][col] == null) {
                moves.add(new Move(row, col, row + 2 * direction, col));
            }
        }

        int[] colOffsets = {-1, 1};
        for (int dCol : colOffsets) {
            int newRow = row + direction;
            int newCol = col + dCol;
            if (isValid(newRow, newCol)) {
                Piece target = board[newRow][newCol];
                if (target != null && target.color != color) {
                    Move m = new Move(row, col, newRow, newCol);
                    m.captured = target;
                    if (newRow == 0 || newRow == 7) m.promotion = PieceType.QUEEN;
                    moves.add(m);
                }
                if (enPassantTarget != null && enPassantTarget.toRow == newRow && enPassantTarget.toCol == newCol) {
                    Move m = new Move(row, col, newRow, newCol);
                    m.isEnPassant = true;
                    m.captured = board[row][newCol];
                    moves.add(m);
                }
            }
        }
    }

    private void addKnightMoves(int row, int col, ChessColor color, Array<Move> moves) {
        int[][] offsets = {{-2,-1},{-2,1},{-1,-2},{-1,2},{1,-2},{1,2},{2,-1},{2,1}};
        for (int[] off : offsets) {
            int nr = row + off[0], nc = col + off[1];
            if (isValid(nr, nc)) {
                Piece t = board[nr][nc];
                if (t == null || t.color != color) {
                    Move m = new Move(row, col, nr, nc);
                    if (t != null) m.captured = t;
                    moves.add(m);
                }
            }
        }
    }

    private void addSlidingMoves(int row, int col, ChessColor color, int[][] directions, Array<Move> moves) {
        for (int[] dir : directions) {
            int r = row + dir[0], c = col + dir[1];
            while (isValid(r, c)) {
                Piece t = board[r][c];
                if (t == null) {
                    moves.add(new Move(row, col, r, c));
                } else {
                    if (t.color != color) {
                        Move m = new Move(row, col, r, c);
                        m.captured = t;
                        moves.add(m);
                    }
                    break;
                }
                r += dir[0]; c += dir[1];
            }
        }
    }

    private void addKingMoves(int row, int col, ChessColor color, Array<Move> moves) {
        int[][] offsets = {{-1,-1},{-1,0},{-1,1},{0,-1},{0,1},{1,-1},{1,0},{1,1}};
        for (int[] off : offsets) {
            int nr = row + off[0], nc = col + off[1];
            if (isValid(nr, nc)) {
                Piece t = board[nr][nc];
                if (t == null || t.color != color) {
                    Move m = new Move(row, col, nr, nc);
                    if (t != null) m.captured = t;
                    moves.add(m);
                }
            }
        }

        if (gameMode != GameMode.STANDARD) return;

        if (color == ChessColor.WHITE) {
            if (whiteCanCastleKingSide && canCastle(row, col, color, true)) {
                Move m = new Move(row, col, row, col + 2); m.isCastling = true; moves.add(m);
            }
            if (whiteCanCastleQueenSide && canCastle(row, col, color, false)) {
                Move m = new Move(row, col, row, col - 2); m.isCastling = true; moves.add(m);
            }
        } else {
            if (blackCanCastleKingSide && canCastle(row, col, color, true)) {
                Move m = new Move(row, col, row, col + 2); m.isCastling = true; moves.add(m);
            }
            if (blackCanCastleQueenSide && canCastle(row, col, color, false)) {
                Move m = new Move(row, col, row, col - 2); m.isCastling = true; moves.add(m);
            }
        }
    }

    private boolean canCastle(int kingRow, int kingCol, ChessColor color, boolean kingSide) {
        int rookCol = kingSide ? 7 : 0;
        int step = kingSide ? 1 : -1;
        Piece rook = board[kingRow][rookCol];
        if (rook == null || rook.type != PieceType.ROOK || rook.color != color) return false;
        for (int c = kingCol + step; c != rookCol; c += step) {
            if (board[kingRow][c] != null) return false;
        }
        return true;
    }

    private boolean isValid(int row, int col) {
        return row >= 0 && row < SIZE && col >= 0 && col < SIZE;
    }

    private boolean wouldBeInCheck(Move move, ChessColor color) {
        Board copy = this.clone();
        copy.executeMove(move);
        int kingRow = -1, kingCol = -1;
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                Piece p = copy.board[r][c];
                if (p != null && p.type == PieceType.KING && p.color == color) {
                    kingRow = r; kingCol = c; break;
                }
            }
            if (kingRow != -1) break;
        }
        return copy.isSquareAttacked(kingRow, kingCol, color);
    }

    private boolean isSquareAttacked(int row, int col, ChessColor color) {
        ChessColor opponent = (color == ChessColor.WHITE) ? ChessColor.BLACK : ChessColor.WHITE;
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                Piece p = board[r][c];
                if (p != null && p.color == opponent) {
                    Array<Move> moves = getPseudoLegalMoves(r, c);
                    for (Move m : moves) {
                        if (m.toRow == row && m.toCol == col) return true;
                    }
                }
            }
        }
        return false;
    }

    public void executeMove(Move move) {
        Piece movingPiece = board[move.fromRow][move.fromCol];

        if (move.isEnPassant) {
            board[move.toRow][move.toCol] = movingPiece;
            board[move.fromRow][move.fromCol] = null;
            board[move.fromRow][move.toCol] = null;
        } else {
            board[move.toRow][move.toCol] = movingPiece;
            board[move.fromRow][move.fromCol] = null;
        }

        if (move.isCastling) {
            int row = move.fromRow;
            if (move.toCol > move.fromCol) {
                board[row][5] = board[row][7]; board[row][7] = null;
            } else {
                board[row][3] = board[row][0]; board[row][0] = null;
            }
        }

        if (move.promotion != null) {
            board[move.toRow][move.toCol] = new Piece(move.promotion, movingPiece.color);
        }

        if (movingPiece.type == PieceType.KING) {
            if (movingPiece.color == ChessColor.WHITE) { whiteCanCastleKingSide = false; whiteCanCastleQueenSide = false; }
            else { blackCanCastleKingSide = false; blackCanCastleQueenSide = false; }
        }
        if (movingPiece.type == PieceType.ROOK) {
            int r = move.fromRow, c = move.fromCol;
            if (r == 0 && c == 0) blackCanCastleQueenSide = false;
            if (r == 0 && c == 7) blackCanCastleKingSide = false;
            if (r == 7 && c == 0) whiteCanCastleQueenSide = false;
            if (r == 7 && c == 7) whiteCanCastleKingSide = false;
        }
        if (move.captured != null && move.captured.type == PieceType.ROOK) {
            int r = move.toRow, c = move.toCol;
            if (r == 0 && c == 0) blackCanCastleQueenSide = false;
            if (r == 0 && c == 7) blackCanCastleKingSide = false;
            if (r == 7 && c == 0) whiteCanCastleQueenSide = false;
            if (r == 7 && c == 7) whiteCanCastleKingSide = false;
        }

        if (movingPiece.type == PieceType.PAWN && Math.abs(move.toRow - move.fromRow) == 2) {
            enPassantTarget = new Move(move.fromRow + (move.toRow - move.fromRow) / 2, move.toCol, 0, 0);
        } else {
            enPassantTarget = null;
        }

        if (movingPiece.type == PieceType.PAWN || move.captured != null) halfMoveClock = 0;
        else halfMoveClock++;

        if (gameMode == GameMode.DRAFTS) {
            boolean wasCapture = move.captured != null;
            boolean wasPromotion = move.promotion != null;

            if (wasCapture) chainLength++;

            if (wasCapture && !wasPromotion && chainLength < MAX_CHAIN_LENGTH) {
                Array<Move> nextMoves = getPseudoLegalMoves(move.toRow, move.toCol);
                boolean canContinue = false;
                for (Move m : nextMoves) {
                    if (m.captured != null) { canContinue = true; break; }
                }
                if (canContinue) {
                    chainInProgress = true;
                    chainRow = move.toRow;
                    chainCol = move.toCol;
                    return;
                }
            }
            chainInProgress = false;
            chainRow = -1; chainCol = -1;
            chainLength = 0;
        }

        if (currentTurn == ChessColor.BLACK) fullMoveNumber++;
        currentTurn = (currentTurn == ChessColor.WHITE) ? ChessColor.BLACK : ChessColor.WHITE;
    }

    @Override
    public Board clone() {
        Board nb = new Board();
        for (int r = 0; r < SIZE; r++) System.arraycopy(board[r], 0, nb.board[r], 0, SIZE);
        nb.currentTurn = this.currentTurn;
        nb.whiteCanCastleKingSide = this.whiteCanCastleKingSide;
        nb.whiteCanCastleQueenSide = this.whiteCanCastleQueenSide;
        nb.blackCanCastleKingSide = this.blackCanCastleKingSide;
        nb.blackCanCastleQueenSide = this.blackCanCastleQueenSide;
        if (this.enPassantTarget != null) {
            nb.enPassantTarget = new Move(this.enPassantTarget.fromRow, this.enPassantTarget.fromCol, 0, 0);
        }
        nb.halfMoveClock = this.halfMoveClock;
        nb.fullMoveNumber = this.fullMoveNumber;
        nb.gameMode = this.gameMode;
        nb.chainInProgress = this.chainInProgress;
        nb.chainRow = this.chainRow;
        nb.chainCol = this.chainCol;
        nb.chainLength = this.chainLength;
        return nb;
    }

    public boolean isCheckmate(ChessColor color) {
        return getLegalMoves(color).size == 0 && isKingInCheck(color);
    }

    public boolean isStalemate(ChessColor color) {
        return getLegalMoves(color).size == 0 && !isKingInCheck(color);
    }

    public boolean isKingInCheck(ChessColor color) {
        int kingRow = -1, kingCol = -1;
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                Piece p = board[r][c];
                if (p != null && p.type == PieceType.KING && p.color == color) {
                    kingRow = r; kingCol = c; break;
                }
            }
            if (kingRow != -1) break;
        }
        return isSquareAttacked(kingRow, kingCol, color);
    }
}
