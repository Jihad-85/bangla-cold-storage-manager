package com.coldstorage.service;

import com.coldstorage.model.CropBatch;
import com.coldstorage.model.PotatoBatch;
import com.coldstorage.model.VegetableBatch;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Service class managing cold storage inventory, capacity tracking, search,
 * and automatic CSV file persistence.
 *
 * <p>Notice how this class works with {@link CropBatch} references polymorphically:
 * whether a batch is a {@link PotatoBatch} or a {@link VegetableBatch}, the manager
 * stores it in a single {@code ArrayList<CropBatch>} and calls {@code calculateRent()}
 * and {@code toCsvRow()} without needing separate lists.
 */
public class ColdStorageManager {

    public static final double DEFAULT_MAX_CAPACITY_KG = 10000.0;
    public static final String APP_DATA_FOLDER = "BanglaColdStorageManager";
    public static final String DEFAULT_CSV_FILE = "cold_storage_data.csv";
    private static final String CSV_HEADER = "Category,BatchID,FarmerName,Phone,WeightKg,CheckInDate,CropName";

    private final ArrayList<CropBatch> storedBatches;
    private final double maxCapacityKg;
    private final Path dataFilePath;
    private double currentWeightKg;

    /**
     * Creates a ColdStorageManager with the default 10,000 kg capacity and
     * loads any existing records from {@code <user.home>/BanglaColdStorageManager/cold_storage_data.csv}.
     */
    public ColdStorageManager() {
        this(DEFAULT_MAX_CAPACITY_KG, getDefaultDataFilePath());
    }

    /**
     * Resolves the CSV file path inside the user's home directory so saving works
     * even when the application is installed in a read-only folder like Program Files.
     */
    private static Path getDefaultDataFilePath() {
        File appFolder = new File(System.getProperty("user.home"), APP_DATA_FOLDER);
        if (!appFolder.exists() && !appFolder.mkdirs()) {
            throw new IllegalStateException(
                    "Could not create data folder at: " + appFolder.getAbsolutePath());
        }
        return appFolder.toPath().resolve(DEFAULT_CSV_FILE);
    }

    /**
     * Creates a ColdStorageManager with custom capacity and CSV file path.
     * Useful for testing or custom configurations.
     */
    public ColdStorageManager(double maxCapacityKg, Path dataFilePath) {
        if (maxCapacityKg <= 0) {
            throw new IllegalArgumentException("Maximum capacity must be greater than 0 kg.");
        }
        this.storedBatches = new ArrayList<>();
        this.maxCapacityKg = maxCapacityKg;
        this.dataFilePath = dataFilePath;
        this.currentWeightKg = 0.0;

        loadFromCsv();
    }

    /**
     * Checks a new crop batch into the cold storage and saves to CSV.
     *
     * @param batch The crop batch to store
     * @throws IllegalArgumentException if the batch is null, duplicate ID, or exceeds capacity
     */
    public void checkIn(CropBatch batch) {
        if (batch == null) {
            throw new IllegalArgumentException("Crop batch cannot be null.");
        }

        // Prevent duplicate Batch IDs
        for (CropBatch existing : storedBatches) {
            if (existing.getBatchId().equalsIgnoreCase(batch.getBatchId())) {
                throw new IllegalArgumentException("Batch ID '" + batch.getBatchId() + "' already exists.");
            }
        }

        // Ensure adding this batch will not exceed cold storage capacity
        if (currentWeightKg + batch.getWeightKg() > maxCapacityKg) {
            throw new IllegalArgumentException(String.format(
                    "Not enough storage space! Available: %.2f kg, Requested: %.2f kg.",
                    getAvailableSpace(), batch.getWeightKg()));
        }

        storedBatches.add(batch);
        currentWeightKg += batch.getWeightKg();
        try {
            saveToCsv();
        } catch (RuntimeException e) {
            // Keep in-memory state consistent if disk persistence fails
            storedBatches.remove(storedBatches.size() - 1);
            currentWeightKg = Math.max(0.0, currentWeightKg - batch.getWeightKg());
            throw e;
        }
    }

    /**
     * Checks out (removes) a crop batch by its Batch ID and updates the CSV file.
     *
     * @param batchId ID of the batch to remove
     * @return The removed {@link CropBatch}, or {@code null} if no matching batch was found
     */
    public CropBatch checkOut(String batchId) {
        if (batchId == null || batchId.trim().isEmpty()) {
            return null;
        }

        String targetId = batchId.trim();
        for (int i = 0; i < storedBatches.size(); i++) {
            CropBatch batch = storedBatches.get(i);
            if (batch.getBatchId().equalsIgnoreCase(targetId)) {
                storedBatches.remove(i);
                currentWeightKg = Math.max(0.0, currentWeightKg - batch.getWeightKg());
                try {
                    saveToCsv();
                } catch (RuntimeException e) {
                    // Restore batch in memory if disk persistence fails
                    storedBatches.add(i, batch);
                    currentWeightKg += batch.getWeightKg();
                    throw e;
                }
                return batch;
            }
        }
        return null;
    }

