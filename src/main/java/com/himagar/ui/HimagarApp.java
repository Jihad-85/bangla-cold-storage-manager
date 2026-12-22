/*
 * HOW TO RUN THE APP
 * ------------------
 * Easiest: in VS Code press  Cmd + Shift + B  (Windows: Ctrl + Shift + B).
 *
 * Or copy these two lines into the VS Code terminal and press Enter:
 *
 *     cd ~/Downloads/himagar-cold-storage-manager
 *     ./run.sh
 *
 * Windows: double-click run.bat in the project folder.
 */
package com.himagar.ui;

import com.himagar.exception.CapacityExceededException;
import com.himagar.exception.DuplicateLotException;
import com.himagar.exception.StorageException;
import com.himagar.i18n.Messages;
import com.himagar.model.CropEntry;
import com.himagar.model.PotatoLot;
import com.himagar.model.StoredCrop;
import com.himagar.model.VegetableLot;
import com.himagar.service.PriceList;
import com.himagar.service.StorageFacility;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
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
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.net.URL;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Main window of the Himagar Cold Storage Manager.
 *
 * GUI + EVENT HANDLING: buttons use lambdas, the search box uses an
 * ANONYMOUS CLASS, and the table uses a NESTED CLASS (LotTableModel).
 * All visible text comes from Messages (English or Bangla).
 */
public class HimagarApp extends JFrame {

    private static final int TYPE_POTATO = 0;   // index in the crop type box
    private static final int SORT_RENT = 1;     // index in the sort box
    private static final int SORT_FARMER = 2;

    private final StorageFacility facility;
    private final PriceList priceList;
    private boolean darkMode;

    // summary cards
    private final JLabel lotsValue = new JLabel();
    private final JLabel usedValue = new JLabel();
    private final JLabel freeValue = new JLabel();
    private final JLabel rentValue = new JLabel();
    private final JProgressBar capacityBar = new JProgressBar(0, 1000);

    // form
    private final JLabel nextIdLabel = new JLabel();
    private final JComboBox<String> typeBox =
            new JComboBox<>(new String[]{Messages.get("form.typePotato"), Messages.get("form.typeOther")});
    private final JTextField cropNameField = new JTextField(16);
    private final JTextField farmerField = new JTextField(16);
    private final JTextField phoneField = new JTextField(16);
    private final JTextField weightField = new JTextField(16);
    private final JTextField rateField = new JTextField(16);
    private final JLabel previewLabel = new JLabel(" ");
    private final List<CropEntry> pendingCrops = new ArrayList<>();
    private final DefaultListModel<String> pendingModel = new DefaultListModel<>();
    private final JList<String> pendingList = new JList<>(pendingModel);

    // inventory
    private final JTextField searchField = new JTextField(18);
    private final JComboBox<String> sortBox =
            new JComboBox<>(new String[]{Messages.get("sort.id"), Messages.get("sort.rent"), Messages.get("sort.farmer")});
    private final LotTableModel tableModel = new LotTableModel();
    private final JTable table = new JTable(tableModel);
    private final JLabel statusLabel = new JLabel();
    private final JButton themeButton = new JButton();

    public HimagarApp(StorageFacility facility, PriceList priceList) {
        this(facility, priceList, false);
    }

