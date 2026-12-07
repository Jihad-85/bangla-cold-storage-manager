package com.coldstorage.model;

/**
 * Abstract base class representing any agricultural crop batch stored in the facility.
 *
 * <p>OOP Pillars Demonstrated:
 * <ul>
 *   <li><b>Abstraction:</b> Defines the common blueprint for all stored crops and declares
 *       abstract methods ({@link #getCropType()} and {@link #calculateRent()}) that subclasses
 *       must implement.</li>
 *   <li><b>Encapsulation:</b> Keeps all fields {@code private} and enforces validation rules
 *       inside the constructor so invalid data (like zero or negative weight) cannot exist.</li>
 * </ul>
 */
public abstract class CropBatch {

    // Standard Bangladeshi cold storage sack weight (~50 kg per bosta)
    public static final double STANDARD_SACK_WEIGHT_KG = 50.0;

    // Private fields (Encapsulation) - accessed only through public getters
    private final String batchId;
    private final String farmerName;
    private final String phone;
    private final double weightKg;
    private final String checkInDate;

    /**
     * Constructs a new CropBatch with strict validation on required fields and weight.
     *
     * @param batchId     Unique batch identifier (e.g., "B-101")
     * @param farmerName  Full name of the farmer
     * @param phone       Farmer's contact phone number
     * @param weightKg    Weight of the crop in kilograms (must be greater than 0)
     * @param checkInDate Date the batch entered cold storage (YYYY-MM-DD)
     */
    public CropBatch(String batchId, String farmerName, String phone, double weightKg, String checkInDate) {
        if (batchId == null || batchId.trim().isEmpty()) {
            throw new IllegalArgumentException("Batch ID cannot be empty.");
        }
        if (farmerName == null || farmerName.trim().isEmpty()) {
            throw new IllegalArgumentException("Farmer name cannot be empty.");
        }
        if (phone == null || phone.trim().isEmpty()) {
            throw new IllegalArgumentException("Phone number cannot be empty.");
        }
        if (weightKg <= 0) {
            throw new IllegalArgumentException("Weight must be greater than 0 kg.");
        }
        if (checkInDate == null || checkInDate.trim().isEmpty()) {
            throw new IllegalArgumentException("Check-in date cannot be empty.");
        }

        this.batchId = batchId.trim();
        this.farmerName = farmerName.trim();
        this.phone = phone.trim();
        this.weightKg = weightKg;
        this.checkInDate = checkInDate.trim();
    }

    // --- Public Getters (Encapsulation) ---

    public String getBatchId() {
        return batchId;
    }

    public String getFarmerName() {
        return farmerName;
    }

    public String getPhone() {
        return phone;
    }

    public double getWeightKg() {
        return weightKg;
    }

    public String getCheckInDate() {
        return checkInDate;
    }

    /**
     * Estimates the number of standard 50 kg sacks ("bosta") needed for this batch.
     *
     * @return Estimated sack count rounded up to the nearest whole sack
     */
    public int getEstimatedSacks() {
        return (int) Math.ceil(weightKg / STANDARD_SACK_WEIGHT_KG);
    }

    // --- Abstract Methods (Abstraction) ---

    /**
     * Returns the display name of the crop (e.g., "Potato (Alu)" or "Onion").
     */
    public abstract String getCropType();

    /**
     * Calculates total cold storage rent in Bangladeshi Taka (BDT).
     * Each subclass applies its own per-kg storage rate.
     */
    public abstract double calculateRent();

    // --- CSV Serialization ---

    /**
     * Converts the common fields of this crop batch into a CSV row fragment.
     * Subclasses extend this via {@code super.toCsvRow()} to include their specific type.
     *
     * @return CSV-safe string of common batch fields
     */
    public String toCsvRow() {
        return String.join(",",
                escapeCsv(batchId),
                escapeCsv(farmerName),
                escapeCsv(phone),
                String.valueOf(weightKg),
                escapeCsv(checkInDate)
        );
    }

    /**
     * Wraps a CSV value in quotes if it contains commas, quotes, or newlines.
     */
    protected static String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
