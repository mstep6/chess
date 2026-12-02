package websocket;

import java.io.IOException;
import java.util.ArrayList;
import java.util.concurrent.ConcurrentHashMap;

import com.google.gson.Gson;
import org.eclipse.jetty.websocket.api.Session;
import websocket.messages.ServerMessage;


public class ConnectionManager {
    public final ConcurrentHashMap<Integer, ArrayList<Connection>> connections = new ConcurrentHashMap<>();

    public void add(Integer gameID, Connection connection) {
        if (connections.containsKey(gameID)) {
            ArrayList<Connection> sessions = connections.get(gameID);
            sessions.add(connection);
            connections.replace(gameID, sessions);
        }
        else {
            ArrayList<Connection> sessionList = new ArrayList<>();
            sessionList.add(connection);
            connections.put(gameID, sessionList);
        }
    }

    public void removeGame(Integer gameID) {
        connections.remove(gameID);
    }

    public void removePlayer(Integer gameID, Connection session) {
        if (connections.containsKey(gameID)) {
            ArrayList<Connection> sessions = connections.get(gameID);
            ArrayList<Connection> copy = new ArrayList<>(sessions);
            for (Connection player : copy) {
                if (player.equals(session)) {
                    sessions.remove(session);
                }
            }
        }
    }

    public void broadcast(Integer gameID, Connection excludeSession, ServerMessage serverMessage) {
        String message = new Gson().toJson(serverMessage);

        if (connections.containsKey(gameID)) {
            var gameSessions = connections.get(gameID);
            var copy = new ArrayList<Connection>(gameSessions);
            for (Connection session : copy) {
                if (session.equals(excludeSession)) {
                    continue;
                }
                if (!session.isOpen()) {
                    removePlayer(gameID, session);
                }
                try {
                    session.send(message);
                }
                catch (IOException ex) {
                    removePlayer(gameID, session);
                }
            }
        }
    }

}
