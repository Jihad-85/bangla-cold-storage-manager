package com.himagar.ui;

import com.himagar.exception.StorageException;
import com.himagar.i18n.Messages;
import com.himagar.model.PotatoLot;
import com.himagar.service.PriceList;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Window to see and change the price list.
 * Rows 0 and 1 are always Potato and "Other crops": their names cannot be changed or removed.
 */
public class PriceListDialog extends JDialog {

    private final PriceList priceList;
    private final DefaultTableModel model;

    public PriceListDialog(JFrame owner, PriceList priceList) {
        super(owner, Messages.get("prices.title"), true);
        this.priceList = priceList;

        // ANONYMOUS SUBCLASS that overrides isCellEditable()
        model = new DefaultTableModel(new Object[]{Messages.get("prices.crop"), Messages.get("prices.rate")}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return col == 1 || row >= 2;
            }
        };
        Map<String, Double> prices = priceList.getPrices();
        model.addRow(new Object[]{Messages.get("crop.potato"), prices.get(PotatoLot.LABEL)});
        model.addRow(new Object[]{Messages.get("prices.other"), prices.get(PriceList.OTHER)});
        for (Map.Entry<String, Double> e : prices.entrySet()) {
            if (!e.getKey().equals(PotatoLot.LABEL) && !e.getKey().equals(PriceList.OTHER)) {
                model.addRow(new Object[]{e.getKey(), e.getValue()});
            }
        }

        JTable table = new JTable(model);
        table.setRowHeight(28);
        JScrollPane pane = new JScrollPane(table);
        pane.setPreferredSize(new Dimension(380, 260));

        JLabel note = new JLabel(Messages.get("prices.note"));
        note.setBorder(BorderFactory.createEmptyBorder(8, 8, 4, 8));

        JButton add = new JButton(Messages.get("prices.add"));
        JButton remove = new JButton(Messages.get("prices.remove"));
        JButton save = new JButton(Messages.get("prices.save"));
        JButton cancel = new JButton(Messages.get("prices.cancel"));
        add.addActionListener(e -> model.addRow(new Object[]{"", prices.get(PriceList.OTHER)}));
        remove.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row >= 2) {
                model.removeRow(row);
            }
        });
        save.addActionListener(e -> {
            if (table.isEditing()) {
                table.getCellEditor().stopCellEditing(); // keep a value still being typed
            }
            saveAndClose();
        });
        cancel.addActionListener(e -> dispose());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(add);
        buttons.add(remove);
        buttons.add(cancel);
        buttons.add(save);

        setLayout(new BorderLayout());
        add(note, BorderLayout.NORTH);
        add(pane, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(save);
        pack();
        setLocationRelativeTo(owner);
    }

    /** Reads every row back into a map and saves it. */
    private void saveAndClose() {
        Map<String, Double> newPrices = new LinkedHashMap<>();
        for (int row = 0; row < model.getRowCount(); row++) {
            String name = row == 0 ? PotatoLot.LABEL : row == 1 ? PriceList.OTHER
                    : String.valueOf(model.getValueAt(row, 0)).trim();
            if (name.isEmpty()) {
                continue; // an empty new row is ignored
            }
            double price;
            try {
                price = Double.parseDouble(String.valueOf(model.getValueAt(row, 1)).trim());
            } catch (NumberFormatException ex) {
                showError(Messages.get("err.rateNumber"));
                return;
            }
            if (price <= 0) {
                showError(Messages.get("err.ratePositive"));
                return;
            }
            newPrices.put(name, price);
        }
        try {
            priceList.setPrices(newPrices);
            dispose();
        } catch (StorageException ex) {
            showError(Messages.get("err.save", ex.getMessage()));
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, Messages.get("msg.errorTitle"), JOptionPane.ERROR_MESSAGE);
    }
}
