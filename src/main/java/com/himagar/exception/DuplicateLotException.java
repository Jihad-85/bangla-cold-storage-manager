package com.himagar.exception;

/** Thrown when a lot ID is already in storage. */
public class DuplicateLotException extends StorageException {

    private final String lotId;

    public DuplicateLotException(String lotId) {
        super("Lot ID " + lotId + " is already in storage.");
        this.lotId = lotId;
    }

    public String getLotId() {
        return lotId;
    }
}
