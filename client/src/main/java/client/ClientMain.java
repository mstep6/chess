package client;

import chess.*;

public class ClientMain {
    public static void main(String[] args) throws ResponseException {
        var piece = new ChessPiece(ChessGame.TeamColor.WHITE, ChessPiece.PieceType.PAWN);
        System.out.println("♕ 240 Chess Client: ");
        ChessClient chessClient = new ChessClient("http://localhost:8080");
        chessClient.run();
    }
}
