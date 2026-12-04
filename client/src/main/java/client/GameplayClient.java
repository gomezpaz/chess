package client;

import chess.*;
import ui.BoardRenderer;
import websocket.messages.*;
import websocket.commands.*;

public class GameplayClient implements NotificationHandler {
    private final BoardRenderer board = new BoardRenderer();
    private final ChessGame.TeamColor color;
    private final String authToken;
    private final int gameID;
    private final WebSocketCommunicator connection;
    private ChessGame game;
    private boolean left;
    private boolean confirmingResign;

    public GameplayClient(int port, String authToken, int gameID, ChessGame.TeamColor color) {
        this.color = color;
        this.authToken = authToken;
        this.gameID = gameID;
        connection = new WebSocketCommunicator(port, this);
        try {
            connection.send(new UserGameCommand(UserGameCommand.CommandType.CONNECT, authToken, gameID));
        } catch (ResponseException e) {
            close();
            throw e;
        }
    }

    public String eval(String cmd, String... params) {
        if (confirmingResign) {
            confirmingResign = false;
            if (cmd.equals("yes") && params.length == 0) {
                connection.send(new UserGameCommand(UserGameCommand.CommandType.RESIGN, authToken, gameID));
                return "Resignation requested";
            }
            return "Resignation canceled";
        }
        if (cmd.equals("resign")) { return resign(params); }
        if (cmd.equals("move")) { return move(params); }
        if (cmd.equals("leave")) { return leave(params); }
        if (cmd.equals("quit")) {
            close();
            return "quit";
        }
        return help();
    }

    @Override
    public synchronized void notify(ServerMessage message) {
        if (left) { return; }
        if (message.getServerMessageType() == ServerMessage.ServerMessageType.LOAD_GAME) {
            game = ((LoadGameMessage) message).getGame();
            System.out.println();
            board.draw(game.getBoard(), color != ChessGame.TeamColor.BLACK);
        } else if (message.getServerMessageType() == ServerMessage.ServerMessageType.ERROR) {
            System.out.println("\n" + ((ErrorMessage) message).getErrorMessage());
        } else if (message.getServerMessageType() == ServerMessage.ServerMessageType.NOTIFICATION) {
            System.out.println("\n" + ((NotificationMessage) message).getMessage());
        }
        System.out.print("\n>>> ");
    }

    public void close() {
        synchronized (this) { left = true; }
        connection.close();
    }

    public String help() {
        return "Gameplay commands: help, move from to, resign, leave, quit";
    }

    private String leave(String... params) {
        if (params.length != 0) { return "Expected: leave"; }
        try {
            connection.send(new UserGameCommand(UserGameCommand.CommandType.LEAVE, authToken, gameID));
        } catch (ResponseException e) {
            close();
            return "Connection lost. Left local gameplay, your server slot may still be occupied";
        }
        close();
        return "Left game";
    }

    public synchronized boolean hasLeft() { return left; }

    private synchronized String move(String... params) {
        if (color == null) { return "Observers cannot move"; }
        if (params.length != 2) { return "Expected: move from to"; }
        if (game == null) { return "Board is still loading. Try again in a moment"; }
        ChessPosition from = position(params[0]);
        ChessPosition to = position(params[1]);
        connection.send(new MakeMoveCommand(authToken, gameID, new ChessMove(from, to, null)));
        return "Move requested";
    }

    private ChessPosition position(String text) {
        if (!text.matches("[a-hA-H][1-8]")) { throw new IllegalArgumentException("Use a square such as e2"); }
        return new ChessPosition(text.charAt(1) - '0', Character.toLowerCase(text.charAt(0)) - 'a' + 1);
    }

    private String resign(String... params) {
        if (params.length != 0) { return "Expected: resign"; }
        if (color == null) { return "Observers cannot resign"; }
        confirmingResign = true;
        return "Resign this game? Type yes to confirm or no to cancel";
    }
}