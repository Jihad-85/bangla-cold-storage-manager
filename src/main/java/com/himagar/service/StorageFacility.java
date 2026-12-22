package com.himagar.service;

import com.himagar.exception.CapacityExceededException;
import com.himagar.exception.DuplicateLotException;
import com.himagar.exception.LotNotFoundException;
import com.himagar.exception.StorageException;
import com.himagar.model.StoredCrop;
import com.himagar.repository.CsvRepository;
import com.himagar.repository.Repository;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * The cold storage itself: holds every lot, checks capacity, searches, reports,
 * and saves after each change.
 *
 * POLYMORPHISM : one List<StoredCrop> holds PotatoLot and VegetableLot objects together.
 * COMPOSITION  : the facility HAS-A Repository (it does not inherit from it).
 * LOOSE COUPLING: it depends on the Repository interface, not on CsvRepository,
 *                 so a different storage can be passed in (dependency injection).
 */
public class StorageFacility {

    public static final double DEFAULT_CAPACITY_KG = 10_000.0;
    private static final String ID_PREFIX = "B-";
    private static final int FIRST_ID_NUMBER = 101;

    private final List<StoredCrop> lots = new ArrayList<>();
    private final double capacityKg;
    private final Repository<StoredCrop> repository;
    private final int skippedOnLoad;

    /** Default setup: 10,000 kg, data in <home>/HimagarManager/himagar_data.csv */
    public StorageFacility() throws StorageException {
        this(DEFAULT_CAPACITY_KG, new CsvRepository(defaultDataFile()));
    }

    /** OVERLOADED constructor: convenient for tests, takes a file path. */
    public StorageFacility(double capacityKg, Path dataFile) throws StorageException {
        this(capacityKg, new CsvRepository(dataFile));
    }

    /** Main constructor: any Repository can be injected here. */
    public StorageFacility(double capacityKg, Repository<StoredCrop> repository) throws StorageException {
        if (capacityKg <= 0) {
            throw new IllegalArgumentException("Capacity must be more than 0 kg.");
        }
        this.capacityKg = capacityKg;
        this.repository = repository;
        Repository.LoadResult<StoredCrop> result = repository.loadAll();
        this.lots.addAll(result.getItems());
        this.skippedOnLoad = result.getSkipped();
    }

    public static Path defaultDataFile() {
        return Paths.get(System.getProperty("user.home"), "HimagarManager", "himagar_data.csv");
    }

    public static Path defaultPriceFile() {
        return defaultDataFile().resolveSibling("himagar_prices.txt");
    }

    // ------------------------------------------------------------- commands

    /** Stores one new lot. Each problem has its own exception type. */
    public void checkIn(StoredCrop lot)
            throws DuplicateLotException, CapacityExceededException, StorageException {
        if (lot == null) {
            throw new IllegalArgumentException("Nothing to store.");
        }
        checkIn(List.of(lot));
    }

    /**
     * OVERLOADED: stores several lots together (one farmer, many crops).
     * ALL OR NOTHING: every lot is checked first; if one fails, none is stored.
     */
    public void checkIn(List<StoredCrop> newLots)
            throws DuplicateLotException, CapacityExceededException, StorageException {
        if (newLots == null || newLots.isEmpty()) {
            throw new IllegalArgumentException("Nothing to store.");
        }
        Set<StoredCrop> seen = new HashSet<>(); // uses equals() + hashCode()
        double totalKg = 0;
        for (StoredCrop lot : newLots) {
            if (lots.contains(lot) || !seen.add(lot)) {
                throw new DuplicateLotException(lot.getLotId());
            }
            totalKg += lot.getWeightKg();
        }
        if (totalKg > getFreeSpaceKg()) {
            throw new CapacityExceededException(getFreeSpaceKg(), totalKg);
        }
        lots.addAll(newLots);
        try {
            repository.saveAll(lots);
        } catch (StorageException e) {
            lots.subList(lots.size() - newLots.size(), lots.size()).clear(); // undo all
            throw e;
        }
    }

    /** Removes a lot by its ID and returns it. */
    public StoredCrop checkOut(String lotId) throws LotNotFoundException, StorageException {
        StoredCrop lot = findById(lotId);
        if (lot == null) {
            throw new LotNotFoundException(lotId);
        }
        return checkOut(lot);
    }

    /** METHOD OVERLOADING: same name, different parameter type (compile-time polymorphism). */
    public StoredCrop checkOut(StoredCrop lot) throws LotNotFoundException, StorageException {
        return checkOut(List.of(lot)).get(0);
    }

