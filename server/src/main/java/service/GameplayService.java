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

}