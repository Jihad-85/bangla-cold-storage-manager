# 🥔 Himagar — Cold Storage Manager

A Java desktop application for managing farmers' crops in a Bangladeshi cold storage (*himagar*).
Check crops in, calculate storage rent in BDT, search the inventory, and check lots out with a printed-style receipt.
Available as a **web app** (phones and computers) and a **Java desktop app**.

![Java](https://img.shields.io/badge/Java-17%2B-orange) ![Swing](https://img.shields.io/badge/UI-Java%20Swing-blue) ![Maven](https://img.shields.io/badge/Build-Maven-red) ![Platform](https://img.shields.io/badge/Platform-Windows%20%7C%20macOS%20%7C%20Linux-lightgrey)

| Light mode | Dark mode |
|---|---|
| ![Light mode](docs/light.png) | ![Dark mode](docs/dark.png) |

![Bangla](docs/bangla.png)

---

## ▶️ Run it (one command)

```bash
cd ~/Downloads/bangla-cold-storage-manager
./run.sh
```

In VS Code you can also press **Cmd + Shift + B** (Windows: **Ctrl + Shift + B**). On Windows, double-click **`run.bat`**. Needs JDK 17+.

---

## 🌐 Use it online (no install)

**👉 [Open Himagar in your browser](https://jihad-85.github.io/bangla-cold-storage-manager/)**

Works on **Android, iPhone, Windows, macOS and Linux** in any modern browser.
To use it like an app, add it to your home screen:
- **Android (Chrome):** menu ⋮ → **Add to Home screen** / **Install app**
- **iPhone (Safari):** Share → **Add to Home Screen**

Data is saved in your own browser. Use **⬇ CSV** to download a copy.

---

## ⬇️ Desktop App (Download & Install)

### Windows Installer (Recommended — No Java needed)
1. Go to **[GitHub Releases](https://github.com/Jihad-85/bangla-cold-storage-manager/releases/latest)**.
2. Download **`HimagarManager-1.0.exe`** and run the installer.
3. It includes a built-in Java runtime, Start Menu entry, and Desktop shortcut.

### Build / Run as a JAR (Windows / macOS / Linux)
1. Install **Java 17 or newer** (free: [adoptium.net](https://adoptium.net)).
2. Build `target/HimagarManager.jar` with `mvn package`, then double-click it or run: `java -jar target/HimagarManager.jar`.

---

## ✨ Features

| Feature | Details |
|---|---|
| Crop check-in | Rent per kg comes from the price list (default: potato **6.00 BDT/kg**, other crops **7.50 BDT/kg**) |
| Price list | Set a different price for every crop and add new crops; the rate can also be changed for a single lot. Each lot keeps the rate it was stored at |
| Many crops at once | Enter the farmer once, add as many crops as needed, and store them together; each crop gets its own lot ID |
| Farmer check-out | Give back all of one farmer's lots together, with one combined receipt and totals |
| Auto Lot ID | `B-101`, `B-102`, `B-103` … generated automatically |
| Input validation | Rejects empty names, invalid phone numbers and zero/negative weight |
| Capacity limit | 10,000 kg facility, with a live progress bar of space used |
| Live search | Filter by farmer name, lot ID, phone or crop while typing |
| Check-out receipt | Weight, sacks (~50 kg *bosta*), rate and total rent; save as `.txt` or print |
| Sorting & reports | Sort by lot ID, highest rent or farmer name; per-crop weight and rent report |
| Summary dashboard | Lots stored, space used, free space and total rent at a glance |
| Auto save | Every change is saved to a CSV file and reloaded on the next start |
| Light / Dark mode | Switch theme with one click |
| English / বাংলা | Switch the whole app between English and Bangla with one click; the choice is remembered |

---

## 🛠️ Build from Source

Requires **JDK 17+** and **Maven 3.8+**.

```bash
git clone https://github.com/Jihad-85/bangla-cold-storage-manager.git
cd bangla-cold-storage-manager

mvn compile exec:java     # run the app
mvn test                  # run unit tests
mvn package               # build target/HimagarManager.jar
```

Windows `.exe` (PowerShell, uses `jpackage`):

```powershell
.\build-exe.ps1           # output: dist\HimagarManager-1.0.exe (or app-image if WiX is missing)
```

Data is stored at `~/HimagarManager/himagar_data.csv`, and the price list at `~/HimagarManager/himagar_prices.txt`.

---

## 📁 Project Structure

```
src/main/java/com/himagar/
├── model/
│   ├── Billable.java              interface: anything that has rent
│   ├── StoredCrop.java            abstract base class for every crop lot
│   ├── CropEntry.java             record: one crop before it gets a lot ID (factory method)
│   ├── PotatoLot.java             potato lot (6.00 BDT/kg)
│   └── VegetableLot.java          other crop lot (7.50 BDT/kg)
├── exception/
│   ├── StorageException.java      checked base exception
│   ├── CapacityExceededException.java
│   ├── DuplicateLotException.java
│   └── LotNotFoundException.java
├── repository/
│   ├── Repository.java            generic storage interface Repository<T>
│   └── CsvRepository.java         CSV file implementation
├── service/
│   ├── StorageFacility.java       check-in, check-out, search, sort, reports
│   └── PriceList.java             crop -> price per kg, saved in a text file
├── i18n/
│   └── Messages.java              English / Bangla text (ResourceBundle)
└── ui/
    ├── HimagarApp.java            main window, table model, main()
    ├── ReceiptDialog.java         receipt window (save as .txt / print)
    ├── PriceListDialog.java       window to edit the price list
    ├── Format.java                numbers, money and crop names for the screen
    └── ThemeManager.java          light / dark theme
src/main/resources/com/himagar/i18n/
├── messages.properties            English words
└── messages_bn.properties         Bangla words
src/test/java/com/himagar/
└── StorageFacilityTest.java       JUnit 5 tests
docs/
├── index.html                     web app (HTML + CSS + JavaScript)
├── manifest.webmanifest           lets phones install it like an app
└── sw.js                          works offline after the first visit
```

---

## 🧱 OOP & Java Concepts Used

| Concept | Where |
|---|---|
| **Encapsulation** | `private final` fields + getters in `StoredCrop`; validation in the constructor; `getAllLots()` returns a read-only copy |
| **Abstraction** | abstract class `StoredCrop` (abstract `rentPerKg()`, `cropLabel()`, `typeCode()`); interfaces `Billable` and `Repository<T>` |
| **Inheritance** | `PotatoLot` and `VegetableLot` extend `StoredCrop`; custom exceptions extend `StorageException`; `ReceiptDialog` extends `JDialog` |
| **Runtime polymorphism** | `defaultRatePerKg()`, `cropLabel()`, `typeCode()` and `describe()` answer differently for `PotatoLot` and `VegetableLot`; one `List<StoredCrop>` holds both types |
| **Compile-time polymorphism** | overloaded constructors (`PotatoLot`, `StorageFacility`) and methods (`checkOut(String)` / `checkOut(StoredCrop)`, `search(...)`) |
| **Interfaces & default methods** | `Billable.getFormattedRent()` |
| **Overriding `Object` methods** | `equals()`, `hashCode()`, `toString()` in `StoredCrop` |
| **`this` / `super`** | constructor chaining with `this(...)`, `super(...)`, `super.describe()` |
| **`static` / `final`** | constants (`RATE`, `KG_PER_SACK`), static counter `getObjectsCreated()` |
| **Exception handling** | custom checked exceptions, exception chaining, try-with-resources, checked vs unchecked |
| **Generics** | `Repository<T>`, `LoadResult<T>` |
| **Collections & sorting** | `ArrayList`, `TreeMap`, `Comparable` (natural order), `Comparator` lambdas |
| **Streams & lambdas** | `search()`, `getRentByCrop()` (`groupingBy`), `getUsedKg()` |
| **File I/O** | `CsvRepository` (BufferedReader/Writer), receipt saved as `.txt` |
| **GUI & events** | Swing, lambdas, anonymous `DocumentListener`, nested `LotTableModel extends AbstractTableModel` |
| **Internationalization (i18n)** | `Messages` loads `messages.properties` or `messages_bn.properties` with `ResourceBundle` + `Locale`; the choice is saved with `java.util.prefs.Preferences` |
| **Records & factory method** | `CropEntry` is a Java `record` with a compact constructor; `toLot()` builds a `PotatoLot` or `VegetableLot` |
| **All-or-nothing updates** | `checkIn(List)` and `checkOut(List)` check every lot first and undo everything if saving fails |
| **Composition / loose coupling** | `StorageFacility` *has-a* `Repository<StoredCrop>`, injected through the constructor |

---

## 👥 Authors

1. **Jihadul Islam** — CSE, Daffodil International University · GitHub: [@Jihad-85](https://github.com/Jihad-85)
2. **Kashab Saha** — CSE, Daffodil International University · GitHub: [@kashab04](https://github.com/kashab04)