    /** OVERLOADED: gives back several lots together, all or nothing. */
    public List<StoredCrop> checkOut(List<StoredCrop> toRemove) throws LotNotFoundException, StorageException {
        for (StoredCrop lot : toRemove) {
            if (!lots.contains(lot)) {
                throw new LotNotFoundException(lot.getLotId());
            }
        }
        List<StoredCrop> before = new ArrayList<>(lots);
        lots.removeAll(toRemove);
        try {
            repository.saveAll(lots);
        } catch (StorageException e) {
            lots.clear();
            lots.addAll(before); // undo
            throw e;
        }
        return new ArrayList<>(toRemove);
    }

    // -------------------------------------------------------------- queries

    public StoredCrop findById(String lotId) {
        if (lotId == null) {
            return null;
        }
        for (StoredCrop lot : lots) {
            if (lot.getLotId().equalsIgnoreCase(lotId.trim())) {
                return lot;
            }
        }
        return null;
    }

    /** Search by farmer, lot ID, phone or crop. Results in natural (ID) order. */
    public List<StoredCrop> search(String text) {
        return search(text, Comparator.naturalOrder());
    }

    /** OVERLOADED search with a custom sort order (Comparator). */
    public List<StoredCrop> search(String text, Comparator<StoredCrop> order) {
        String q = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        return lots.stream()
                .filter(lot -> q.isEmpty()
                        || lot.getFarmerName().toLowerCase(Locale.ROOT).contains(q)
                        || lot.getLotId().toLowerCase(Locale.ROOT).contains(q)
                        || lot.getPhone().contains(q)
                        || lot.cropLabel().toLowerCase(Locale.ROOT).contains(q))
                .sorted(order)
                .collect(Collectors.toList());
    }

    /** Next free ID: B-101, B-102, ... (one more than the highest used). */
    public String nextLotId() {
        int highest = FIRST_ID_NUMBER - 1;
        for (StoredCrop lot : lots) {
            String id = lot.getLotId().toUpperCase(Locale.ROOT);
            if (id.startsWith(ID_PREFIX)) {
                try {
                    highest = Math.max(highest, Integer.parseInt(id.substring(ID_PREFIX.length())));
                } catch (NumberFormatException ignored) {
                    // custom ID that is not a number: skip it
                }
            }
        }
        return ID_PREFIX + (highest + 1);
    }

    /** Several new IDs in a row, e.g. B-104, B-105, B-106 for a farmer with three crops. */
    public List<String> nextLotIds(int count) {
        int first = Integer.parseInt(nextLotId().substring(ID_PREFIX.length()));
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            ids.add(ID_PREFIX + (first + i));
        }
        return ids;
    }

    /** Every lot of the same farmer (matched by phone number), in ID order. */
    public List<StoredCrop> findByFarmer(String phone) {
        return lots.stream()
                .filter(lot -> lot.getPhone().equals(phone))
                .sorted()
                .collect(Collectors.toList());
    }

    /** Read-only copy, so outside code cannot change the real list (encapsulation). */
    public List<StoredCrop> getAllLots() {
        List<StoredCrop> copy = new ArrayList<>(lots);
        Collections.sort(copy); // uses compareTo()
        return Collections.unmodifiableList(copy);
    }

    /** Report: total rent per crop, using streams and a sorted Map. */
    public Map<String, Double> getRentByCrop() {
        return lots.stream().collect(Collectors.groupingBy(
                StoredCrop::cropLabel, TreeMap::new, Collectors.summingDouble(StoredCrop::getTotalRent)));
    }

    /** Report: total weight per crop. */
    public Map<String, Double> getWeightByCrop() {
        return lots.stream().collect(Collectors.groupingBy(
                StoredCrop::cropLabel, TreeMap::new, Collectors.summingDouble(StoredCrop::getWeightKg)));
    }

    public int getLotCount() {
        return lots.size();
    }

    public double getUsedKg() {
        return lots.stream().mapToDouble(StoredCrop::getWeightKg).sum();
    }

    public double getFreeSpaceKg() {
        return Math.max(0, capacityKg - getUsedKg());
    }

    public double getCapacityKg() {
        return capacityKg;
    }

    /** Every lot answers getTotalRent() in its own way (runtime polymorphism). */
    public double getTotalRentDue() {
        double total = 0;
        for (StoredCrop lot : lots) {
            total += lot.getTotalRent();
        }
        return total;
    }

    public int getSkippedOnLoad() {
        return skippedOnLoad;
    }
}
