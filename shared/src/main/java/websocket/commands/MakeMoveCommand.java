package websocket.commands;

import chess.ChessMove;
import chess.ChessPiece;
import chess.ChessPosition;

public class MakeMoveCommand extends UserGameCommand{
    private ChessMove move;

    public MakeMoveCommand(CommandType commandType, String authToken, Integer gameID, ChessMove move) {
        super(commandType, authToken, gameID);
        this.move = move;
    }

    public ChessMove getMove() {
        return move;
    }

    public ChessPosition getStartPosition() {
        return move.getStartPosition();
    }

    public ChessPosition getEndPosition() {
        return move.getEndPosition();
    }

    public ChessPiece.PieceType getPromotionPiece() {
        return move.getPromotionPiece();
    }

}
