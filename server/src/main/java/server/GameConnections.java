package server;

import com.google.gson.Gson;
import org.eclipse.jetty.websocket.api.Session;
import websocket.messages.ServerMessage;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class GameConnections {
    private final Map<Session, PlayerConnection> connections = new ConcurrentHashMap<>();
    private final Gson serializer = new Gson();

    public void add(Session session, int gameID, String username) {
        connections.put(session, new PlayerConnection(gameID, username));
    }

    public void remove(Session session) { connections.remove(session); }

    public void send(Session session, ServerMessage message) {
        if (!session.isOpen()) { remove(session); return; }
        try {
            session.getRemote().sendString(serializer.toJson(message));
        } catch (Exception e) {
            remove(session);
        }
    }

    public void broadcast(int gameID, Session except, ServerMessage message) {
        connections.forEach((session, player) -> {
            if (player.gameID() == gameID && !session.equals(except)) { send(session, message); }
        });
    }

    private record PlayerConnection(int gameID, String username) {
    }

    public boolean contains(Session session, int gameID, String username) {
        PlayerConnection player = connections.get(session);
        return player != null && player.gameID() == gameID && player.username().equals(username);
    }
}