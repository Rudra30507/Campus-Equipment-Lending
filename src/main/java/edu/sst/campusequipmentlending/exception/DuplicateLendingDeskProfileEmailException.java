package edu.sst.campusequipmentlending.exception;

public class DuplicateLendingDeskProfileEmailException extends RuntimeException {

    public DuplicateLendingDeskProfileEmailException(String email) {
        super("A lending desk profile with email '" + email + "' already exists");
    }

    public DuplicateLendingDeskProfileEmailException(String message, Throwable cause) {
        super(message, cause);
    }
}
