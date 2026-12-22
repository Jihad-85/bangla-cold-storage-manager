package com.himagar.model;

import java.time.LocalDate;

/**
 * A lot of any other crop: onion, carrot, tomato, etc.
 *
 * INHERITANCE : extends StoredCrop and ADDS a new private field, cropName.
 * POLYMORPHISM: own defaultRatePerKg() (7.50 BDT) and its own label.
 * super KEYWORD: describe() reuses the parent version with super.describe().
 */
public class VegetableLot extends StoredCrop {

    public static final double RATE = 7.50;

    private final String cropName;

    /** Full constructor: the rate agreed for this lot. */
    public VegetableLot(String lotId, String farmerName, String phone, double weightKg,
                        LocalDate storedOn, String cropName, double ratePerKg) {
        super(lotId, farmerName, phone, weightKg, storedOn, ratePerKg); // must be the first line
        this.cropName = requireText(cropName, "Crop name");
    }

    /** Overloaded: no rate given -> the normal rate for other crops. */
    public VegetableLot(String lotId, String farmerName, String phone, double weightKg,
                        LocalDate storedOn, String cropName) {
        this(lotId, farmerName, phone, weightKg, storedOn, cropName, RATE);
    }

    /** Overloaded: stored today. */
    public VegetableLot(String lotId, String farmerName, String phone, double weightKg, String cropName) {
        this(lotId, farmerName, phone, weightKg, LocalDate.now(), cropName);
    }

    public String getCropName() {
        return cropName;
    }

    @Override
    public double defaultRatePerKg() {
        return RATE;
    }

    @Override
    public String cropLabel() {
        return cropName;
    }

    @Override
    public String typeCode() {
        return "VEGETABLE";
    }

    @Override
    public String extraDetail() {
        return cropName;
    }

    @Override
    public String describe() {
        return super.describe() + ", crop: " + cropName;
    }
}
