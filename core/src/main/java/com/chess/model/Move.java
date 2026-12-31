package com.chess.model;

public class Move {
    public int fromRow, fromCol;
    public int toRow, toCol;
    public Piece captured;
    public boolean isCastling;
    public boolean isEnPassant;
    public PieceType promotion;

    public Move() {}

    public Move(int fromRow, int fromCol, int toRow, int toCol) {
        this.fromRow = fromRow;
        this.fromCol = fromCol;
        this.toRow = toRow;
        this.toCol = toCol;
        this.captured = null;
        this.isCastling = false;
        this.isEnPassant = false;
        this.promotion = null;
    }
}
