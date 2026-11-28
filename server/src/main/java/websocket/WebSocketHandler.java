package websocket;

import chess.ChessGame;
import com.google.gson.Gson;
import dataaccess.AuthDAO;
import dataaccess.DataAccessException;
import dataaccess.GameDAO;
import dataaccess.UserDAO;
import io.javalin.websocket.*;
import model.AuthData;
import model.GameData;
import org.eclipse.jetty.server.Authentication;
import org.jetbrains.annotations.NotNull;
import service.GameService;
import websocket.commands.MakeMoveCommand;
import websocket.commands.UserGameCommand;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;
import websocket.messages.ServerMessage;

import java.io.IOException;

public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler{

    private final ConnectionManager connections;
    private GameService gameService;
    private GameDAO gameDAO;
    private UserDAO userDAO;
    private AuthDAO authDAO;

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
//            makeMove(makeMoveCommand, connection);
        }
        else {
            var connection = new SessionConnection(ctx.session);
            switch (commandType) {
                case CONNECT -> connect(userGameCommand, connection);
                case LEAVE -> leave(userGameCommand, connection);
                case RESIGN -> resign(userGameCommand, connection);
            }
        }
    }

    private void connect(UserGameCommand userGameCommand, Connection connection) throws DataAccessException, IOException {
        connections.add(userGameCommand.getGameID(), connection);
        AuthData authData = authDAO.findUser(userGameCommand.getAuthToken());
        GameData gameData = gameDAO.findGame(userGameCommand.getGameID());

        //send loadGame message to root client
        LoadGameMessage loadGameMessage = new LoadGameMessage(ServerMessage.ServerMessageType.LOAD_GAME, gameData.game());
        connection.send(new Gson().toJson(loadGameMessage));

        //send notification to all other clients
        var message = String.format("%s joined game %d", authData.username(), userGameCommand.getGameID());
        NotificationMessage notification = new NotificationMessage(ServerMessage.ServerMessageType.NOTIFICATION, message);
        connections.broadcast(userGameCommand.getGameID(), connection, notification);
    }

    private void leave(UserGameCommand userGameCommand, Connection connection) throws DataAccessException {
        AuthData authData = authDAO.findUser(userGameCommand.getAuthToken());
        var message = String.format("%s left game %d", authData.username(), userGameCommand.getGameID());
        NotificationMessage notification = new NotificationMessage(ServerMessage.ServerMessageType.NOTIFICATION, message);
        connections.broadcast(userGameCommand.getGameID(), connection, notification);
        connections.removePlayer(userGameCommand.getGameID(), connection);
    }

    private void resign(UserGameCommand userGameCommand, Connection connection) throws DataAccessException {
        AuthData authData = authDAO.findUser(userGameCommand.getAuthToken());
        var message = String.format("%s resigned from game %d. The game is now over.", authData.username(), userGameCommand.getGameID());
        NotificationMessage notification = new NotificationMessage(ServerMessage.ServerMessageType.NOTIFICATION, message);
        connections.broadcast(userGameCommand.getGameID(), null, notification);
        connections.removeGame(userGameCommand.getGameID());
    }

//    private void makeMove(MakeMoveCommand makeMoveCommand, Connection connection) {
//
//    }

}
