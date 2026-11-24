package websocket.commands;

import chess.ChessMove;
import chess.ChessPiece;
import chess.ChessPosition;

public class MakeMoveCommand extends UserGameCommand{
    private final ChessMove chessMove;

    public MakeMoveCommand(CommandType commandType, String authToken, Integer gameID, ChessMove chessMove) {
        super(commandType, authToken, gameID);
        this.chessMove = chessMove;
    }

    public ChessMove getChessMove() {
        return chessMove;
    }

    public ChessPosition getStartPosition() {
        return chessMove.getStartPosition();
    }

    public ChessPosition getEndPosition() {
        return chessMove.getEndPosition();
    }

    public ChessPiece.PieceType getPromotionPiece() {
        return chessMove.getPromotionPiece();
    }

}
