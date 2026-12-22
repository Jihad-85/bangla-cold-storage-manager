package com.himagar.model;

import java.util.Locale;

/**
 * Anything the cold storage can charge rent for.
 *
 * INTERFACE: a contract with no state. A class that "implements Billable"
 * promises to provide getTotalRent(). A class can implement many interfaces
 * but extend only one class.
 */
public interface Billable {

    /** Total rent in BDT. Every implementing class must define this. */
    double getTotalRent();

    /**
     * DEFAULT METHOD (Java 8+): an interface method that already has a body.
     * Implementing classes get it for free and may override it.
     */
    default String getFormattedRent() {
        return String.format(Locale.US, "%,.2f BDT", getTotalRent());
    }
}
