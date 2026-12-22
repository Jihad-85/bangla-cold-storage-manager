package com.himagar.model;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.Locale;
import java.util.Objects;

/**
 * Abstract parent of every crop lot kept in the cold storage (himagar).
 *
 * ABSTRACTION  : abstract class + abstract methods rentPerKg(), cropLabel(), typeCode().
 *                It cannot be instantiated with "new StoredCrop(...)".
 * ENCAPSULATION: every field is private final; the constructor validates data;
 *                outside code can only read values through getters.
 * INTERFACES   : implements Billable (rent) and Comparable (natural sort order).
 */
public abstract class StoredCrop implements Billable, Comparable<StoredCrop> {

    /** CONSTANT: static (one copy for the whole class) + final (cannot change). */
    public static final double KG_PER_SACK = 50.0;

    /** STATIC FIELD: shared by all objects, counts how many lots were ever created. */
    private static int objectsCreated = 0;

    /** Ready-made sort orders, written as lambdas (functional interface Comparator). */
    public static final Comparator<StoredCrop> BY_RENT_DESC =
            Comparator.comparingDouble(StoredCrop::getTotalRent).reversed();
    public static final Comparator<StoredCrop> BY_FARMER =
            Comparator.comparing(lot -> lot.getFarmerName().toLowerCase(Locale.ROOT));

    private final String lotId;
    private final String farmerName;
    private final String phone;
    private final double weightKg;
    private final LocalDate storedOn;
    private final double ratePerKg;   // the rate agreed at check-in; a later price change does not touch it

    /** PROTECTED constructor: only subclasses can call it, through super(...). */
    protected StoredCrop(String lotId, String farmerName, String phone, double weightKg, LocalDate storedOn,
                         double ratePerKg) {
        this.lotId = requireText(lotId, "Lot ID");
        this.farmerName = requireText(farmerName, "Farmer name");
        this.phone = requireText(phone, "Phone number");
        if (!this.phone.matches("[0-9+\\- ]{6,20}")) {
            throw new IllegalArgumentException("Phone number can contain only digits, +, - and spaces.");
        }
        if (Double.isNaN(weightKg) || weightKg <= 0) {
            throw new IllegalArgumentException("Weight must be more than 0 kg.");
        }
        if (storedOn == null) {
            throw new IllegalArgumentException("Storage date is required.");
        }
        if (Double.isNaN(ratePerKg) || ratePerKg <= 0) {
            throw new IllegalArgumentException("Rate must be more than 0 BDT/kg.");
        }
        this.weightKg = weightKg;
        this.storedOn = storedOn;
        this.ratePerKg = ratePerKg;
        objectsCreated++;
    }

    /** Trims text and throws if it is empty. protected static: usable by subclasses. */
    protected static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " cannot be empty.");
        }
        return value.trim();
    }

    /** STATIC METHOD: called on the class, e.g. StoredCrop.getObjectsCreated(). */
    public static int getObjectsCreated() {
        return objectsCreated;
    }

    // ---------------------------------------------------------------- getters
    public String getLotId()       { return lotId; }
    public String getFarmerName()  { return farmerName; }
    public String getPhone()       { return phone; }
    public double getWeightKg()    { return weightKg; }
    public LocalDate getStoredOn() { return storedOn; }

    /** Number of 50 kg sacks (bosta), rounded up. */
    public int getSackCount() {
        return (int) Math.ceil(weightKg / KG_PER_SACK);
    }

    /** The rate this lot was stored at (BDT per kg). final: no subclass can change how it is read. */
    public final double rentPerKg() {
        return ratePerKg;
    }

    /** Same formula for every crop: weight x the lot's own agreed rate. */
    @Override
    public double getTotalRent() {
        return weightKg * ratePerKg;
    }

    // ------------------------------------------------------- abstract methods
    /**
     * The crop type's normal rate when no other rate is given.
     * RUNTIME POLYMORPHISM: PotatoLot answers 6.00, VegetableLot answers 7.50.
     */
    public abstract double defaultRatePerKg();

    /** Name shown to the user, e.g. "Potato (Alu)" or "Onion". */
    public abstract String cropLabel();

    /** Short code saved in the CSV so we know which subclass to rebuild. */
    public abstract String typeCode();

    /** Extra detail saved in the CSV (for vegetables: the crop name). Subclasses may override. */
    public String extraDetail() {
        return "";
    }

    /** One-line summary. Subclasses override it and reuse it with super.describe(). */
    public String describe() {
        return String.format(Locale.US, "%s, %s, %,.2f kg, %s",
                lotId, farmerName, weightKg, getFormattedRent());
    }

    // ------------------------------------------- methods overridden from Object
    /** Two lots are the same lot if they have the same ID (case-insensitive). */
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof StoredCrop)) {
            return false;
        }
        return lotId.equalsIgnoreCase(((StoredCrop) other).lotId);
    }

    /** Must agree with equals(): equal objects give equal hash codes. */
    @Override
    public int hashCode() {
        return Objects.hash(lotId.toUpperCase(Locale.ROOT));
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[" + describe() + "]";
    }

    /** NATURAL ORDER (Comparable): B-101 before B-102 before B-110. */
    @Override
    public int compareTo(StoredCrop other) {
        int byNumber = Integer.compare(idNumber(lotId), idNumber(other.lotId));
        return byNumber != 0 ? byNumber : lotId.compareToIgnoreCase(other.lotId);
    }

    private static int idNumber(String id) {
        String digits = id.replaceAll("\\D", "");
        try {
            return digits.isEmpty() ? Integer.MAX_VALUE : Integer.parseInt(digits);
        } catch (NumberFormatException tooLong) {
            return Integer.MAX_VALUE;
        }
    }
}
