package com.himagar.exception;

/**
 * Base class for every problem the cold storage can report.
 *
 * CHECKED EXCEPTION: it extends Exception (not RuntimeException), so the compiler
 * forces callers to either catch it or declare "throws StorageException".
 * The more specific exceptions below EXTEND this one (exception hierarchy).
 */
public class StorageException extends Exception {

    public StorageException(String message) {
        super(message);
    }

    /** EXCEPTION CHAINING: keeps the original cause (e.g. an IOException). */
    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
