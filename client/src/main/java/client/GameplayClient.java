package client;

import chess.*;
import ui.BoardRenderer;
import websocket.messages.*;
import websocket.commands.UserGameCommand;
public class GameplayClient implements NotificationHandler {
    private final BoardRenderer board = new BoardRenderer();
    private final ChessGame.TeamColor color;
    private final String authToken;
    private final int gameID;
    private final WebSocketCommunicator connection;
    private ChessGame game;
    private boolean left;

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
        if (cmd.equals("leave")) { return leave(params); }
        if (cmd.equals("quit")) {
            close();
            return "quit";
        }
        return help();
    }

    @Override
    // Added for chess: the keyboard and socket threads share the board and left flag.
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
        return "Gameplay commands: help, leave, quit";
    }

    private String leave(String... params) {
        if (params.length != 0) { return "Expected: leave"; }
        try {
            connection.send(new UserGameCommand(UserGameCommand.CommandType.LEAVE, authToken, gameID));
        } catch (ResponseException e) {
            close();
            return "Conection lost. You left local gameplay, your server slot may still be occupied";
        }
        close();
        return "Left game";
    }

    public synchronized boolean hasLeft() { return left; }
}