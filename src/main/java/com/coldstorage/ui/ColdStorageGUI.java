package com.coldstorage.ui;

import com.coldstorage.model.CropBatch;
import com.coldstorage.model.PotatoBatch;
import com.coldstorage.model.VegetableBatch;
import com.coldstorage.service.ColdStorageManager;
import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.net.URL;
import java.time.LocalDate;
import java.util.List;

/**
 * Main Swing + FlatLaf graphical user interface for Bangla Cold Storage Manager.
 *
 * <p>Layout structure:
 * <ul>
 *   <li><b>Top (Header):</b> Application title, live capacity progress bar, and Light/Dark theme toggle.</li>
 *   <li><b>Left Panel:</b> Check-In form for storing new Potato or Vegetable/Other crop batches.</li>
 *   <li><b>Center Panel:</b> Live search bar and non-editable inventory {@link JTable}.</li>
 *   <li><b>Bottom Bar:</b> Total stored weight, total expected rent, and Check-Out button.</li>
 * </ul>
 */
public class ColdStorageGUI extends JFrame {

    private static final String OPTION_POTATO = "Potato - 6.00 BDT/kg";
    private static final String OPTION_OTHER = "Other Crop - 7.50 BDT/kg";
    private static final Font DEFAULT_UI_FONT = new Font("Segoe UI", Font.PLAIN, 14);
    private static final int INPUT_FIELD_HEIGHT = 34;

    private final ColdStorageManager manager;
    private boolean darkMode = false;

    // Header components
    private JProgressBar capacityBar;
    private JButton themeToggleButton;

    // Left check-in form components
    private JComboBox<String> categoryCombo;
    private JTextField cropNameField;
    private JTextField farmerNameField;
    private JTextField phoneField;
    private JTextField weightField;
    private JLabel nextIdLabel;

    // Center inventory table components
    private JTextField searchField;
    private DefaultTableModel tableModel;
    private JTable inventoryTable;

    // Bottom summary components
    private JLabel totalWeightLabel;
    private JLabel totalRentLabel;

    public ColdStorageGUI() {
        this.manager = new ColdStorageManager();

        setTitle("Bangla Cold Storage Manager");

        // Load custom window and taskbar icon (/icon.jpg with fallback to /icon.png)
        URL iconUrl = ColdStorageGUI.class.getResource("/icon.jpg");
        if (iconUrl == null) {
            iconUrl = ColdStorageGUI.class.getResource("/icon.png");
        }
        if (iconUrl != null) {
            setIconImage(new ImageIcon(iconUrl).getImage());
        }

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1180, 700);
        setMinimumSize(new Dimension(1000, 600));
        setLocationRelativeTo(null);

