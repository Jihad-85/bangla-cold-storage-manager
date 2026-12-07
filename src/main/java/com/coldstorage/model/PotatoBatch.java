package com.coldstorage.model;

/**
 * Represents a batch of Potatoes (Alu) stored in the cold storage facility.
 *
 * <p>OOP Pillars Demonstrated:
 * <ul>
 *   <li><b>Inheritance:</b> Extends {@link CropBatch} and reuses all common fields,
 *       getters, validation, and CSV base formatting.</li>
 *   <li><b>Polymorphism:</b> Overrides {@link #getCropType()} and {@link #calculateRent()}
 *       with the standard Bangladeshi potato storage rate of 6.00 BDT/kg.</li>
 * </ul>
 */
public class PotatoBatch extends CropBatch {

    /** Standard Bangladesh cold storage rent for potatoes: 6.00 BDT per kg. */
    public static final double RATE_PER_KG = 6.00;

    /**
     * Creates a new PotatoBatch.
     *
     * @param batchId     Unique batch ID (e.g., "B-101")
     * @param farmerName  Name of the farmer
     * @param phone       Contact phone number
     * @param weightKg    Weight in kg (must be > 0)
     * @param checkInDate Check-in date string
     */
    public PotatoBatch(String batchId, String farmerName, String phone, double weightKg, String checkInDate) {
        super(batchId, farmerName, phone, weightKg, checkInDate);
    }

    @Override
    public String getCropType() {
        return "Potato (Alu)";
    }

    @Override
    public double calculateRent() {
        return getWeightKg() * RATE_PER_KG;
    }

    @Override
    public String toCsvRow() {
        return "POTATO," + super.toCsvRow() + "," + escapeCsv(getCropType());
    }
}
