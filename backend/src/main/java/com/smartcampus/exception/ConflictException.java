package com.smartcampus.exception;

/**
 * Exception levee lors d'un conflit d'unicite ou de contrainte metier (409 Conflict).
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}

