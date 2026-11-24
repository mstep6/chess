package websocket;

import websocket.messages.ServerMessage;

public interface NotificationObserver {
    void notify(ServerMessage serverMessage);
}
