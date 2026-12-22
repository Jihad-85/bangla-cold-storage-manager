package com.himagar.repository;

import com.himagar.exception.StorageException;
import com.himagar.model.PotatoLot;
import com.himagar.model.StoredCrop;
import com.himagar.model.VegetableLot;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Saves crop lots to a CSV file.
 *
 * IMPLEMENTS the generic interface Repository with T = StoredCrop.
 * FILE I/O with try-with-resources: the reader/writer is closed automatically.
 */
public class CsvRepository implements Repository<StoredCrop> {

    private static final String HEADER = "Type,LotID,Farmer,Phone,WeightKg,StoredOn,CropName,RatePerKg";

    private final Path file;

    public CsvRepository(Path file) {
        this.file = file;
    }

    public Path getFile() {
        return file;
    }

    @Override
    public void saveAll(List<StoredCrop> lots) throws StorageException {
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            // write to a temp file first, then swap: a crash never leaves half a file
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            try (BufferedWriter out = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                out.write(HEADER);
                out.newLine();
                for (StoredCrop lot : lots) {
                    out.write(toLine(lot));
                    out.newLine();
                }
            }
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new StorageException("Could not save data to " + file, e); // exception chaining
        }
    }

    @Override
    public LoadResult<StoredCrop> loadAll() throws StorageException {
        List<StoredCrop> lots = new ArrayList<>();
        int skipped = 0;
        if (!Files.exists(file)) {
            return new LoadResult<>(lots, 0);
        }
        try (BufferedReader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            in.readLine(); // header
            String line;
            while ((line = in.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                try {
                    lots.add(fromCells(parseLine(line)));
                } catch (RuntimeException badLine) {
                    skipped++; // one broken line must not stop the whole app
                }
            }
        } catch (IOException e) {
            throw new StorageException("Could not read data from " + file, e);
        }
        return new LoadResult<>(lots, skipped);
    }

    private static String toLine(StoredCrop lot) {
        return String.join(",",
                lot.typeCode(),
                escape(lot.getLotId()),
                escape(lot.getFarmerName()),
                escape(lot.getPhone()),
                String.valueOf(lot.getWeightKg()),
                lot.getStoredOn().toString(),
                escape(lot.extraDetail()),
                String.valueOf(lot.rentPerKg()));
    }

    /** The saved type code decides which subclass object to create. */
    private static StoredCrop fromCells(List<String> c) {
        if (c.size() < 7) {
            throw new IllegalArgumentException("Not enough columns");
        }
        double weight = Double.parseDouble(c.get(4));
        LocalDate date = LocalDate.parse(c.get(5));
        boolean hasRate = c.size() > 7 && !c.get(7).isBlank(); // files from the older version have no rate
        switch (c.get(0)) {
            case "POTATO":
                double potatoRate = hasRate ? Double.parseDouble(c.get(7)) : PotatoLot.RATE;
                return new PotatoLot(c.get(1), c.get(2), c.get(3), weight, date, potatoRate);
            case "VEGETABLE":
                double cropRate = hasRate ? Double.parseDouble(c.get(7)) : VegetableLot.RATE;
                return new VegetableLot(c.get(1), c.get(2), c.get(3), weight, date, c.get(6), cropRate);
            default:
                throw new IllegalArgumentException("Unknown type: " + c.get(0));
        }
    }

    static String escape(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    /** Splits one CSV line, respecting "quoted, values". */
    static List<String> parseLine(String line) {
        List<String> cells = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (inQuotes) {
                if (ch == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    cell.append('"');
                    i++;
                } else if (ch == '"') {
                    inQuotes = false;
                } else {
                    cell.append(ch);
                }
            } else if (ch == '"') {
                inQuotes = true;
            } else if (ch == ',') {
                cells.add(cell.toString());
                cell.setLength(0);
            } else {
                cell.append(ch);
            }
        }
        cells.add(cell.toString());
        return cells;
    }
}
