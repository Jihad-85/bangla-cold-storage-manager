# Bangla Cold Storage Manager

A beginner-friendly Java 17+ desktop application built with **Java Swing** and **FlatLaf** to manage agricultural harvests (potatoes, onions, carrots, tomatoes, etc.) stored by farmers in a Bangladeshi cold storage facility.

---

## Download & Install (Windows)
1. Go to the **Releases** section on the right side of this GitHub repository page.
2. Download **`BanglaColdStorageManager-1.0.exe`** from the latest release assets.
3. Run the installer/executable—it includes a built-in Java runtime, so teammates do not need to install Java or Maven separately.

---

## Features
- **Farmer Crop Check-In:** Store Potatoes (`6.00 BDT/kg`) or Other Sensitive Crops (`7.50 BDT/kg`) with automatic Batch ID generation (`B-101`, `B-102`, ...), input validation, and capacity enforcement (`10,000 kg` default).
- **Live Inventory Table & Search:** Instantly filter stored batches by **Farmer Name** or **Batch ID**, view estimated `~50 kg` sacks (*bosta*), and see calculated rent in BDT.
- **Check-Out & Receipt:** Remove a selected batch and generate a formatted **Check-Out Receipt** dialog showing weight, sacks, rate, and total rent due.
- **Automatic CSV Persistence:** All stored batches are automatically saved to `cold_storage_data.csv` inside `<user.home>\BanglaColdStorageManager\` after every check-in or check-out and reloaded on startup.
- **Light & Dark Mode:** Switch seamlessly between `FlatLightLaf` and `FlatDarkLaf` from the header toggle button.

---

## Prerequisites
- **Java JDK 17 or newer** (includes `jpackage` for building the Windows `.exe`)
- **Apache Maven 3.8+** (automatically downloads FlatLaf and JUnit)

---

## 1. How to Run the App
From the project root directory, run:

```bash
mvn compile exec:java
```

To run the unit tests:

```bash
mvn test
```

---

## 2. How to Build the Windows `.exe`
Run the PowerShell packaging script from the project root:

```powershell
.\build-exe.ps1
```

This compiles the project, packages a runnable Fat JAR via `maven-shade-plugin`, and runs `jpackage --type app-image` to produce a standalone Windows application inside:

```text
dist\BanglaColdStorageManager\BanglaColdStorageManager.exe
```

---

## 3. OOP Lab Defense Guide (4 Pillars Breakdown)

| OOP Pillar | Where It Is Implemented | How to Explain It |
|---|---|---|
| **Encapsulation** | `CropBatch` (`batchId`, `farmerName`, `phone`, `weightKg`, `checkInDate`), `VegetableBatch` (`cropName`), `ColdStorageManager` (`storedBatches`, `currentWeightKg`) | Fields are declared `private` so outside classes cannot modify them directly or set invalid states (like negative weight). Access is controlled through constructors with validation and public getters (`getWeightKg()`, `getStoredBatches()` returning a copy). |
| **Abstraction** | `CropBatch` (`public abstract class CropBatch`) | `CropBatch` defines the general concept of a stored harvest without committing to a single pricing rule. It declares `public abstract String getCropType()` and `public abstract double calculateRent()`, forcing every concrete crop subclass to provide its own implementation. |
| **Inheritance** | `PotatoBatch extends CropBatch` and `VegetableBatch extends CropBatch` | Both subclasses reuse the common fields, validation logic, getters, `getEstimatedSacks()`, and base `toCsvRow()` implementation from `CropBatch` via `super(...)` and `super.toCsvRow()`, avoiding duplicated code. |
| **Polymorphism** | `PotatoBatch` & `VegetableBatch` overriding `getCropType()`, `calculateRent()`, and `toCsvRow()`, used in `ColdStorageManager` & `ColdStorageGUI` | `ColdStorageManager` holds one `ArrayList<CropBatch>` containing both `PotatoBatch` and `VegetableBatch` objects. Calling `batch.calculateRent()` or `batch.getCropType()` at runtime automatically invokes the subclass-specific rate (`6.00 BDT/kg` for potatoes vs `7.50 BDT/kg` for vegetables). |
