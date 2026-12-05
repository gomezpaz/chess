package service.exceptions;
import dataaccess.DataAccessException;

public class BadRequestException extends DataAccessException {
    public BadRequestException() {
        super("bad request");
    }
}
