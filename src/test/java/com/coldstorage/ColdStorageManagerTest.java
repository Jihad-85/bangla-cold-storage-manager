package com.coldstorage;

import com.coldstorage.model.CropBatch;
import com.coldstorage.model.PotatoBatch;
import com.coldstorage.model.VegetableBatch;
import com.coldstorage.service.ColdStorageManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ColdStorageManagerTest {

    @TempDir
    Path tempDir;

    @Test
    void testValidationRejectsZeroOrNegativeWeight() {
        assertThrows(IllegalArgumentException.class,
                () -> new PotatoBatch("B-101", "Karim", "01711000000", 0, "2026-12-06"));
        assertThrows(IllegalArgumentException.class,
                () -> new VegetableBatch("B-102", "Rahim", "01811000000", -50, "2026-12-06", "Onion"));
    }

    @Test
    void testPolymorphicRentAndCropType() {
        CropBatch potato = new PotatoBatch("B-101", "Karim", "01711000000", 100.0, "2026-12-06");
        CropBatch onion = new VegetableBatch("B-102", "Rahim", "01811000000", 100.0, "2026-12-06", "Onion");

        assertEquals("Potato (Alu)", potato.getCropType());
        assertEquals(600.0, potato.calculateRent(), 0.001);
        assertEquals(2, potato.getEstimatedSacks());

        assertEquals("Onion", onion.getCropType());
        assertEquals(750.0, onion.calculateRent(), 0.001);
        assertEquals(2, onion.getEstimatedSacks());
    }

    @Test
    void testCheckInCheckOutCapacityAndSearch() {
        Path csvPath = tempDir.resolve("test_storage.csv");
        ColdStorageManager manager = new ColdStorageManager(1000.0, csvPath);

        CropBatch p1 = new PotatoBatch(manager.getNextBatchId(), "Md. Karim", "01711", 600.0, "2026-12-06");
        manager.checkIn(p1);
        assertEquals(600.0, manager.getCurrentWeightKg(), 0.001);
        assertEquals(400.0, manager.getAvailableSpace(), 0.001);

        // Exceeding capacity should throw
        CropBatch tooBig = new VegetableBatch(manager.getNextBatchId(), "Salam", "01911", 500.0, "2026-12-06", "Carrot");
        assertThrows(IllegalArgumentException.class, () -> manager.checkIn(tooBig));

        CropBatch v1 = new VegetableBatch(manager.getNextBatchId(), "Fatema Begum", "01811", 300.0, "2026-12-06", "Tomato");
        manager.checkIn(v1);

        List<CropBatch> searchByName = manager.searchBatches("fatema");
        assertEquals(1, searchByName.size());
        assertEquals("B-102", searchByName.get(0).getBatchId());

        List<CropBatch> searchById = manager.searchBatches("B-101");
        assertEquals(1, searchById.size());
        assertEquals("Md. Karim", searchById.get(0).getFarmerName());

        CropBatch removed = manager.checkOut("B-101");
        assertNotNull(removed);
        assertEquals(300.0, manager.getCurrentWeightKg(), 0.001);
        assertEquals(700.0, manager.getAvailableSpace(), 0.001);
        assertEquals("B-103", manager.getNextBatchId());
    }

    @Test
    void testCsvAutoPersistenceReloadsSubclasses() {
        Path csvPath = tempDir.resolve("persist_test.csv");
        ColdStorageManager writerManager = new ColdStorageManager(10000.0, csvPath);

        writerManager.checkIn(new PotatoBatch("B-101", "Karim, Mia", "01712345678", 250.0, "2026-12-06"));
        writerManager.checkIn(new VegetableBatch("B-102", "Jamal Uddin", "01812345678", 120.5, "2026-12-06", "Onion"));

        // Load from disk into a brand new ColdStorageManager instance
        ColdStorageManager readerManager = new ColdStorageManager(10000.0, csvPath);
        List<CropBatch> loaded = readerManager.getStoredBatches();

        assertEquals(2, loaded.size());
        assertInstanceOf(PotatoBatch.class, loaded.get(0));
        assertInstanceOf(VegetableBatch.class, loaded.get(1));
        assertEquals("Karim, Mia", loaded.get(0).getFarmerName());
        assertEquals("Onion", loaded.get(1).getCropType());
        assertEquals(370.5, readerManager.getCurrentWeightKg(), 0.001);
        assertEquals(250.0 * 6.00 + 120.5 * 7.50, readerManager.getTotalExpectedRent(), 0.001);
    }

    @Test
    void testDefaultDataPathUsesUserHomeFolder() {
        ColdStorageManager defaultManager = new ColdStorageManager();
        Path expectedPath = Paths.get(
                System.getProperty("user.home"),
                ColdStorageManager.APP_DATA_FOLDER,
                ColdStorageManager.DEFAULT_CSV_FILE
        );
        assertEquals(expectedPath, defaultManager.getDataFilePath());
        assertTrue(Files.isDirectory(expectedPath.getParent()));
    }

    @Test
    void testSaveFailureThrowsClearErrorAndRollsBack() throws Exception {
        // Point dataFilePath to an existing directory so writing to it as a file fails with IOException
        Path invalidFilePath = tempDir.resolve("not_a_file");
        Files.createDirectories(invalidFilePath);

        ColdStorageManager manager = new ColdStorageManager(1000.0, invalidFilePath);
        CropBatch batch = new PotatoBatch("B-101", "Karim", "01711", 100.0, "2026-12-06");

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> manager.checkIn(batch));
        assertTrue(ex.getMessage().contains("Failed to save data to"));
        assertTrue(manager.getStoredBatches().isEmpty());
        assertEquals(0.0, manager.getCurrentWeightKg(), 0.001);
    }
}
