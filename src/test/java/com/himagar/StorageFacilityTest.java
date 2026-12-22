package com.himagar;

import com.himagar.exception.CapacityExceededException;
import com.himagar.exception.DuplicateLotException;
import com.himagar.exception.LotNotFoundException;
import com.himagar.model.CropEntry;
import com.himagar.model.PotatoLot;
import com.himagar.model.StoredCrop;
import com.himagar.model.VegetableLot;
import com.himagar.service.PriceList;
import com.himagar.service.StorageFacility;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class StorageFacilityTest {

    @TempDir
    Path tempDir;

    private static final LocalDate DAY = LocalDate.of(2026, 12, 10);

    private StorageFacility newFacility(double capacity) throws Exception {
        return new StorageFacility(capacity, tempDir.resolve("data.csv"));
    }

    @Test
    void rentUsesTheRightRatePerCrop() {
        StoredCrop potato = new PotatoLot("B-101", "Rahim", "01711111111", 100, DAY);
        StoredCrop onion = new VegetableLot("B-102", "Karim", "01822222222", 100, DAY, "Onion");
        assertEquals(600.0, potato.getTotalRent(), 0.001);
        assertEquals(750.0, onion.getTotalRent(), 0.001);
        assertEquals("750.00 BDT", onion.getFormattedRent()); // interface default method
        assertEquals("Onion", onion.cropLabel());
    }

    @Test
    void overloadedConstructorUsesToday() {
        assertEquals(LocalDate.now(), new PotatoLot("B-101", "Rahim", "01711111111", 10).getStoredOn());
    }

    @Test
    void sacksRoundUp() {
        assertEquals(3, new PotatoLot("B-101", "Rahim", "01711111111", 101, DAY).getSackCount());
        assertEquals(2, new PotatoLot("B-101", "Rahim", "01711111111", 100, DAY).getSackCount());
    }

    @Test
    void invalidDataIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new PotatoLot("B-101", "Rahim", "01711111111", 0, DAY));
        assertThrows(IllegalArgumentException.class, () -> new PotatoLot("B-101", " ", "01711111111", 10, DAY));
        assertThrows(IllegalArgumentException.class, () -> new PotatoLot("B-101", "Rahim", "abc", 10, DAY));
        assertThrows(IllegalArgumentException.class, () -> new VegetableLot("B-101", "Rahim", "01711111111", 10, DAY, ""));
    }

    @Test
    void equalsHashCodeAndCompareTo() {
        StoredCrop a = new PotatoLot("B-110", "Rahim", "01711111111", 10, DAY);
        StoredCrop b = new VegetableLot("b-110", "Karim", "01822222222", 20, DAY, "Onion");
        StoredCrop c = new PotatoLot("B-102", "Rahim", "01711111111", 10, DAY);
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertTrue(c.compareTo(a) < 0); // 102 before 110 (number order, not text order)
    }

    @Test
    void idsAreGeneratedInOrder() throws Exception {
        StorageFacility f = newFacility(10_000);
        assertEquals("B-101", f.nextLotId());
        f.checkIn(new PotatoLot(f.nextLotId(), "Rahim", "01711111111", 100, DAY));
        assertEquals("B-102", f.nextLotId());
    }

    @Test
    void capacityIsEnforced() throws Exception {
        StorageFacility f = newFacility(1_000);
        f.checkIn(new PotatoLot("B-101", "Rahim", "01711111111", 800, DAY));
        CapacityExceededException ex = assertThrows(CapacityExceededException.class,
                () -> f.checkIn(new PotatoLot("B-102", "Karim", "01822222222", 300, DAY)));
        assertEquals(200, ex.getFreeKg(), 0.001);
        assertEquals(200, f.getFreeSpaceKg(), 0.001);
    }

    @Test
    void duplicateIdIsRejected() throws Exception {
        StorageFacility f = newFacility(10_000);
        f.checkIn(new PotatoLot("B-101", "Rahim", "01711111111", 100, DAY));
        assertThrows(DuplicateLotException.class,
                () -> f.checkIn(new PotatoLot("b-101", "Karim", "01822222222", 100, DAY)));
    }

    @Test
    void searchSortAndCheckOut() throws Exception {
        StorageFacility f = newFacility(10_000);
        f.checkIn(new PotatoLot("B-101", "Rahim Mia", "01711111111", 100, DAY));
        f.checkIn(new VegetableLot("B-102", "Karim", "01822222222", 500, DAY, "Carrot"));

        assertEquals(1, f.search("rahim").size());
        assertEquals(1, f.search("carrot").size());
        assertEquals("B-102", f.search("", StoredCrop.BY_RENT_DESC).get(0).getLotId());
        assertEquals("B-102", f.search("", StoredCrop.BY_FARMER).get(0).getLotId());

        assertEquals("B-101", f.checkOut("B-101").getLotId());
        assertThrows(LotNotFoundException.class, () -> f.checkOut("B-999"));
        assertEquals(1, f.getLotCount());
    }

    @Test
    void reportsGroupByCrop() throws Exception {
        StorageFacility f = newFacility(10_000);
        f.checkIn(new PotatoLot("B-101", "Rahim", "01711111111", 100, DAY));
        f.checkIn(new PotatoLot("B-102", "Karim", "01822222222", 200, DAY));
        f.checkIn(new VegetableLot("B-103", "Nur", "01933333333", 40, DAY, "Onion"));
        Map<String, Double> rent = f.getRentByCrop();
        assertEquals(1800.0, rent.get("Potato (Alu)"), 0.001);
        assertEquals(300.0, rent.get("Onion"), 0.001);
    }

    @Test
    void dataSurvivesRestartEvenWithCommasInNames() throws Exception {
        Path file = tempDir.resolve("data.csv");
        StorageFacility first = new StorageFacility(10_000, file);
        first.checkIn(new PotatoLot("B-101", "Rahim, Jr.", "01711111111", 120.5, DAY));
        first.checkIn(new VegetableLot("B-102", "Karim \"Bhai\"", "01822222222", 60, DAY, "Tomato"));

        StorageFacility second = new StorageFacility(10_000, file);
        List<StoredCrop> lots = second.getAllLots();
        assertEquals(2, lots.size());
        assertEquals("Rahim, Jr.", lots.get(0).getFarmerName());
        assertEquals("Karim \"Bhai\"", lots.get(1).getFarmerName());
        assertEquals("Tomato", lots.get(1).cropLabel());
        assertEquals(120.5 * 6 + 60 * 7.5, second.getTotalRentDue(), 0.001);
        assertEquals("B-103", second.nextLotId());

        Files.writeString(file, Files.readString(file) + "GARBAGE,line\n");
        StorageFacility third = new StorageFacility(10_000, file);
        assertEquals(2, third.getAllLots().size());
        assertEquals(1, third.getSkippedOnLoad());
    }

    @Test
    void oneFarmerManyCropsAllOrNothing() throws Exception {
        StorageFacility f = newFacility(1_000);
        List<String> ids = f.nextLotIds(3);
        assertEquals("B-101", ids.get(0));
        assertEquals("B-103", ids.get(2));

        List<StoredCrop> crops = List.of(
                new CropEntry(true, "", 300, 6.00).toLot(ids.get(0), "Rahim", "01711111111", DAY),
                new CropEntry(false, "Onion", 200, 7.50).toLot(ids.get(1), "Rahim", "01711111111", DAY),
                new CropEntry(false, "Carrot", 100, 7.50).toLot(ids.get(2), "Rahim", "01711111111", DAY));
        f.checkIn(crops);
        assertEquals(3, f.getLotCount());
        assertEquals(300 * 6 + 200 * 7.5 + 100 * 7.5, f.getTotalRentDue(), 0.001);
        assertEquals(3, f.findByFarmer("01711111111").size());

        // 500 kg would fit alone, but together with 300 kg it does not: nothing is stored
        List<StoredCrop> tooMuch = List.of(
                new PotatoLot("B-104", "Karim", "01822222222", 300, DAY),
                new PotatoLot("B-105", "Karim", "01822222222", 200, DAY));
        assertThrows(CapacityExceededException.class, () -> f.checkIn(tooMuch));
        assertEquals(3, f.getLotCount());

        // the same ID twice in one list is a duplicate
        assertThrows(DuplicateLotException.class, () -> f.checkIn(List.of(
                new PotatoLot("B-106", "Nur", "01933333333", 10, DAY),
                new PotatoLot("B-106", "Nur", "01933333333", 10, DAY))));

        List<StoredCrop> back = f.checkOut(f.findByFarmer("01711111111"));
        assertEquals(3, back.size());
        assertEquals(0, f.getLotCount());
    }

    @Test
    void cropEntryValidatesAndPicksTheRightClass() {
        assertThrows(IllegalArgumentException.class, () -> new CropEntry(false, " ", 10, 7.5));
        assertThrows(IllegalArgumentException.class, () -> new CropEntry(true, "", 0, 6));
        assertThrows(IllegalArgumentException.class, () -> new CropEntry(true, "", 10, 0));
        assertTrue(new CropEntry(true, "", 10, 6).toLot("B-1", "A", "0171111111", DAY) instanceof PotatoLot);
        assertTrue(new CropEntry(false, "Onion", 10, 8).toLot("B-2", "A", "0171111111", DAY) instanceof VegetableLot);
        assertEquals(80.0, new CropEntry(false, "Onion", 10, 8).rent(), 0.001);
    }

    @Test
    void eachLotKeepsItsOwnRate() throws Exception {
        Path file = tempDir.resolve("data.csv");
        StorageFacility f = new StorageFacility(10_000, file);
        f.checkIn(new VegetableLot("B-101", "Rahim", "01711111111", 100, DAY, "Garlic", 9.00));
        f.checkIn(new PotatoLot("B-102", "Karim", "01822222222", 100, DAY));        // normal rate
        assertEquals(900.0, f.findById("B-101").getTotalRent(), 0.001);
        assertEquals(6.00, f.findById("B-102").rentPerKg(), 0.001);

        // the rate is saved in the file and comes back after a restart
        StorageFacility again = new StorageFacility(10_000, file);
        assertEquals(9.00, again.findById("B-101").rentPerKg(), 0.001);

        // a file from the older version (no rate column) still loads with the normal rates
        Files.writeString(file, "Type,LotID,Farmer,Phone,WeightKg,StoredOn,CropName\n"
                + "VEGETABLE,B-201,Nur,01933333333,10.0,2026-12-01,Onion\n");
        assertEquals(7.50, new StorageFacility(10_000, file).findById("B-201").rentPerKg(), 0.001);
    }

    @Test
    void priceListGivesRatesAndIsSaved() throws Exception {
        Path file = tempDir.resolve("prices.txt");
        PriceList prices = new PriceList(file);
        assertEquals(6.00, prices.priceFor("Potato (Alu)"), 0.001);
        assertEquals(7.50, prices.priceFor("Mango"), 0.001);           // not in the list -> Other crops

        Map<String, Double> changed = prices.getPrices();
        changed.put("Onion", 8.00);
        changed.put("Garlic", 10.00);
        prices.setPrices(changed);
        assertEquals(8.00, prices.priceFor("onion"), 0.001);           // upper/lower case does not matter

        PriceList reloaded = new PriceList(file);
        assertEquals(10.00, reloaded.priceFor("Garlic"), 0.001);

        Map<String, Double> broken = reloaded.getPrices();
        broken.remove(PriceList.OTHER);
        assertThrows(IllegalArgumentException.class, () -> reloaded.setPrices(broken));
    }
}