    /** OVERLOADED constructor: used when the language changes, to keep the theme. */
    public HimagarApp(StorageFacility facility, PriceList priceList, boolean darkMode) {
        this.facility = facility;
        this.priceList = priceList;
        this.darkMode = darkMode;
        setTitle(Messages.get("app.title"));
        URL iconUrl = HimagarApp.class.getResource("/icon.jpg");
        if (iconUrl == null) {
            iconUrl = HimagarApp.class.getResource("/icon.png");
        }
        if (iconUrl != null) {
            setIconImage(new ImageIcon(iconUrl).getImage());
        }
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1150, 700));

        JPanel root = new JPanel(new BorderLayout(14, 14));
        root.setBorder(BorderFactory.createEmptyBorder(16, 16, 10, 16));

        JPanel top = new JPanel(new BorderLayout(0, 14));
        top.add(buildHeader(), BorderLayout.NORTH);
        top.add(buildSummaryCards(), BorderLayout.CENTER);

        root.add(top, BorderLayout.NORTH);
        root.add(buildForm(), BorderLayout.WEST);
        root.add(buildInventory(), BorderLayout.CENTER);
        root.add(buildStatusBar(), BorderLayout.SOUTH);
        setContentPane(root);

        refresh();
        updateSummary();
        pack();
        setLocationRelativeTo(null);
    }

    // =================================================================== layout

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        JPanel titles = new JPanel();
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel title = new JLabel(Messages.get("header.title"));
        title.setFont(title.getFont().deriveFont(Font.BOLD, 24f));
        JLabel subtitle = new JLabel(Messages.get("header.subtitle"));
        subtitle.setForeground(mutedColor());
        titles.add(title);
        titles.add(Box.createVerticalStrut(2));
        titles.add(subtitle);

        JButton languageButton = new JButton(Messages.get("btn.language"));
        languageButton.addActionListener(e -> switchLanguage());
        themeButton.setText(Messages.get(darkMode ? "btn.light" : "btn.dark"));
        themeButton.addActionListener(e -> toggleTheme());
        JButton priceButton = new JButton(Messages.get("btn.prices"));
        priceButton.addActionListener(e -> {
            new PriceListDialog(this, priceList).setVisible(true);
            fillRate(); // show the new price in the form
        });
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        right.add(priceButton);
        right.add(languageButton);
        right.add(themeButton);

        header.add(titles, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private JPanel buildSummaryCards() {
        JPanel cards = new JPanel(new GridLayout(1, 4, 12, 0));
        cards.add(card(Messages.get("card.lots"), lotsValue, null));
        cards.add(card(Messages.get("card.used"), usedValue, capacityBar));
        cards.add(card(Messages.get("card.free"), freeValue, null));
        cards.add(card(Messages.get("card.rent"), rentValue, null));
        capacityBar.setPreferredSize(new Dimension(100, 8));
        return cards;
    }

    private static JPanel card(String caption, JLabel value, JComponent extra) {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UIManager.getColor("Separator.foreground") != null
                        ? UIManager.getColor("Separator.foreground") : Color.LIGHT_GRAY, 1, true),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)));
        JLabel cap = new JLabel(caption);
        cap.setForeground(mutedColor());
        value.setFont(value.getFont().deriveFont(Font.BOLD, 20f));
        cap.setAlignmentX(Component.LEFT_ALIGNMENT);
        value.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(cap);
        card.add(Box.createVerticalStrut(4));
        card.add(value);
        if (extra != null) {
            extra.setAlignmentX(Component.LEFT_ALIGNMENT);
            card.add(Box.createVerticalStrut(6));
            card.add(extra);
        }
        return card;
    }

    private JPanel buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(Messages.get("form.title")),
                BorderFactory.createEmptyBorder(8, 10, 10, 10)));

        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 4, 5, 4);
        g.anchor = GridBagConstraints.WEST;
        g.fill = GridBagConstraints.HORIZONTAL;

        nextIdLabel.setFont(nextIdLabel.getFont().deriveFont(Font.BOLD, 14f));
        g.gridx = 0; g.gridy = 0; g.gridwidth = 2;
        form.add(nextIdLabel, g);
        g.gridwidth = 1;

        addRow(form, g, 1, Messages.get("form.farmer"), farmerField);
        addRow(form, g, 2, Messages.get("form.phone"), phoneField);

        JLabel cropsTitle = new JLabel(Messages.get("form.crops"));
        cropsTitle.setFont(cropsTitle.getFont().deriveFont(Font.BOLD));
        g.gridx = 0; g.gridy = 3; g.gridwidth = 2;
        g.insets = new Insets(12, 4, 2, 4);
        form.add(cropsTitle, g);
        g.insets = new Insets(5, 4, 5, 4);
        g.gridwidth = 1;

        addRow(form, g, 4, Messages.get("form.cropType"), typeBox);
        addRow(form, g, 5, Messages.get("form.cropName"), cropNameField);
        addRow(form, g, 6, Messages.get("form.rate"), rateField);
        addRow(form, g, 7, Messages.get("form.weight"), weightField);

        cropNameField.putClientProperty("JTextField.placeholderText", Messages.get("form.cropHint"));
        phoneField.putClientProperty("JTextField.placeholderText", "01XXXXXXXXX");
        weightField.putClientProperty("JTextField.placeholderText", Messages.get("form.weightHint"));
        typeBox.addActionListener(e -> updateCropNameField());
        weightField.addActionListener(e -> addCrop());   // Enter in the weight box adds the crop
        cropNameField.addActionListener(e -> weightField.requestFocus());
        // when the crop name changes, put its price from the price list in the rate box
        cropNameField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e)  { fillRate(); }
            @Override public void removeUpdate(DocumentEvent e)  { fillRate(); }
            @Override public void changedUpdate(DocumentEvent e) { fillRate(); }
        });
        updateCropNameField();

        JButton addButton = new JButton(Messages.get("form.addCrop"));
        addButton.addActionListener(e -> addCrop());
        g.gridx = 0; g.gridy = 8; g.gridwidth = 2;
        form.add(addButton, g);

        pendingList.setVisibleRowCount(4);
        JScrollPane listPane = new JScrollPane(pendingList);
        listPane.setPreferredSize(new Dimension(300, 110));
        listPane.setMinimumSize(new Dimension(200, 90)); // GridBag shrinks to this when space is short
        listPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        g.gridy = 9;
        g.weighty = 1;                       // the list takes the spare height
        g.fill = GridBagConstraints.BOTH;
        form.add(listPane, g);
        g.weighty = 0;
        g.fill = GridBagConstraints.HORIZONTAL;

        previewLabel.setForeground(mutedColor());
        g.gridy = 10;
        form.add(previewLabel, g);

        JButton removeButton = new JButton(Messages.get("form.removeCrop"));
        removeButton.addActionListener(e -> removeCrop());
        JButton clearButton = new JButton(Messages.get("form.clear"));
        clearButton.addActionListener(e -> clearForm());
        JPanel smallButtons = new JPanel(new GridLayout(1, 2, 6, 0));
        smallButtons.add(removeButton);
        smallButtons.add(clearButton);
        g.gridy = 11;
        form.add(smallButtons, g);

        JButton storeButton = new JButton(Messages.get("form.storeAll"));
        storeButton.setFont(storeButton.getFont().deriveFont(Font.BOLD));
        storeButton.addActionListener(e -> handleCheckIn());
        getRootPane().setDefaultButton(storeButton);
        g.gridy = 12;
        g.insets = new Insets(10, 4, 4, 4);
        form.add(storeButton, g);

        form.setPreferredSize(new Dimension(340, 10));
        return form;
    }

    private static void addRow(JPanel panel, GridBagConstraints g, int row, String label, Component field) {
        g.gridy = row;
        g.gridx = 0; g.weightx = 0; g.gridwidth = 1;
        panel.add(new JLabel(label), g);
        g.gridx = 1; g.weightx = 1;
        panel.add(field, g);
    }

    private JPanel buildInventory() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(Messages.get("inv.title")),
                BorderFactory.createEmptyBorder(6, 8, 8, 8)));

        JPanel tools = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        tools.add(new JLabel(Messages.get("inv.search")));
        searchField.putClientProperty("JTextField.placeholderText", Messages.get("inv.searchHint"));
        searchField.putClientProperty("JTextField.showClearButton", true);
        // ANONYMOUS INNER CLASS implementing the DocumentListener interface
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e)  { refreshTable(); }
            @Override public void removeUpdate(DocumentEvent e)  { refreshTable(); }
            @Override public void changedUpdate(DocumentEvent e) { refreshTable(); }
        });
        tools.add(searchField);
        tools.add(Box.createHorizontalStrut(10));
        tools.add(new JLabel(Messages.get("inv.sortBy")));
        sortBox.addActionListener(e -> refreshTable());
        tools.add(sortBox);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(30);
        table.setShowVerticalLines(false);
        table.setFillsViewportHeight(true);
        table.getTableHeader().setReorderingAllowed(false);
        table.setRowSorter(new TableRowSorter<>(tableModel)); // click a header to sort too
        // set on the columns (not as a default) so it survives a theme change
        table.getColumnModel().getColumn(4).setCellRenderer(new NumberRenderer());
        table.getColumnModel().getColumn(6).setCellRenderer(new NumberRenderer());
        table.getColumnModel().getColumn(7).setCellRenderer(new NumberRenderer());
        int[] widths = {65, 85, 130, 115, 95, 50, 70, 100, 95};
        for (int c = 0; c < widths.length; c++) {
            table.getColumnModel().getColumn(c).setPreferredWidth(widths[c]);
        }

        JButton reportButton = new JButton(Messages.get("btn.report"));
        reportButton.addActionListener(e -> showReport());
        JButton checkOutFarmerButton = new JButton(Messages.get("btn.checkoutFarmer"));
        checkOutFarmerButton.addActionListener(e -> handleCheckOutFarmer());
        JButton checkOutButton = new JButton(Messages.get("btn.checkout"));
        checkOutButton.setFont(checkOutButton.getFont().deriveFont(Font.BOLD));
        checkOutButton.addActionListener(e -> handleCheckOut());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actions.add(reportButton);
        actions.add(checkOutFarmerButton);
        actions.add(checkOutButton);

        panel.add(tools, BorderLayout.NORTH);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        statusLabel.setForeground(mutedColor());
        bar.add(statusLabel, BorderLayout.WEST);
        JLabel data = new JLabel(Messages.get("status.dataFile", StorageFacility.defaultDataFile()));
        data.setForeground(mutedColor());
        bar.add(data, BorderLayout.EAST);
        return bar;
    }

    // ================================================================== actions

    private boolean potatoSelected() {
        return typeBox.getSelectedIndex() == TYPE_POTATO;
    }

    private void updateCropNameField() {
        cropNameField.setEnabled(!potatoSelected());
        if (potatoSelected()) {
            cropNameField.setText("");
        }
        fillRate();
    }

    /** Puts the price-list price for the chosen crop in the rate box. The user may change it. */
    private void fillRate() {
        String crop = potatoSelected() ? PotatoLot.LABEL : cropNameField.getText();
        rateField.setText(String.format(Locale.US, "%.2f", priceList.priceFor(crop)));
    }

    /** Shows how many crops are in the list, their total weight and total rent. */
    private void updateSummary() {
        pendingModel.clear();
        for (CropEntry c : pendingCrops) {
            pendingModel.addElement(Format.crop(c.cropName()) + " · " + Format.kg(c.weightKg())
                    + " × " + Format.number(c.ratePerKg()) + " = " + Format.money(c.rent()));
        }
        if (pendingCrops.isEmpty()) {
            previewLabel.setText(Messages.get("form.noCrops"));
            return;
        }
        double kg = pendingCrops.stream().mapToDouble(CropEntry::weightKg).sum();
        double rent = pendingCrops.stream().mapToDouble(CropEntry::rent).sum();
        previewLabel.setText(Messages.get("form.summary", pendingCrops.size(), Format.kg(kg), Format.money(rent)));
    }

    /** Reads the crop boxes and adds one crop to the list. Returns false if something is wrong. */
    private boolean addCrop() {
        if (!potatoSelected() && cropNameField.getText().isBlank()) {
            showError(Messages.get("err.cropEmpty"));
            cropNameField.requestFocus();
            return false;
        }
        double weight;
        try {
            weight = Double.parseDouble(weightField.getText().trim());
        } catch (NumberFormatException ex) {
            showError(Messages.get("err.weightNumber"));
            weightField.requestFocus();
            return false;
        }
        if (weight <= 0) {
            showError(Messages.get("err.weightPositive"));
            return false;
        }
        double rate;
        try {
            rate = Double.parseDouble(rateField.getText().trim());
        } catch (NumberFormatException ex) {
            showError(Messages.get("err.rateNumber"));
            rateField.requestFocus();
            return false;
        }
        if (rate <= 0) {
            showError(Messages.get("err.ratePositive"));
            return false;
        }
        String cropName = potatoSelected() ? "" : priceList.nameFor(cropNameField.getText());
        pendingCrops.add(new CropEntry(potatoSelected(), cropName, weight, rate));
        weightField.setText("");
        cropNameField.setText("");
        updateSummary();
        (potatoSelected() ? weightField : cropNameField).requestFocus();
        return true;
    }

    private void removeCrop() {
        int i = pendingList.getSelectedIndex();
        if (i < 0 && !pendingCrops.isEmpty()) {
            i = pendingCrops.size() - 1; // nothing selected: remove the last one
        }
        if (i >= 0) {
            pendingCrops.remove(i);
            updateSummary();
        }
    }

    /** Checks the farmer boxes first, so the error message is in the chosen language. */
    private String checkFarmer() {
        if (farmerField.getText().isBlank()) {
            return Messages.get("err.farmerEmpty");
        }
        String phone = phoneField.getText().trim();
        if (phone.isEmpty()) {
            return Messages.get("err.phoneEmpty");
        }
        if (!phone.matches("[0-9+\\- ]{6,20}")) {
            return Messages.get("err.phoneFormat");
        }
        return null;
    }

    /** Stores every crop in the list for this farmer, each as its own lot, all at once. */
    private void handleCheckIn() {
        String problem = checkFarmer();
        if (problem != null) {
            showError(problem);
            return;
        }
        // a crop typed but not added yet is added for the user
        if (!weightField.getText().isBlank() && !addCrop()) {
            return;
        }
        if (pendingCrops.isEmpty()) {
            showError(Messages.get("err.noCrops"));
            return;
        }

        String farmer = farmerField.getText().trim();
        String phone = phoneField.getText().trim();
        try {
            List<String> ids = facility.nextLotIds(pendingCrops.size());
            List<StoredCrop> newLots = new ArrayList<>();
            for (int i = 0; i < pendingCrops.size(); i++) {
                // FACTORY + POLYMORPHISM: each entry builds a PotatoLot or a VegetableLot
                newLots.add(pendingCrops.get(i).toLot(ids.get(i), farmer, phone, LocalDate.now()));
            }
            facility.checkIn(newLots); // all or nothing

            double kg = newLots.stream().mapToDouble(StoredCrop::getWeightKg).sum();
            double rent = newLots.stream().mapToDouble(StoredCrop::getTotalRent).sum();
            JOptionPane.showMessageDialog(this,
                    Messages.get("msg.checkInBody", newLots.size(), farmer, phone, lotLines(newLots),
                            Format.kg(kg), Format.money(rent)),
                    Messages.get("msg.checkInTitle"), JOptionPane.INFORMATION_MESSAGE);
            clearForm();
            refresh();
            statusLabel.setText(Messages.get("status.stored", String.join(", ", ids)));
        } catch (CapacityExceededException ex) {  // most specific exception first
            showError(Messages.get("err.capacity", Format.number(ex.getFreeKg()), Format.number(ex.getNeededKg())));
        } catch (DuplicateLotException ex) {
            showError(Messages.get("err.duplicate", ex.getLotId()));
        } catch (StorageException ex) {           // checked: file problem
            showError(Messages.get("err.save", ex.getMessage()));
        } catch (IllegalArgumentException ex) {   // unchecked: safety net from the model
            showError(ex.getMessage());
        }
    }

    /** One line per lot: "B-104  Onion  ·  200.00 kg  ·  1,500.00 BDT" */
    private static String lotLines(List<StoredCrop> lots) {
        StringBuilder sb = new StringBuilder();
        for (StoredCrop lot : lots) {
            sb.append(Messages.get("item.line", lot.getLotId(), Format.crop(lot),
                    Format.kg(lot.getWeightKg()), Format.money(lot.getTotalRent()))).append('\n');
        }
        return sb.toString();
    }

    /** Gives back every lot of the selected row's farmer in one go, with one receipt. */
    private void handleCheckOutFarmer() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, Messages.get("msg.noSelection"),
                    Messages.get("msg.noSelectionTitle"), JOptionPane.WARNING_MESSAGE);
            return;
        }
        StoredCrop picked = tableModel.getLotAt(table.convertRowIndexToModel(viewRow));
        List<StoredCrop> farmerLots = facility.findByFarmer(picked.getPhone());
        double rent = farmerLots.stream().mapToDouble(StoredCrop::getTotalRent).sum();
        int answer = JOptionPane.showConfirmDialog(this,
                Messages.get("msg.confirmFarmer", farmerLots.size(), picked.getFarmerName(), picked.getPhone(),
                        lotLines(farmerLots), Format.money(rent)),
                Messages.get("msg.confirmTitle"), JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            facility.checkOut(farmerLots); // all or nothing
            refresh();
            statusLabel.setText(Messages.get("status.checkedOut",
                    farmerLots.stream().map(StoredCrop::getLotId).collect(java.util.stream.Collectors.joining(", "))));
            new ReceiptDialog(this, farmerLots).setVisible(true);
        } catch (StorageException ex) {
            showError(Messages.get("err.save", ex.getMessage()));
        }
    }

    private void handleCheckOut() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, Messages.get("msg.noSelection"),
                    Messages.get("msg.noSelectionTitle"), JOptionPane.WARNING_MESSAGE);
            return;
        }
        StoredCrop lot = tableModel.getLotAt(table.convertRowIndexToModel(viewRow));
        int answer = JOptionPane.showConfirmDialog(this,
                Messages.get("msg.confirm", lot.getLotId(), Format.crop(lot), lot.getFarmerName()),
                Messages.get("msg.confirmTitle"), JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            facility.checkOut(lot);
            refresh();
            statusLabel.setText(Messages.get("status.checkedOut", lot.getLotId()));
            new ReceiptDialog(this, lot).setVisible(true);
        } catch (StorageException ex) {
            showError(Messages.get("err.save", ex.getMessage()));
        }
    }

    private void showReport() {
        Map<String, Double> rent = facility.getRentByCrop();
        Map<String, Double> weight = facility.getWeightByCrop();
        if (rent.isEmpty()) {
            JOptionPane.showMessageDialog(this, Messages.get("report.empty"),
                    Messages.get("report.title"), JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        // a real table, so Bangla words line up as well as English ones
        String[] cols = {Messages.get("report.crop"), Messages.get("report.weight"), Messages.get("report.rent")};
        List<Object[]> rows = new ArrayList<>();
        for (Map.Entry<String, Double> e : rent.entrySet()) {
            rows.add(new Object[]{Format.crop(e.getKey()), Format.number(weight.get(e.getKey())), Format.number(e.getValue())});
        }
        rows.add(new Object[]{Messages.get("report.total"), Format.number(facility.getUsedKg()),
                Format.number(facility.getTotalRentDue())});
        JTable report = new JTable(rows.toArray(new Object[0][]), cols);
        report.setEnabled(false);
        report.setRowHeight(26);
        DefaultTableCellRenderer right = new DefaultTableCellRenderer();
        right.setHorizontalAlignment(SwingConstants.RIGHT);
        report.getColumnModel().getColumn(1).setCellRenderer(right);
        report.getColumnModel().getColumn(2).setCellRenderer(right);
        JScrollPane pane = new JScrollPane(report);
        pane.setPreferredSize(new Dimension(420, Math.min(320, 30 + 26 * rows.size())));
        JOptionPane.showMessageDialog(this, pane, Messages.get("report.title"), JOptionPane.PLAIN_MESSAGE);
    }

    private void toggleTheme() {
        darkMode = !darkMode;
        ThemeManager.apply(darkMode);
        themeButton.setText(Messages.get(darkMode ? "btn.light" : "btn.dark"));
    }

    /** Rebuilds the window in the other language; data and theme stay the same. */
    private void switchLanguage() {
        Messages.toggle();
        ThemeManager.apply(darkMode); // re-applies the font size for the new language
        HimagarApp next = new HimagarApp(facility, priceList, darkMode);
        next.setBounds(getBounds());
        next.setVisible(true);
        dispose();
    }

    // =========================================================== refresh helpers

    private void refresh() {
        refreshTable();
        nextIdLabel.setText(Messages.get("form.nextId", facility.nextLotId()));
        double used = facility.getUsedKg();
        double cap = facility.getCapacityKg();
        lotsValue.setText(String.valueOf(facility.getLotCount()));
        usedValue.setText(String.format(Locale.US, "%s (%.1f%%)", Format.kg(used), used / cap * 100));
        freeValue.setText(Format.kg(facility.getFreeSpaceKg()));
        rentValue.setText(Format.money(facility.getTotalRentDue()));
        capacityBar.setValue((int) Math.round(used / cap * 1000));
        if (statusLabel.getText().isEmpty()) {
            statusLabel.setText(Messages.get("status.ready", String.format(Locale.US, "%,.0f", cap)));
        }
    }

    private void refreshTable() {
        String query = searchField.getText();
        // typing the Bangla word for potato finds potato lots too
        if (!query.isBlank() && Messages.get("crop.potato").contains(query.trim())) {
            query = PotatoLot.LABEL;
        }
        List<StoredCrop> rows;
        if (sortBox.getSelectedIndex() == SORT_RENT) {
            rows = facility.search(query, StoredCrop.BY_RENT_DESC);
        } else if (sortBox.getSelectedIndex() == SORT_FARMER) {
            rows = facility.search(query, StoredCrop.BY_FARMER);
        } else {
            rows = facility.search(query);
        }
        tableModel.setLots(rows);
    }

    private void clearForm() {
        farmerField.setText("");
        phoneField.setText("");
        weightField.setText("");
        cropNameField.setText("");
        pendingCrops.clear();
        updateSummary();
        farmerField.requestFocus();
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, Messages.get("msg.errorTitle"), JOptionPane.ERROR_MESSAGE);
    }

    private static Color mutedColor() {
        Color c = UIManager.getColor("Label.disabledForeground");
        return c != null ? c : Color.GRAY;
    }

    // ============================================================ nested classes

    /**
     * NESTED CLASS + INHERITANCE + OVERRIDING:
     * extends AbstractTableModel and overrides the methods JTable calls.
     */
    static class LotTableModel extends AbstractTableModel {
        private static final String[] COLUMN_KEYS =
                {"col.id", "col.crop", "col.farmer", "col.phone", "col.weight", "col.sacks", "col.rate", "col.rent", "col.date"};
        private final List<StoredCrop> lots = new ArrayList<>();

        void setLots(List<StoredCrop> newLots) {
            lots.clear();
            lots.addAll(newLots);
            fireTableDataChanged();
        }

        StoredCrop getLotAt(int row) {
            return lots.get(row);
        }

        @Override public int getRowCount()           { return lots.size(); }
        @Override public int getColumnCount()        { return COLUMN_KEYS.length; }
        @Override public String getColumnName(int c) { return Messages.get(COLUMN_KEYS[c]); }

        @Override
        public Class<?> getColumnClass(int c) {
            switch (c) {
                case 4: case 6: case 7: return Double.class;
                case 5: return Integer.class;
                default: return String.class;
            }
        }

        @Override
        public Object getValueAt(int row, int col) {
            StoredCrop lot = lots.get(row);
            switch (col) {
                case 0: return lot.getLotId();
                case 1: return Format.crop(lot);      // polymorphic call inside
                case 2: return lot.getFarmerName();
                case 3: return lot.getPhone();
                case 4: return lot.getWeightKg();
                case 5: return lot.getSackCount();
                case 6: return lot.rentPerKg();
                case 7: return lot.getTotalRent();
                default: return lot.getStoredOn().toString();
            }
        }
    }

    /** Shows numbers as 1,250.00 and right-aligns them. Overrides setValue(). */
    static class NumberRenderer extends DefaultTableCellRenderer {
        NumberRenderer() {
            setHorizontalAlignment(SwingConstants.RIGHT);
        }

        @Override
        protected void setValue(Object value) {
            setText(value instanceof Double ? Format.number((Double) value) : String.valueOf(value));
        }
    }

    // ===================================================================== main

    public static void main(String[] args) {
        System.setProperty("apple.awt.application.name", "Himagar");
        ThemeManager.apply(false);

        SwingUtilities.invokeLater(() -> {
            StorageFacility facility;
            PriceList priceList;
            try {
                facility = new StorageFacility();
                priceList = new PriceList(StorageFacility.defaultPriceFile());
            } catch (StorageException ex) {
                JOptionPane.showMessageDialog(null, Messages.get("startup.error", ex.getMessage()),
                        Messages.get("msg.errorTitle"), JOptionPane.ERROR_MESSAGE);
                return;
            }
            HimagarApp app = new HimagarApp(facility, priceList);
            app.setVisible(true);
            if (facility.getSkippedOnLoad() > 0) {
                JOptionPane.showMessageDialog(app, Messages.get("startup.skipped", facility.getSkippedOnLoad()),
                        Messages.get("startup.warnTitle"), JOptionPane.WARNING_MESSAGE);
            }
        });
    }
}
