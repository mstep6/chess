package websocket.messages;

import chess.ChessGame;

public class LoadGameMessage extends ServerMessage {
    ChessGame game;
    ChessGame.TeamColor perspective;

    public LoadGameMessage(ServerMessageType type, ChessGame game, ChessGame.TeamColor perspective) {
        super(type);
        this.game = game;
        this.perspective = perspective;
    }

    public ChessGame getGame() {
        return game;
    }

    public ChessGame.TeamColor getPerspective() {
        return perspective;
    }
}