        initComponents();
        refreshAll();
    }

    /**
     * Builds and lays out all panels inside the main window.
     */
    private void initComponents() {
        JPanel rootPanel = new JPanel(new BorderLayout(14, 14));
        rootPanel.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        rootPanel.add(buildHeaderPanel(), BorderLayout.NORTH);
        rootPanel.add(buildCheckInPanel(), BorderLayout.WEST);
        rootPanel.add(buildInventoryPanel(), BorderLayout.CENTER);
        rootPanel.add(buildBottomBar(), BorderLayout.SOUTH);

        setContentPane(rootPanel);
    }

    /**
     * Header: App title, live storage capacity progress bar, and Light/Dark toggle.
     */
    private JPanel buildHeaderPanel() {
        JPanel header = new JPanel(new BorderLayout(16, 8));
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UIManager.getColor("Component.borderColor")),
                BorderFactory.createEmptyBorder(0, 0, 12, 0)
        ));

        // Left: Title and subtitle
        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        JLabel titleLabel = new JLabel("Bangla Cold Storage Manager");
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 25f));
        JLabel subtitleLabel = new JLabel("Farmer Harvest Inventory & Rent System (BDT)");
        subtitleLabel.setFont(subtitleLabel.getFont().deriveFont(14f));
        subtitleLabel.putClientProperty(FlatClientProperties.STYLE, "foreground: $Label.disabledForeground");
        titleBox.add(titleLabel);
        titleBox.add(subtitleLabel);

        // Center: Live storage capacity bar
        JPanel capacityBox = new JPanel(new BorderLayout(6, 4));
        JLabel capacityCaption = new JLabel("Facility Storage Capacity");
        capacityCaption.setFont(capacityCaption.getFont().deriveFont(Font.BOLD, 14f));
        capacityBar = new JProgressBar(0, 100);
        capacityBar.setStringPainted(true);
        capacityBar.setPreferredSize(new Dimension(320, 30));
        capacityBox.add(capacityCaption, BorderLayout.NORTH);
        capacityBox.add(capacityBar, BorderLayout.CENTER);

        // Right: Theme toggle button
        themeToggleButton = new JButton("Dark Mode");
        themeToggleButton.setFocusPainted(false);
        themeToggleButton.setPreferredSize(new Dimension(130, 36));
        themeToggleButton.addActionListener(e -> toggleTheme());

        JPanel rightControls = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(0, 12, 0, 0);
        rightControls.add(capacityBox, gbc);
        gbc.gridx = 1;
        rightControls.add(themeToggleButton, gbc);

        header.add(titleBox, BorderLayout.WEST);
        header.add(rightControls, BorderLayout.EAST);
        return header;
    }

    /**
     * Left Panel: Crop batch Check-In form with validation.
     */
    private JPanel buildCheckInPanel() {
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setPreferredSize(new Dimension(330, 0));
        formPanel.setBorder(BorderFactory.createTitledBorder("New Crop Check-In"));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 10, 6, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        gbc.gridx = 0;

        int row = 0;

        // Next Batch ID indicator
        nextIdLabel = new JLabel("Next Batch ID: " + manager.getNextBatchId());
        nextIdLabel.setFont(nextIdLabel.getFont().deriveFont(Font.BOLD, 14.5f));
        gbc.gridy = row++;
        formPanel.add(nextIdLabel, gbc);

        // Category dropdown
        gbc.gridy = row++;
        formPanel.add(new JLabel("Crop Category:"), gbc);

        categoryCombo = new JComboBox<>(new String[]{OPTION_POTATO, OPTION_OTHER});
        categoryCombo.setPreferredSize(new Dimension(0, INPUT_FIELD_HEIGHT));
        categoryCombo.addActionListener(e -> updateCropNameFieldState());
        gbc.gridy = row++;
        formPanel.add(categoryCombo, gbc);

        // Crop Name field (disabled automatically when Potato is selected)
        gbc.gridy = row++;
        formPanel.add(new JLabel("Crop Name:"), gbc);

        cropNameField = createInputField("e.g., Onion, Carrot, Tomato");
        gbc.gridy = row++;
        formPanel.add(cropNameField, gbc);

        // Farmer Name field
        gbc.gridy = row++;
        formPanel.add(new JLabel("Farmer Name:"), gbc);

        farmerNameField = createInputField("e.g., Md. Karim Mia");
        gbc.gridy = row++;
        formPanel.add(farmerNameField, gbc);

        // Phone Number field
        gbc.gridy = row++;
        formPanel.add(new JLabel("Phone Number:"), gbc);

        phoneField = createInputField("e.g., 01712-345678");
        gbc.gridy = row++;
        formPanel.add(phoneField, gbc);

        // Weight (kg) field
        gbc.gridy = row++;
        formPanel.add(new JLabel("Weight (kg):"), gbc);

        weightField = createInputField("e.g., 500");
        gbc.gridy = row++;
        formPanel.add(weightField, gbc);

        // Primary blue Store Crop Batch button
        JButton storeButton = new JButton("Store Crop Batch");
        storeButton.setPreferredSize(new Dimension(0, 42));
        storeButton.putClientProperty(FlatClientProperties.STYLE,
                "background: #1D6FE8; foreground: #FFFFFF; font: bold +1; arc: 8; borderWidth: 0;");
        storeButton.addActionListener(e -> handleStoreBatch());

        gbc.gridy = row++;
        gbc.insets = new Insets(14, 10, 6, 10);
        formPanel.add(storeButton, gbc);

        // Push form fields cleanly to the top
        gbc.gridy = row;
        gbc.weighty = 1.0;
        formPanel.add(Box.createVerticalGlue(), gbc);

        // Initialize field state for default selection (Potato)
        updateCropNameFieldState();
        return formPanel;
    }

    /**
     * Center Panel: Live search bar + non-editable inventory JTable.
     */
    private JPanel buildInventoryPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 10));

        // Top search bar
        JPanel searchBar = new JPanel(new BorderLayout(8, 0));
        JLabel searchLabel = new JLabel("Search Inventory:");
        searchLabel.setFont(searchLabel.getFont().deriveFont(Font.BOLD, 14f));

        searchField = createInputField("Type Farmer Name or Batch ID to filter...");
        searchField.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                refreshTable();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                refreshTable();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                refreshTable();
            }
        });

        searchBar.add(searchLabel, BorderLayout.WEST);
        searchBar.add(searchField, BorderLayout.CENTER);

        // Non-editable JTable
        String[] columns = {
                "Batch ID", "Crop", "Farmer", "Phone",
                "Weight (kg)", "Sacks (~50kg)", "Rent (BDT)", "Date"
        };
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        inventoryTable = new JTable(tableModel);
        inventoryTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        inventoryTable.setRowHeight(34);
        inventoryTable.getTableHeader().setReorderingAllowed(false);
        inventoryTable.setShowHorizontalLines(true);

        // Right-align numeric columns for readability
        DefaultTableCellRenderer rightRenderer = new DefaultTableCellRenderer();
        rightRenderer.setHorizontalAlignment(SwingConstants.RIGHT);
        inventoryTable.getColumnModel().getColumn(4).setCellRenderer(rightRenderer);
        inventoryTable.getColumnModel().getColumn(5).setCellRenderer(rightRenderer);
        inventoryTable.getColumnModel().getColumn(6).setCellRenderer(rightRenderer);

        // Adjust column widths nicely
        inventoryTable.getColumnModel().getColumn(0).setPreferredWidth(75);
        inventoryTable.getColumnModel().getColumn(1).setPreferredWidth(115);
        inventoryTable.getColumnModel().getColumn(2).setPreferredWidth(140);
        inventoryTable.getColumnModel().getColumn(3).setPreferredWidth(110);
        inventoryTable.getColumnModel().getColumn(4).setPreferredWidth(90);
        inventoryTable.getColumnModel().getColumn(5).setPreferredWidth(95);
        inventoryTable.getColumnModel().getColumn(6).setPreferredWidth(100);
        inventoryTable.getColumnModel().getColumn(7).setPreferredWidth(95);

        JScrollPane scrollPane = new JScrollPane(inventoryTable);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Stored Crop Batches"));

        panel.add(searchBar, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    /**
     * Bottom Bar: Weight and rent summaries + red Check-Out button.
     */
    private JPanel buildBottomBar() {
        JPanel bottom = new JPanel(new BorderLayout(16, 8));
        bottom.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UIManager.getColor("Component.borderColor")),
                BorderFactory.createEmptyBorder(10, 0, 0, 0)
        ));

        JPanel statsPanel = new JPanel();
        statsPanel.setLayout(new BoxLayout(statsPanel, BoxLayout.X_AXIS));

        totalWeightLabel = new JLabel();
        totalWeightLabel.setFont(totalWeightLabel.getFont().deriveFont(Font.BOLD, 15f));

        totalRentLabel = new JLabel();
        totalRentLabel.setFont(totalRentLabel.getFont().deriveFont(Font.BOLD, 15f));

        statsPanel.add(totalWeightLabel);
        statsPanel.add(Box.createHorizontalStrut(28));
        statsPanel.add(totalRentLabel);

        JButton checkOutButton = new JButton("Check-Out Selected Batch");
        checkOutButton.setPreferredSize(new Dimension(240, 42));
        checkOutButton.putClientProperty(FlatClientProperties.STYLE,
                "background: #DC3545; foreground: #FFFFFF; font: bold +1; arc: 8; borderWidth: 0;");
        checkOutButton.addActionListener(e -> handleCheckOut());

        bottom.add(statsPanel, BorderLayout.WEST);
        bottom.add(checkOutButton, BorderLayout.EAST);
        return bottom;
    }

    /**
     * Auto-disables the Crop Name field when Potato is selected,
     * and enables it when Other Crop is selected.
     */
    private void updateCropNameFieldState() {
        boolean isPotato = OPTION_POTATO.equals(categoryCombo.getSelectedItem());
        if (isPotato) {
            cropNameField.setText("Potato (Alu)");
            cropNameField.setEnabled(false);
        } else {
            if ("Potato (Alu)".equals(cropNameField.getText())) {
                cropNameField.setText("");
            }
            cropNameField.setEnabled(true);
            cropNameField.requestFocusInWindow();
        }
    }

    /**
     * Validates form inputs, constructs the appropriate CropBatch subclass,
     * checks it into ColdStorageManager, and updates the UI.
     */
    private void handleStoreBatch() {
        boolean isPotato = OPTION_POTATO.equals(categoryCombo.getSelectedItem());
        String cropName = cropNameField.getText().trim();
        String farmerName = farmerNameField.getText().trim();
        String phone = phoneField.getText().trim();
        String weightText = weightField.getText().trim();

        if (!isPotato && cropName.isEmpty()) {
            showError("Please enter the crop name (e.g., Onion, Carrot, Tomato).");
            cropNameField.requestFocusInWindow();
            return;
        }
        if (farmerName.isEmpty()) {
            showError("Please enter the farmer's name.");
            farmerNameField.requestFocusInWindow();
            return;
        }
        if (phone.isEmpty()) {
            showError("Please enter a contact phone number.");
            phoneField.requestFocusInWindow();
            return;
        }

        double weightKg;
        try {
            weightKg = Double.parseDouble(weightText);
        } catch (NumberFormatException ex) {
            showError("Weight must be a valid number (e.g., 250 or 500.5).");
            weightField.requestFocusInWindow();
            return;
        }

        if (weightKg <= 0) {
            showError("Weight must be greater than 0 kg.");
            weightField.requestFocusInWindow();
            return;
        }

        String batchId = manager.getNextBatchId();
        String today = LocalDate.now().toString();

        try {
            // Polymorphism: both PotatoBatch and VegetableBatch are stored as CropBatch
            CropBatch batch = isPotato
                    ? new PotatoBatch(batchId, farmerName, phone, weightKg, today)
                    : new VegetableBatch(batchId, farmerName, phone, weightKg, today, cropName);

            manager.checkIn(batch);

            // Clear inputs after successful check-in
            if (!isPotato) {
                cropNameField.setText("");
            }
            farmerNameField.setText("");
            phoneField.setText("");
            weightField.setText("");
            refreshAll();

            JOptionPane.showMessageDialog(
                    this,
                    String.format("Batch %s (%s, %.2f kg) stored successfully!",
                            batch.getBatchId(), batch.getCropType(), batch.getWeightKg()),
                    "Check-In Successful",
                    JOptionPane.INFORMATION_MESSAGE
            );
        } catch (RuntimeException ex) {
            showError(ex.getMessage());
        }
    }

    /**
     * Checks out the selected row from the inventory table and displays a formatted receipt.
     */
    private void handleCheckOut() {
        int selectedRow = inventoryTable.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(
                    this,
                    "Please select a crop batch row from the table first.",
                    "No Batch Selected",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        String batchId = tableModel.getValueAt(selectedRow, 0).toString();
        CropBatch removedBatch;
        try {
            removedBatch = manager.checkOut(batchId);
        } catch (RuntimeException ex) {
            showError(ex.getMessage());
            return;
        }
        if (removedBatch == null) {
            showError("Could not find Batch ID: " + batchId);
            return;
        }

        refreshAll();
        showCheckOutReceipt(removedBatch);
    }

    /**
     * Displays a formatted Check-Out Receipt dialog for the removed crop batch.
     */
    private void showCheckOutReceipt(CropBatch batch) {
        double ratePerKg = (batch instanceof PotatoBatch)
                ? PotatoBatch.RATE_PER_KG
                : VegetableBatch.RATE_PER_KG;

        String receiptText = String.format(
                "=============================================%n" +
                "        BANGLA COLD STORAGE MANAGER          %n" +
                "             CHECK-OUT RECEIPT               %n" +
                "=============================================%n" +
                "Receipt Date   : %s%n" +
                "Batch ID       : %s%n" +
                "---------------------------------------------%n" +
                "Farmer Name    : %s%n" +
                "Phone Number   : %s%n" +
                "Crop Type      : %s%n" +
                "Check-In Date  : %s%n" +
                "---------------------------------------------%n" +
                "Stored Weight  : %.2f kg%n" +
                "Est. Sacks     : %d sacks (~50 kg each)%n" +
                "Storage Rate   : %.2f BDT / kg%n" +
                "---------------------------------------------%n" +
                "TOTAL RENT DUE : %.2f BDT%n" +
                "=============================================%n" +
                "     Thank you for storing with us!          %n",
                LocalDate.now(),
                batch.getBatchId(),
                batch.getFarmerName(),
                batch.getPhone(),
                batch.getCropType(),
                batch.getCheckInDate(),
                batch.getWeightKg(),
                batch.getEstimatedSacks(),
                ratePerKg,
                batch.calculateRent()
        );

        JTextArea textArea = new JTextArea(receiptText);
        textArea.setEditable(false);
        textArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        textArea.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JOptionPane.showMessageDialog(
                this,
                new JScrollPane(textArea),
                "Check-Out Receipt - " + batch.getBatchId(),
                JOptionPane.PLAIN_MESSAGE
        );
    }

    /**
     * Refreshes the table, header progress bar, next Batch ID label, and bottom summary.
     */
    private void refreshAll() {
        refreshTable();
        refreshSummary();
        nextIdLabel.setText("Next Batch ID: " + manager.getNextBatchId());
    }

    /**
     * Populates the JTable using the current live search filter.
     */
    private void refreshTable() {
        tableModel.setRowCount(0);
        List<CropBatch> batches = manager.searchBatches(searchField.getText());
        for (CropBatch batch : batches) {
            tableModel.addRow(new Object[]{
                    batch.getBatchId(),
                    batch.getCropType(),
                    batch.getFarmerName(),
                    batch.getPhone(),
                    String.format("%.2f", batch.getWeightKg()),
                    batch.getEstimatedSacks(),
                    String.format("%.2f", batch.calculateRent()),
                    batch.getCheckInDate()
            });
        }
    }

    /**
     * Updates the header storage capacity progress bar and bottom summary labels.
     */
    private void refreshSummary() {
        double used = manager.getCurrentWeightKg();
        double max = manager.getMaxCapacityKg();
        double available = manager.getAvailableSpace();
        int percent = (int) Math.min(100, Math.round((used / max) * 100.0));

        capacityBar.setValue(percent);
        capacityBar.setString(String.format("Used: %,.1f / %,.0f kg (%d%%)", used, max, percent));

        if (percent >= 90) {
            capacityBar.setForeground(new Color(220, 53, 69));
        } else if (percent >= 70) {
            capacityBar.setForeground(new Color(245, 158, 11));
        } else {
            capacityBar.setForeground(new Color(29, 111, 232));
        }

        totalWeightLabel.setText(String.format(
                "Total Stored Weight: %,.2f kg  (Available: %,.2f kg)", used, available));
        totalRentLabel.setText(String.format(
                "Total Expected Rent: %,.2f BDT", manager.getTotalExpectedRent()));
    }

    /**
     * Creates a JTextField with placeholder text and comfortable height for 14pt fonts.
     */
    private JTextField createInputField(String placeholder) {
        JTextField field = new JTextField();
        field.setPreferredSize(new Dimension(0, INPUT_FIELD_HEIGHT));
        field.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, placeholder);
        return field;
    }

    /**
     * Applies the requested FlatLaf theme while preserving the global Segoe UI 14pt default font.
     */
    private static void setupFlatLafTheme(boolean useDark) {
        UIManager.put("defaultFont", DEFAULT_UI_FONT);
        if (useDark) {
            FlatDarkLaf.setup();
        } else {
            FlatLightLaf.setup();
        }
    }

    /**
     * Switches between FlatLightLaf and FlatDarkLaf at runtime.
     */
    private void toggleTheme() {
        darkMode = !darkMode;
        setupFlatLafTheme(darkMode);
        themeToggleButton.setText(darkMode ? "Light Mode" : "Dark Mode");
        FlatLaf.updateUI();
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Input Error", JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        // Initialize FlatLaf Light theme with global Segoe UI 14pt font before building Swing UI
        setupFlatLafTheme(false);
        SwingUtilities.invokeLater(() -> {
            try {
                ColdStorageGUI frame = new ColdStorageGUI();
                frame.setVisible(true);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(
                        null,
                        "Unable to start Bangla Cold Storage Manager:\n" + ex.getMessage(),
                        "Startup Error",
                        JOptionPane.ERROR_MESSAGE
                );
            }
        });
    }
}
