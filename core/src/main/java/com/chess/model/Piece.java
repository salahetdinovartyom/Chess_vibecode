package com.chess.model;

public class Piece {
    public PieceType type;
    public ChessColor color;

    public Piece() {}

    public Piece(PieceType type, ChessColor color) {
        this.type = type;
        this.color = color;
    }

    public PieceType getType() { return type; }
    public ChessColor getColor() { return color; }

    @Override
    public String toString() {
        return color.name() + "_" + type.name();
    }
}
