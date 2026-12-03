package dataaccess;

import chess.ChessGame;
import model.GameData;
import resultsandrequests.JoinGameRequest;
import java.util.ArrayList;
import java.util.HashMap;


public class GameDAOMemory implements GameDAO {
    private final static ArrayList<GameData> GAME_INFO = new ArrayList<>();
    private HashMap<Integer, Boolean> gameStatus = new HashMap<Integer, Boolean>();

    public int createGame(GameData gameData) {
        int gameID = gameData.gameID();
        GAME_INFO.add(gameData);
        gameStatus.put(gameID, false);
        return gameID;
    }
    public void clearGameData() {
        GAME_INFO.clear();
    }

    public GameData findGame(Integer gameID) {
        for (var game : GAME_INFO) {
            if (game.gameID() == gameID) {
                return game;
            }
        }
        return null;
    }

    public ArrayList<GameData> getGames() {
        return GAME_INFO;
    }

    public void updatePlayers(String username, JoinGameRequest joinGameRequest, GameData gameData) {
        int gameID = gameData.gameID();
        String whiteUsername = gameData.whiteUsername();
        String blackUsername = gameData.blackUsername();
        String gameName = gameData.gameName();
        ChessGame chessGame = gameData.game();

        int index = 0;
        for (var game : GAME_INFO) {
            if (game == gameData) {
                if (joinGameRequest.playerColor().equals(ChessGame.TeamColor.WHITE)) {
                    GAME_INFO.set(index, new GameData(gameID, username, blackUsername, gameName, chessGame));
                }
                else if (joinGameRequest.playerColor().equals(ChessGame.TeamColor.BLACK)) {
                    GAME_INFO.set(index, new GameData(gameID, whiteUsername, username, gameName, chessGame));
                }
            }
            index += 1;
        }
    }

    @Override
    public void updateBoard(ChessGame updatedGame, Integer gameID) throws DataAccessException {
        System.out.print("Should call in the database");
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

    @Override
    public void updateUsernamesAfterLeave(GameData gameData, String currUsername) throws DataAccessException {
        int index = 0;
        for (var game : GAME_INFO) {
            if (game == gameData) {
                if (gameData.whiteUsername().equals(currUsername)) {
                    GAME_INFO.set(index, new GameData(gameData.gameID(), null, game.blackUsername(), gameData.gameName(), gameData.game()));
                } else {
                    GAME_INFO.set(index, new GameData(gameData.gameID(), game.whiteUsername(), null, gameData.gameName(), gameData.game()));
                }
            }
            index++;
        }
    }
}
