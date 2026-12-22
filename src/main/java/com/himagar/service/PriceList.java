package com.himagar.service;

import com.himagar.exception.StorageException;
import com.himagar.model.PotatoLot;
import com.himagar.model.VegetableLot;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The storage's price list: crop name -> rent per kg (BDT).
 *
 * A crop that is not in the list uses the "Other crops" price.
 * Saved in a small text file, one line per crop:  Onion=8.0
 */
public class PriceList {

    public static final String OTHER = "Other crops";

    private final Map<String, Double> prices = new LinkedHashMap<>(); // keeps the order crops were added
    private final Path file;

    public PriceList(Path file) throws StorageException {
        this.file = file;
        if (Files.exists(file)) {
            load();
        } else {
            setDefaults();
        }
    }

    /** First-time list. Every price can be changed later from the app. */
    private void setDefaults() {
        prices.put(PotatoLot.LABEL, PotatoLot.RATE);
        prices.put(OTHER, VegetableLot.RATE);
        prices.put("Onion", VegetableLot.RATE);
        prices.put("Carrot", VegetableLot.RATE);
        prices.put("Tomato", VegetableLot.RATE);
    }

    /** Price for a crop. Name match ignores upper/lower case. Unknown crop -> "Other crops" price. */
    public double priceFor(String cropName) {
        for (Map.Entry<String, Double> e : prices.entrySet()) {
            if (e.getKey().equalsIgnoreCase(cropName.trim())) {
                return e.getValue();
            }
        }
        return prices.get(OTHER);
    }

    /** "onion" -> "Onion" if the list has it, so the same crop is always written the same way. */
    public String nameFor(String cropName) {
        for (String name : prices.keySet()) {
            if (name.equalsIgnoreCase(cropName.trim())) {
                return name;
            }
        }
        return cropName.trim();
    }

    /** A copy, so outside code cannot change the real map (encapsulation). */
    public Map<String, Double> getPrices() {
        return new LinkedHashMap<>(prices);
    }

    /** Replaces the whole list and saves it. Potato and "Other crops" must stay in the list. */
    public void setPrices(Map<String, Double> newPrices) throws StorageException {
        if (!newPrices.containsKey(PotatoLot.LABEL) || !newPrices.containsKey(OTHER)) {
            throw new IllegalArgumentException("Potato and Other crops must stay in the price list.");
        }
        for (double price : newPrices.values()) {
            if (price <= 0) {
                throw new IllegalArgumentException("Rate must be more than 0 BDT/kg.");
            }
        }
        prices.clear();
        prices.putAll(newPrices);
        save();
    }

    private void load() throws StorageException {
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                int eq = line.lastIndexOf('=');
                if (eq > 0) {
                    prices.put(line.substring(0, eq).trim(), Double.parseDouble(line.substring(eq + 1).trim()));
                }
            }
        } catch (IOException | NumberFormatException e) {
            throw new StorageException("Could not read the price list " + file, e);
        }
        // the two required entries are always there, even if the file lost them
        prices.putIfAbsent(PotatoLot.LABEL, PotatoLot.RATE);
        prices.putIfAbsent(OTHER, VegetableLot.RATE);
    }

    private void save() throws StorageException {
        List<String> lines = new ArrayList<>();
        for (Map.Entry<String, Double> e : prices.entrySet()) {
            lines.add(e.getKey() + "=" + e.getValue());
        }
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new StorageException("Could not save the price list " + file, e);
        }
    }
}
