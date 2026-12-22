package com.himagar.model;

import java.time.LocalDate;

/**
 * A lot of potatoes (alu).
 *
 * INHERITANCE : "PotatoLot IS-A StoredCrop". Reuses all fields and checks via super(...).
 * POLYMORPHISM: overrides defaultRatePerKg(), cropLabel() and typeCode().
 * OVERLOADING : three constructors with different parameter lists.
 */
public class PotatoLot extends StoredCrop {

    public static final double RATE = 6.00;
    public static final String LABEL = "Potato (Alu)";

    /** Full constructor: the rate agreed for this lot. */
    public PotatoLot(String lotId, String farmerName, String phone, double weightKg, LocalDate storedOn,
                     double ratePerKg) {
        super(lotId, farmerName, phone, weightKg, storedOn, ratePerKg);
    }

    /** CONSTRUCTOR OVERLOADING + CHAINING: no rate given -> the normal potato rate. */
    public PotatoLot(String lotId, String farmerName, String phone, double weightKg, LocalDate storedOn) {
        this(lotId, farmerName, phone, weightKg, storedOn, RATE);
    }

    /** No date given -> today. */
    public PotatoLot(String lotId, String farmerName, String phone, double weightKg) {
        this(lotId, farmerName, phone, weightKg, LocalDate.now());
    }

    @Override
    public double defaultRatePerKg() {
        return RATE;
    }

    @Override
    public String cropLabel() {
        return LABEL;
    }

    @Override
    public String typeCode() {
        return "POTATO";
    }
}
