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
}