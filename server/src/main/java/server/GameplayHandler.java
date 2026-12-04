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
            if (command.getCommandType() != UserGameCommand.CommandType.CONNECT
                    && !connections.contains(ctx.session, game.gameID(), username)) {
                throw new DataAccessException("Connect to this game first");
            }
            switch (command.getCommandType()) {
                case CONNECT -> connect(ctx.session, game, username);
                case LEAVE -> leave(ctx.session, game.gameID(), username);
                case MAKE_MOVE -> move(ctx, game.gameID(), username);
                case RESIGN -> resign(game.gameID(), username);
                default -> throw new DataAccessException("no implementation for this command yet");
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

    private void leave(Session session, int gameID, String username) throws DataAccessException {
        service.leave(username, gameID);
        connections.remove(session);
        connections.broadcast(gameID, null, new NotificationMessage(username + " left the game"));
    }

    private void move(WsMessageContext ctx, int gameID, String username) throws Exception {
        MakeMoveCommand command = serializer.fromJson(ctx.message(), MakeMoveCommand.class);
        GameData game = service.makeMove(username, gameID, command.getMove());
        String status = service.status(game);
        connections.broadcast(gameID, null, new LoadGameMessage(game.game()));
        connections.broadcast(gameID, ctx.session,
                new NotificationMessage(username + " moved " + command.getMove()));
        if (status != null) { connections.broadcast(gameID, null, new NotificationMessage(status)); }
    }

    private void resign(int gameID, String username) throws DataAccessException {
        service.resign(username, gameID);
        connections.broadcast(gameID, null, new NotificationMessage(username + " resigned"));
    }
}