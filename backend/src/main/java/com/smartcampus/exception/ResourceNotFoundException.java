package com.smartcampus.exception;

/**
 * Exception levee lorsqu'une ressource demandee est introuvable (404 Not Found).
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}

