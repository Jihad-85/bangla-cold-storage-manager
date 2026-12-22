package com.himagar.exception;

import java.util.Locale;

/** Thrown when a new lot does not fit in the remaining space. */
public class CapacityExceededException extends StorageException {

    private final double freeKg;
    private final double neededKg;

    public CapacityExceededException(double freeKg, double neededKg) {
        super(String.format(Locale.US, "Not enough space. Free: %,.2f kg, needed: %,.2f kg.", freeKg, neededKg));
        this.freeKg = freeKg;
        this.neededKg = neededKg;
    }

    public double getFreeKg()   { return freeKg; }
    public double getNeededKg() { return neededKg; }
}
