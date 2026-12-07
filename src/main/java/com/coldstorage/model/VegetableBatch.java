package com.coldstorage.model;

/**
 * Represents a batch of sensitive vegetables or other crops (e.g., Onion, Carrot, Tomato).
 *
 * <p>OOP Pillars Demonstrated:
 * <ul>
 *   <li><b>Inheritance:</b> Extends {@link CropBatch} and adds a specialized {@code cropName} field.</li>
 *   <li><b>Encapsulation:</b> Keeps {@code cropName} private and validates it in the constructor.</li>
 *   <li><b>Polymorphism:</b> Overrides {@link #getCropType()} and {@link #calculateRent()}
 *       using the sensitive-crop storage rate of 7.50 BDT/kg.</li>
 * </ul>
 */
public class VegetableBatch extends CropBatch {

    /** Sensitive-crop storage rent for vegetables/other crops: 7.50 BDT per kg. */
    public static final double RATE_PER_KG = 7.50;

    private final String cropName;

    /**
     * Creates a new VegetableBatch.
     *
     * @param batchId     Unique batch ID (e.g., "B-102")
     * @param farmerName  Name of the farmer
     * @param phone       Contact phone number
     * @param weightKg    Weight in kg (must be > 0)
     * @param checkInDate Check-in date string
     * @param cropName    Specific crop name (e.g., "Onion", "Carrot", "Tomato")
     */
    public VegetableBatch(String batchId, String farmerName, String phone, double weightKg,
                          String checkInDate, String cropName) {
        super(batchId, farmerName, phone, weightKg, checkInDate);
        if (cropName == null || cropName.trim().isEmpty()) {
            throw new IllegalArgumentException("Crop name cannot be empty for vegetable/other batches.");
        }
        this.cropName = cropName.trim();
    }

    public String getCropName() {
        return cropName;
    }

    @Override
    public String getCropType() {
        return cropName;
    }

    @Override
    public double calculateRent() {
        return getWeightKg() * RATE_PER_KG;
    }

    @Override
    public String toCsvRow() {
        return "VEGETABLE," + super.toCsvRow() + "," + escapeCsv(cropName);
    }
}
