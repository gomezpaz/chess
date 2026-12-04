package service;

import chess.*;
import dataaccess.*;
import model.*;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class GameplayServiceTest {
    private GameDAO gameDAO;
    private GameplayService gameplayService;
    private int id;

    @BeforeEach
    public void setup() throws DataAccessException {
        gameDAO = new MemoryGameDAO();
        AuthDAO authDAO = new MemoryAuthDAO();
        authDAO.createAuth(new AuthData("auth token", "santi"));
        gameplayService = new GameplayService(authDAO, gameDAO);
        id = gameDAO.createGame("a");
        gameDAO.updateGame(new GameData(id, "santi", "u", "a", new ChessGame()));
    }

    @Test
    @DisplayName("Leave Game Successful")
    public void leaveGameSuccessful() throws DataAccessException {
        gameplayService.leave("s", id);
        Assertions.assertEquals("santi", gameDAO.getGame(id).whiteUsername());

        gameplayService.leave("santi", id);
        GameData game = gameDAO.getGame(id);

        Assertions.assertNull(game.whiteUsername());
        Assertions.assertEquals("u", game.blackUsername());
        Assertions.assertFalse(game.game().isGameOver());
    }

    private ChessMove pawnMove() {
        return new ChessMove(new ChessPosition(2, 5), new ChessPosition(4, 5), null);
    }

    @Test
    @DisplayName("Move Wrong Player")
    public void moveWrongPlayer() throws DataAccessException {
        ChessGame before = new ChessGame(gameDAO.getGame(id).game());
        Assertions.assertThrows(DataAccessException.class, () -> gameplayService.makeMove("u", id, pawnMove()));
        Assertions.assertThrows(DataAccessException.class, () -> gameplayService.makeMove("s", id, pawnMove()));
        Assertions.assertEquals(before, gameDAO.getGame(id).game());
    }

    @Test
    @DisplayName("Move Successful")
    public void moveSuccessful() throws DataAccessException, InvalidMoveException {
        gameplayService.makeMove("santi", id, pawnMove());
        ChessGame game = gameDAO.getGame(id).game();
        Assertions.assertEquals(ChessGame.TeamColor.BLACK, game.getTeamTurn());
        Assertions.assertNull(game.getBoard().getPiece(new ChessPosition(2, 5)));
        Assertions.assertNotNull(game.getBoard().getPiece(new ChessPosition(4, 5)));
    }
}