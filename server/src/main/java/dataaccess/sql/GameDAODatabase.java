package dataaccess.sql;

import chess.ChessBoard;
import chess.ChessGame;
import com.google.gson.Gson;
import dataaccess.DataAccessException;
import dataaccess.GameDAO;
import model.GameData;
import resultsandrequests.JoinGameRequest;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;

import static dataaccess.DatabaseManager.*;

public class GameDAODatabase implements GameDAO {
    HashMap<Integer, Boolean> gameStatus = new HashMap<>();

    public GameDAODatabase() throws SQLException, DataAccessException {
        try {
            createDatabase();
        }
        catch(Exception e) {
            handleSQLDataExceptions(e, "Error creating database");
        }
    }

    public void clearGameData() throws DataAccessException {
        try (Connection conn = getConnection()) {
            var statement = "TRUNCATE TABLE games";
            try (var preparedStatement = conn.prepareStatement(statement)) {
                preparedStatement.executeUpdate();
            }
        }
        catch (Exception e) {
            handleSQLDataExceptions(e, "Error clearing game data");
        }
    }

    public int createGame(GameData gameData) throws DataAccessException {
        try (Connection conn = getConnection()) {
            var statement = "INSERT INTO games (whiteUsername, blackUsername, gameName, game) VALUES (?, ?, ?, ?)";
            try (var preparedStatement = conn.prepareStatement(statement, Statement.RETURN_GENERATED_KEYS)) {
                preparedStatement.setString(1, gameData.whiteUsername());
                preparedStatement.setString(2, gameData.blackUsername());
                preparedStatement.setString(3, gameData.gameName());
                var jsonGame = new Gson().toJson(gameData.game());
                preparedStatement.setString(4, jsonGame);
                preparedStatement.executeUpdate();

                var result = preparedStatement.getGeneratedKeys();
                int gameID = 0;
                if (result.next()) {
                    gameID = result.getInt(1);
                    //System.out.println(gameID);
                }
                gameStatus.put(gameID, false);
                return gameID;
            }
        }
        catch (Exception e) {
            //System.out.println(e.getMessage());
            handleSQLDataExceptions(e, "Error occurred while creating a game to add to the database");
        }
        return 999;
    }

    public GameData findGame(Integer gameID) throws DataAccessException {
        try (Connection conn = getConnection()) {
            var statement = "SELECT * FROM games WHERE gameID = ?";
            try (var preparedStatement = conn.prepareStatement(statement)) {
                preparedStatement.setInt(1, gameID);
                var result = preparedStatement.executeQuery();
                while (result.next()) {
                    int gameIDnum = result.getInt("gameID");
                    String whiteUsername = result.getString("whiteUsername");
                    String blackUsername = result.getString("blackUsername");
                    String gameName = result.getString("gameName");
                    String gameJson = result.getString("game");
                    ChessGame game = new Gson().fromJson(gameJson, ChessGame.class);
                    return (new GameData(gameIDnum, whiteUsername, blackUsername, gameName, game));
                }
                return null;
            }
        }
        catch (Exception e) {
            handleSQLDataExceptions(e, "error finding game");
            return null;
        }
    }

    public ArrayList<GameData> getGames() throws DataAccessException {
        ArrayList<GameData> games = new ArrayList<>();
        try (Connection conn = getConnection()) {
            var statement = "SELECT * FROM games";
            try (var preparedStatement = conn.prepareStatement(statement)) {
                var result = preparedStatement.executeQuery();
                while (result.next()) {
                    GameData gameInfo = findGame(result.getInt("gameID"));
                    games.add(gameInfo);
                }
                return games;
            }
        }
        catch (Exception e) {
            handleSQLDataExceptions(e, "Error listing games");
            return null;
        }
    }

    public void updatePlayers(String username, JoinGameRequest joinGameRequest, GameData gameData) throws DataAccessException {
        var teamColor = joinGameRequest.playerColor();
        var statement = "";
        if (teamColor == ChessGame.TeamColor.WHITE) {
            statement = "UPDATE games SET whiteUsername = ? WHERE gameID = ?";
        }
        else {
            statement = "UPDATE games SET blackUsername = ? WHERE gameID = ?";
        }

        try (Connection conn = getConnection()) {
            try (var preparedStatement = conn.prepareStatement(statement)) {
                preparedStatement.setString(1, username);
                preparedStatement.setInt(2, gameData.gameID());
                preparedStatement.executeUpdate();
            }
        }
        catch (Exception e) {
            handleSQLDataExceptions(e, "Error occurred when player tried to join game");
        }
    }

    public void updateUsernamesAfterLeave(GameData gameData, String currUsername) throws DataAccessException {
        var statement = "";
        if (gameData.whiteUsername() != null && gameData.whiteUsername().equals(currUsername)) {
            statement = "UPDATE games SET whiteUsername = null WHERE gameID = ?";
        }
        else if (gameData.blackUsername() != null && gameData.blackUsername().equals(currUsername)) {
            statement = "UPDATE games SET blackUsername = null WHERE gameID = ?";
        }

        try (Connection conn = getConnection()) {
            try (var preparedStatement = conn.prepareStatement(statement)) {
                preparedStatement.setInt(1, gameData.gameID());
                preparedStatement.executeUpdate();
            }
        }
        catch (Exception e) {
            handleSQLDataExceptions(e, "Error occurred when player tried to leave game");
        }
    }


    public void updateBoard(ChessGame updatedGame, Integer gameID) throws DataAccessException {
        var statement = "UPDATE games SET game = ? WHERE gameID = ?";
        var jsonGame = new Gson().toJson(updatedGame);
        try (Connection conn = getConnection()) {
            try (var preparedStatement = conn.prepareStatement(statement)) {
                preparedStatement.setString(1, jsonGame);
                preparedStatement.setInt(2, gameID);
                preparedStatement.executeUpdate();
            }
        }
        catch (Exception e) {
            handleSQLDataExceptions(e, "Error occurred when updating game in the database after player made move.");
        }
    }

    public void setGameOver(Integer gameID) {
        if (gameStatus.containsKey(gameID)) {
            gameStatus.replace(gameID, true);
        }
    }

    public boolean checkGameStatus(Integer gameID) throws DataAccessException {
        if (gameStatus.containsKey(gameID)) {
            return gameStatus.get(gameID);
        }
        else {
            throw new DataAccessException("Game ID does not exist");
        }
    }
}
