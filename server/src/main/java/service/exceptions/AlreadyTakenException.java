package service.exceptions;
import dataaccess.DataAccessException;

public class AlreadyTakenException extends DataAccessException {
    public AlreadyTakenException() {
        super("already taken");
    }
}
