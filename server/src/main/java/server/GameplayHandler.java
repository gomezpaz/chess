package server;

import com.google.gson.Gson;
import dataaccess.DataAccessException;
import io.javalin.websocket.WsMessageContext;
import model.GameData;
import org.eclipse.jetty.websocket.api.Session;
import service.GameplayService;
import websocket.commands.*;
import websocket.messages.*;

public class GameplayHandler {
    private final GameplayService service;
    private final GameConnections connections = new GameConnections();
    private final Gson serializer = new Gson();

    public GameplayHandler(GameplayService service) { this.service = service; }

    public synchronized void message(WsMessageContext ctx) {
        try {
            UserGameCommand command = serializer.fromJson(ctx.message(), UserGameCommand.class);
            if (command == null || command.getCommandType() == null) {
                throw new DataAccessException("Unknown command");
            }
            String username = service.username(command.getAuthToken());
            GameData game = service.getGame(command.getGameID());
            switch (command.getCommandType()) {
                case CONNECT -> connect(ctx.session, game, username);
                default -> throw new DataAccessException("Command not implemented yet");
            }
        } catch (Exception e) {
            String message = e.getMessage();
            if (message == null || message.isBlank()) { message = "Invalid request or move"; }
            connections.send(ctx.session, new ErrorMessage("Error: " + message));
        }
    }

    private void connect(Session session, GameData game, String username) {
        connections.add(session, game.gameID(), username);
        connections.send(session, new LoadGameMessage(game.game()));
        var color = service.color(game, username);
        String role = color == null ? "an observer" : color.toString();
        connections.broadcast(game.gameID(), session,
                new NotificationMessage(username + " joined as " + role));
    }

    public synchronized void disconnect(Session session) { connections.remove(session); }
}