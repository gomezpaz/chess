package client;

import chess.*;
import ui.BoardRenderer;
import websocket.messages.*;
import websocket.commands.*;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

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
        if (cmd.equals("redraw")) { return redraw(params); }
        if (cmd.equals("highlight")) { return highlight(params); }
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
        return "Gameplay commands: help, redraw, highlight square, move from to (opt promotion), resign, leave, quit";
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
        if (params.length < 2 || params.length > 3) { return "Expected: move from to (opt promotion)"; }
        if (game == null) { return "Board is still loading. Try again in a moment"; }
        ChessPosition from = position(params[0]);
        ChessPosition to = position(params[1]);
        ChessPiece.PieceType promotion = null;
        if (params.length == 3) { promotion = promotion(params[2]); }
        ChessPiece piece = game.getBoard().getPiece(from);
        if (piece != null && piece.getPieceType() == ChessPiece.PieceType.PAWN
                && (to.getRow() == 1 || to.getRow() == 8) && promotion == null) {
            return "Choose promotion: move " + params[0] + " " + params[1] + " QUEEN, ROOK, BISHOP, or KNIGHT";
        }
        connection.send(new MakeMoveCommand(authToken, gameID, new ChessMove(from, to, promotion)));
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

    private synchronized String redraw(String... params) {
        if (params.length != 0) { return "Expected: redraw"; }
        if (game == null) { return "Board is still loading. Try again in a moment"; }
        board.draw(game.getBoard(), color != ChessGame.TeamColor.BLACK);
        return "";
    }

    private synchronized String highlight(String... params) {
        if (params.length != 1) { return "Expected: highlight square"; }
        if (game == null) { return "Board is still loading. Try again in a moment"; }
        ChessPosition position = position(params[0]);
        Set<ChessPosition> highlights = new HashSet<>();
        Collection<ChessMove> moves = game.validMoves(position);
        if (moves == null) { return "No piece on that square"; }
        highlights.add(position);
        for (ChessMove move : moves) { highlights.add(move.getEndPosition()); }
        board.draw(game.getBoard(), color != ChessGame.TeamColor.BLACK, highlights);
        return "";
    }

    private ChessPiece.PieceType promotion(String text) {
        if (text.equalsIgnoreCase("QUEEN")) { return ChessPiece.PieceType.QUEEN; }
        if (text.equalsIgnoreCase("ROOK")) { return ChessPiece.PieceType.ROOK; }
        if (text.equalsIgnoreCase("BISHOP")) { return ChessPiece.PieceType.BISHOP; }
        if (text.equalsIgnoreCase("KNIGHT")) { return ChessPiece.PieceType.KNIGHT; }
        throw new IllegalArgumentException("Choose QUEEN, ROOK, BISHOP or KNIGHT");
    }
}