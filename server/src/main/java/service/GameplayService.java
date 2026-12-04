package service;

import chess.*;
import dataaccess.*;
import model.GameData;

public class GameplayService {
    private final AuthService authService;
    private final GameDAO gameDAO;

    public GameplayService(AuthDAO authDAO, GameDAO gameDAO) {
        authService = new AuthService(authDAO);
        this.gameDAO = gameDAO;
    }

    public String username(String authToken) throws DataAccessException {
        return authService.verifyAuth(authToken).username();
    }

    public GameData getGame(Integer gameID) throws DataAccessException {
        if (gameID == null) { throw new DataAccessException("Game not found"); }
        GameData game = gameDAO.getGame(gameID);
        if (game == null) { throw new DataAccessException("Game not found"); }
        return game;
    }

    public ChessGame.TeamColor color(GameData game, String username) {
        if (username.equals(game.whiteUsername())) { return ChessGame.TeamColor.WHITE; }
        if (username.equals(game.blackUsername())) { return ChessGame.TeamColor.BLACK; }
        return null;
    }

    public void leave(String username, Integer gameID) throws DataAccessException {
        GameData data = getGame(gameID);
        String white = username.equals(data.whiteUsername()) ? null : data.whiteUsername();
        String black = username.equals(data.blackUsername()) ? null : data.blackUsername();
        gameDAO.updateGame(new GameData(data.gameID(), white, black, data.gameName(), data.game()));
    }

    public GameData makeMove(String username, Integer gameID, ChessMove move)
            throws DataAccessException, InvalidMoveException {
        GameData data = getGame(gameID);
        requireActive(data);
        ChessGame.TeamColor color = color(data, username);
        if (color == null) { throw new DataAccessException("Observers cannot move"); }
        if (color != data.game().getTeamTurn()) { throw new DataAccessException("Not your turn"); }
        if (move == null || move.getStartPosition() == null || move.getEndPosition() == null) {
            throw new DataAccessException("Choose a start and end square");
        }
        if (!move.getStartPosition().isValid() || !move.getEndPosition().isValid()) {
            throw new DataAccessException("Square must be on the board");
        }
        ChessGame game = new ChessGame(data.game());
        game.makeMove(move);
        ChessGame.TeamColor next = game.getTeamTurn();
        game.setGameOver(game.isInCheckmate(next) || game.isInStalemate(next));
        GameData updated = new GameData(data.gameID(), data.whiteUsername(),
                data.blackUsername(), data.gameName(), game);
        gameDAO.updateGame(updated);
        return updated;
    }

    private void requireActive(GameData data) throws DataAccessException {
        ChessGame game = data.game();
        ChessGame.TeamColor turn = game.getTeamTurn();
        if (game.isGameOver() || game.isInCheckmate(turn) || game.isInStalemate(turn)) {
            throw new DataAccessException("Game is over");
        }
    }

    public void resign(String username, Integer gameID) throws DataAccessException {
        GameData data = getGame(gameID);
        requireActive(data);
        if (color(data, username) == null) { throw new DataAccessException("Observers cannot resign"); }
        ChessGame game = new ChessGame(data.game());
        game.setGameOver(true);
        gameDAO.updateGame(new GameData(data.gameID(), data.whiteUsername(),
                data.blackUsername(), data.gameName(), game));
    }

    public String status(GameData data) {
        ChessGame game = data.game();
        ChessGame.TeamColor turn = game.getTeamTurn();
        String username = turn == ChessGame.TeamColor.WHITE ? data.whiteUsername() : data.blackUsername();
        String player = username == null ? turn.toString() : username;
        if (game.isInCheckmate(turn)) { return player + " is in checkmate"; }
        if (game.isInStalemate(turn)) { return "Game ended in stalemate"; }
        if (game.isInCheck(turn)) { return player + " is in check"; }
        return null;
    }
}