package com.himagar.exception;

/** Thrown when a lot ID is not in storage. */
public class LotNotFoundException extends StorageException {

    private final String lotId;

    public LotNotFoundException(String lotId) {
        super("Lot " + lotId + " was not found.");
        this.lotId = lotId;
    }

    public String getLotId() {
        return lotId;
    }
}
