package service;

import dataaccess.AuthDAO;
import dataaccess.DataAccessException;
import model.AuthData;
import service.exceptions.UnauthorizedException;

public class AuthService {
    private final AuthDAO authDAO;

    public AuthService(AuthDAO authDAO) {
        this.authDAO = authDAO;
    }

    public AuthData verifyAuth(String token) throws DataAccessException {
        if (token == null) { throw new UnauthorizedException(); }
        AuthData auth = authDAO.getAuth(token);
        if (auth == null) { throw new UnauthorizedException(); }
        return auth;
    }
}
