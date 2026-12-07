package websocket;

import chess.*;
import com.google.gson.Gson;
import dataaccess.AuthDAO;
import dataaccess.DataAccessException;
import dataaccess.GameDAO;
import dataaccess.UserDAO;
import io.javalin.websocket.*;
import model.AuthData;
import model.GameData;
import org.jetbrains.annotations.NotNull;
import service.GameService;
import websocket.commands.MakeMoveCommand;
import websocket.commands.UserGameCommand;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;
import websocket.messages.ServerMessage;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler{

    private ConnectionManager connections;
    private GameService gameService;
    private GameDAO gameDAO;
    private UserDAO userDAO;
    private AuthDAO authDAO;
    private Map<Integer, String> columns = Map.of(
            1, "a", 2, "b", 3, "c", 4, "d",
            5, "e", 6, "f", 7, "g", 8, "h"
    );
    private Map<ChessPiece.PieceType, String> pieces = Map.of(
            ChessPiece.PieceType.PAWN, "pawn", ChessPiece.PieceType.KING, "king",
            ChessPiece.PieceType.QUEEN, "queen", ChessPiece.PieceType.BISHOP, "bishop",
            ChessPiece.PieceType.ROOK, "rook", ChessPiece.PieceType.KNIGHT, "knight"
    );

    public WebSocketHandler(ConnectionManager connections, GameService gameService) {
        this.connections = connections;
        this.gameService = gameService;
        this.gameDAO = gameService.getGameDAO();
        this.authDAO = gameService.getAuthDAO();
        this.userDAO = gameService.getUserDAO();
    }

    @Override
    public void handleClose(@NotNull WsCloseContext ctx) throws Exception {
        System.out.println("Websocket Closed");

    }

    @Override
    public void handleConnect(@NotNull WsConnectContext ctx) throws Exception {
        System.out.println("Websocket Connected");
        ctx.enableAutomaticPings();
    }

    @Override
    public void handleMessage(@NotNull WsMessageContext ctx) throws Exception {
        UserGameCommand userGameCommand = new Gson().fromJson(ctx.message(), UserGameCommand.class);
        UserGameCommand.CommandType commandType = userGameCommand.getCommandType();
        if (commandType.equals(UserGameCommand.CommandType.MAKE_MOVE)) {
            MakeMoveCommand makeMoveCommand = new Gson().fromJson(ctx.message(), MakeMoveCommand.class);
            var connection = new SessionConnection(ctx.session);
            makeMove(makeMoveCommand, connection);
        }
        else {
            var connection = new SessionConnection(ctx.session);
            switch (commandType) {
                case CONNECT -> connect(userGameCommand, connection);
                case LEAVE -> leave(userGameCommand, connection);
                case RESIGN -> resign(userGameCommand, connection);
                case REDRAW -> redraw(userGameCommand, connection);
            }
        }
    }

    private void checkAuthGameData(AuthData authData, GameData gameData, Connection connection) throws IOException {
        if (authData == null) {
            ErrorMessage errorMessage = new ErrorMessage(ServerMessage.ServerMessageType.ERROR, "User is not authenticated to connect to game.");
            connection.send(new Gson().toJson(errorMessage));
        }
        if (gameData == null) {
            ErrorMessage errorMessage = new ErrorMessage(ServerMessage.ServerMessageType.ERROR, "Game ID is invalid");
            connection.send(new Gson().toJson(errorMessage));
        }
    }

    private void connect(UserGameCommand userGameCommand, Connection connection) throws DataAccessException, IOException {
        connections.add(userGameCommand.getGameID(), connection);
        ChessGame.TeamColor perspective = ChessGame.TeamColor.WHITE;
        String status = "a player";
        AuthData authData = authDAO.findUser(userGameCommand.getAuthToken());
        GameData gameData = gameDAO.findGame(userGameCommand.getGameID());
        checkAuthGameData(authData, gameData, connection);
        if (authData.username().equals(gameData.blackUsername())) {
            perspective = ChessGame.TeamColor.BLACK;
        }
        if (!authData.username().equals(gameData.blackUsername()) && !authData.username().equals(gameData.whiteUsername())) {
            status = "an observer";
        }
        //send notification to all other clients
        var message = String.format("%s joined game %d as %s", authData.username(), userGameCommand.getGameID(), status);
        NotificationMessage notification = new NotificationMessage(ServerMessage.ServerMessageType.NOTIFICATION, message);

        //send loadGame message to root client
        LoadGameMessage loadGameMessage = new LoadGameMessage(ServerMessage.ServerMessageType.LOAD_GAME, gameData.game(), perspective);
        connections.broadcast(userGameCommand.getGameID(), connection, notification);
        connection.send(new Gson().toJson(loadGameMessage));
    }

    private void leave(UserGameCommand userGameCommand, Connection connection) throws DataAccessException {
        AuthData authData = authDAO.findUser(userGameCommand.getAuthToken());
        GameData gameData = gameDAO.findGame(userGameCommand.getGameID());
        if (authData.username().equals(gameData.whiteUsername()) || authData.username().equals(gameData.blackUsername())) {
            gameDAO.updateUsernamesAfterLeave(gameData, authData.username());
        }
        var message = String.format("%s left game %d", authData.username(), userGameCommand.getGameID());
        NotificationMessage notification = new NotificationMessage(ServerMessage.ServerMessageType.NOTIFICATION, message);
        connections.broadcast(userGameCommand.getGameID(), connection, notification);
        connections.removePlayer(userGameCommand.getGameID(), connection);
    }

    private void resign(UserGameCommand userGameCommand, Connection connection) throws DataAccessException, IOException {
        try {
            AuthData authData = authDAO.findUser(userGameCommand.getAuthToken());
            GameData gameData = gameDAO.findGame(userGameCommand.getGameID());
            if (!authData.username().equals(gameData.blackUsername()) && !authData.username().equals(gameData.whiteUsername())) {
                throw new Exception("You cannot resign from a game because you are observer. You can leave the game instead.");
            }
            if (gameDAO.checkGameStatus(gameData.gameID())) {
                throw new Exception("This game is already over, so you cannot resign.");
            }
            gameDAO.setGameOver(gameData.gameID());
            var message = String.format("%s resigned from game %d. The game is now over.", authData.username(), userGameCommand.getGameID());
            NotificationMessage notification = new NotificationMessage(ServerMessage.ServerMessageType.NOTIFICATION, message);
            connections.broadcast(userGameCommand.getGameID(), null, notification);
            //connections.removeGame(userGameCommand.getGameID());
        }
        catch(Exception e) {
            ErrorMessage notification = new ErrorMessage(ServerMessage.ServerMessageType.ERROR, e.getMessage());
            connection.send(new Gson().toJson(notification));
        }
    }

    private String convertMoveToString(ChessMove move) {
        String moved = "";
        ChessPosition start = move.getStartPosition();
        ChessPosition end = move.getEndPosition();
        ChessPiece.PieceType promotion = move.getPromotionPiece();
        int startCol = start.getColumn();
        int startRow = start.getRow();
        int endCol = end.getColumn();
        int endRow = end.getRow();
        String startRowString = String.valueOf(startRow);
        String startColString = columns.get(startCol);
        String endRowString = String.valueOf(endRow);
        String endColString = columns.get(endCol);
        if (promotion != null) {
            String promotionString = pieces.get(promotion);
            moved = String.format("moved from %s%s to %s%s and promoted their pawn to a %s",
                    startColString, startRowString, endColString, endRowString, promotionString);
        }
        else {
            moved = String.format("moved from %s%s to %s%s", startColString, startRowString, endColString, endRowString);
        }
        return moved;
    }

    private void makeMove(MakeMoveCommand makeMoveCommand, Connection connection) throws DataAccessException, InvalidMoveException, IOException {
        AuthData authData = authDAO.findUser(makeMoveCommand.getAuthToken());
        GameData gameData = gameDAO.findGame(makeMoveCommand.getGameID());
        checkAuthGameData(authData, gameData, connection);
        ChessGame.TeamColor perspective = ChessGame.TeamColor.WHITE;
        ChessGame.TeamColor otherTeamColor = ChessGame.TeamColor.BLACK;
        String losingUser;
        String winningUser;
        if (authData.username().equals(gameData.blackUsername())) {
            perspective = ChessGame.TeamColor.BLACK;
            otherTeamColor = ChessGame.TeamColor.WHITE;
        }
        ChessMove move = makeMoveCommand.getMove();
        ChessGame game = gameData.game();

        try {
            if (game.getTeamTurn().equals(otherTeamColor)) {
                throw new InvalidMoveException("It is not your turn.");
            }
            if (gameDAO.checkGameStatus(gameData.gameID())) {
                throw new InvalidMoveException("This game is over. You cannot make any more moves");
            }
            if (perspective != game.getTeamTurn()) {
                throw new InvalidMoveException("You cannot move your opponent's piece.");
            }
            if (!authData.username().equals(gameData.blackUsername()) && !authData.username().equals(gameData.whiteUsername())) {
                throw new InvalidMoveException("Observers cannot make moves");
            }
            game.makeMove(move);
            gameDAO.updateBoard(game, makeMoveCommand.getGameID());
            LoadGameMessage loadGameMessage = new LoadGameMessage(ServerMessage.ServerMessageType.LOAD_GAME, game, perspective);
            String moved = convertMoveToString(move);
            var message = String.format("%s %s", authData.username(), moved);
            NotificationMessage notification = new NotificationMessage(ServerMessage.ServerMessageType.NOTIFICATION, message);
            connections.broadcast(makeMoveCommand.getGameID(), null, loadGameMessage);
            connections.broadcast(makeMoveCommand.getGameID(), connection, notification);
        }
        catch (Exception e) {
            //System.out.println(e.getMessage());
            if (e instanceof InvalidMoveException) {
                ErrorMessage notification = new ErrorMessage(ServerMessage.ServerMessageType.ERROR, e.getMessage());
                connection.send(new Gson().toJson(notification));
            }
        }

        if (game.isInCheck(otherTeamColor) && game.isInCheckmate(otherTeamColor)) {
            if (otherTeamColor.equals(ChessGame.TeamColor.WHITE)) {
                losingUser = gameData.whiteUsername();
                winningUser = gameData.blackUsername();
            }
            else {
                losingUser = gameData.blackUsername();
                winningUser = gameData.whiteUsername();
            }
            gameDAO.setGameOver(makeMoveCommand.getGameID());
            NotificationMessage notificationMessage = new NotificationMessage(ServerMessage.ServerMessageType.NOTIFICATION,
                    String.format("%s is in checkmate. %s won the game!", losingUser, winningUser));
            connections.broadcast(makeMoveCommand.getGameID(), null, notificationMessage);
        }
        else if (game.isInStalemate(otherTeamColor)) {
            if (otherTeamColor.equals(ChessGame.TeamColor.WHITE)) {
                losingUser = gameData.whiteUsername();
                winningUser = gameData.blackUsername();
            }
            else {
                losingUser = gameData.blackUsername();
                winningUser = gameData.whiteUsername();
            }
            gameDAO.setGameOver(makeMoveCommand.getGameID());
            NotificationMessage notificationMessage = new NotificationMessage(ServerMessage.ServerMessageType.NOTIFICATION,
                    String.format("%s is in stalemate. It's a draw!", losingUser));
            connections.broadcast(makeMoveCommand.getGameID(), null, notificationMessage);
        }
        else if (game.isInCheck(otherTeamColor)){
            if (otherTeamColor.equals(ChessGame.TeamColor.WHITE)) {
                losingUser = gameData.whiteUsername();
            }
            else {
                losingUser = gameData.blackUsername();
            }
            NotificationMessage notificationMessage = new NotificationMessage(ServerMessage.ServerMessageType.NOTIFICATION,
                    String.format("%s is in check", losingUser));
            connections.broadcast(makeMoveCommand.getGameID(), null, notificationMessage);
        }
    }

    private void redraw(UserGameCommand userGameCommand, Connection connection) throws DataAccessException, IOException {
        ChessGame.TeamColor perspective = ChessGame.TeamColor.WHITE;
        AuthData authData = authDAO.findUser(userGameCommand.getAuthToken());
        GameData gameData = gameDAO.findGame(userGameCommand.getGameID());
        if (authData.username().equals(gameData.blackUsername())) {
            perspective = ChessGame.TeamColor.BLACK;
        }

        LoadGameMessage loadGameMessage = new LoadGameMessage(ServerMessage.ServerMessageType.LOAD_GAME, gameData.game(), perspective);
        connection.send(new Gson().toJson(loadGameMessage));
    }

    public void clearConnections() throws DataAccessException {
        connections = new ConnectionManager();
        gameService = new GameService();
    }

}