    /**
     * Searches stored batches by farmer name or batch ID (case-insensitive).
     *
     * @param query Search text; if blank or null, returns all stored batches
     * @return List of matching {@link CropBatch} objects
     */
    public ArrayList<CropBatch> searchBatches(String query) {
        if (query == null || query.trim().isEmpty()) {
            return new ArrayList<>(storedBatches);
        }

        String keyword = query.trim().toLowerCase();
        ArrayList<CropBatch> matches = new ArrayList<>();
        for (CropBatch batch : storedBatches) {
            boolean matchesId = batch.getBatchId().toLowerCase().contains(keyword);
            boolean matchesFarmer = batch.getFarmerName().toLowerCase().contains(keyword);
            if (matchesId || matchesFarmer) {
                matches.add(batch);
            }
        }
        return matches;
    }

    /**
     * Returns a copy of all currently stored batches to preserve encapsulation.
     */
    public ArrayList<CropBatch> getStoredBatches() {
        return new ArrayList<>(storedBatches);
    }

    public double getMaxCapacityKg() {
        return maxCapacityKg;
    }

    public double getCurrentWeightKg() {
        return currentWeightKg;
    }

    public double getAvailableSpace() {
        return Math.max(0.0, maxCapacityKg - currentWeightKg);
    }

    public Path getDataFilePath() {
        return dataFilePath;
    }

    /**
     * Calculates total expected rent across all stored batches using polymorphism.
     */
    public double getTotalExpectedRent() {
        double total = 0.0;
        for (CropBatch batch : storedBatches) {
            total += batch.calculateRent();
        }
        return total;
    }

    /**
     * Generates the next unique sequential Batch ID (e.g., "B-101", "B-102").
     */
    public String getNextBatchId() {
        int maxNumber = 100;
        for (CropBatch batch : storedBatches) {
            String id = batch.getBatchId();
            if (id.startsWith("B-")) {
                try {
                    int num = Integer.parseInt(id.substring(2));
                    if (num > maxNumber) {
                        maxNumber = num;
                    }
                } catch (NumberFormatException ignored) {
                    // Ignore non-numeric custom IDs
                }
            }
        }
        return "B-" + (maxNumber + 1);
    }

    // --- CSV File Persistence ---

    /**
     * Saves all currently stored batches to the CSV file.
     * Throws a clear error if the folder cannot be created or the file cannot be written.
     */
    private void saveToCsv() {
        try {
            Path parent = dataFilePath.toAbsolutePath().getParent();
            if (parent != null) {
                File parentDir = parent.toFile();
                if (!parentDir.exists() && !parentDir.mkdirs()) {
                    throw new IOException("Could not create folder: " + parentDir.getAbsolutePath());
                }
            }
            try (BufferedWriter writer = Files.newBufferedWriter(dataFilePath, StandardCharsets.UTF_8)) {
                writer.write(CSV_HEADER);
                writer.newLine();
                for (CropBatch batch : storedBatches) {
                    writer.write(batch.toCsvRow());
                    writer.newLine();
                }
            }
        } catch (IOException e) {
            String message = "Failed to save data to " + dataFilePath.toAbsolutePath() + ": " + e.getMessage();
            System.err.println(message);
            throw new IllegalStateException(message, e);
        }
    }

    /**
     * Loads stored batches from the CSV file on startup if the file exists.
     */
    private void loadFromCsv() {
        if (!Files.exists(dataFilePath)) {
            return;
        }

        storedBatches.clear();
        currentWeightKg = 0.0;

        try (BufferedReader reader = Files.newBufferedReader(dataFilePath, StandardCharsets.UTF_8)) {
            String line;
            boolean isFirstLine = true;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                if (isFirstLine && line.startsWith("Category,")) {
                    isFirstLine = false;
                    continue;
                }
                isFirstLine = false;

                CropBatch batch = parseBatchFromCsvLine(line);
                if (batch != null) {
                    storedBatches.add(batch);
                    currentWeightKg += batch.getWeightKg();
                }
            }
        } catch (IOException e) {
            System.err.println("Warning: Could not load CSV data from " + dataFilePath + ": " + e.getMessage());
        }
    }

    /**
     * Parses a single CSV row back into the appropriate CropBatch subclass.
     */
    private CropBatch parseBatchFromCsvLine(String line) {
        List<String> cols = splitCsvLine(line);
        if (cols.size() < 7) {
            return null;
        }

        try {
            String category = cols.get(0).trim();
            String batchId = cols.get(1).trim();
            String farmerName = cols.get(2).trim();
            String phone = cols.get(3).trim();
            double weightKg = Double.parseDouble(cols.get(4).trim());
            String checkInDate = cols.get(5).trim();
            String cropName = cols.get(6).trim();

            if ("POTATO".equalsIgnoreCase(category)) {
                return new PotatoBatch(batchId, farmerName, phone, weightKg, checkInDate);
            } else {
                return new VegetableBatch(batchId, farmerName, phone, weightKg, checkInDate, cropName);
            }
        } catch (IllegalArgumentException e) {
            System.err.println("Skipping invalid CSV row: " + line + " (" + e.getMessage() + ")");
            return null;
        }
    }

    /**
     * Splits a CSV line while respecting quoted fields containing commas or escaped quotes.
     */
    private static List<String> splitCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (inQuotes) {
                if (ch == '"') {
                    // Two consecutive quotes inside a quoted field represent a literal quote
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(ch);
                }
            } else {
                if (ch == '"') {
                    inQuotes = true;
                } else if (ch == ',') {
                    fields.add(current.toString());
                    current.setLength(0);
                } else {
                    current.append(ch);
                }
            }
        }
        fields.add(current.toString());
        return fields;
    }
}
