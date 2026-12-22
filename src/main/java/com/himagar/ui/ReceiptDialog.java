package com.himagar.ui;

import com.himagar.i18n.Messages;
import com.himagar.model.StoredCrop;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.print.PrinterException;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

/**
 * Check-out receipt window.
 * INHERITANCE from a library class: ReceiptDialog IS-A JDialog.
 */
public class ReceiptDialog extends JDialog {

    private final JTextArea area;
    private final List<StoredCrop> lots;

    /** One lot. OVERLOADED constructor that reuses the list version through this(...). */
    public ReceiptDialog(JFrame owner, StoredCrop lot) {
        this(owner, List.of(lot));
    }

    /** Several lots of the same farmer on one receipt. */
    public ReceiptDialog(JFrame owner, List<StoredCrop> lots) {
        super(owner, Messages.get("receipt.title"), true); // true = modal
        this.lots = List.copyOf(lots);

        area = new JTextArea(lots.size() == 1 ? buildReceipt(lots.get(0)) : buildReceipt(lots));
        area.setEditable(false);
        // monospaced keeps English columns straight; Bangla needs a normal font to draw well
        area.setFont(Messages.isBangla()
                ? area.getFont().deriveFont(14f)
                : new Font(Font.MONOSPACED, Font.PLAIN, 13));
        area.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        JButton save = new JButton(Messages.get("receipt.save"));
        JButton print = new JButton(Messages.get("receipt.print"));
        JButton done = new JButton(Messages.get("receipt.done"));
        save.addActionListener(e -> saveToFile());
        print.addActionListener(e -> printReceipt());
        done.addActionListener(e -> dispose());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(save);
        buttons.add(print);
        buttons.add(done);

        setLayout(new BorderLayout());
        add(new JScrollPane(area), BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(done);
        pack();
        setLocationRelativeTo(owner);
    }

    /** STATIC helper: builds the text in the current language. */
    public static String buildReceipt(StoredCrop lot) {
        String line = "----------------------------------------";
        return String.join("\n",
                "        " + Messages.get("receipt.heading1"),
                "          " + Messages.get("receipt.heading2"),
                line,
                row("receipt.lotId", lot.getLotId()),
                row("receipt.farmer", lot.getFarmerName()),
                row("receipt.phone", lot.getPhone()),
                row("receipt.crop", Format.crop(lot)),
                row("receipt.storedOn", lot.getStoredOn().toString()),
                row("receipt.checkedOut", LocalDate.now().toString()),
                line,
                row("receipt.weight", Format.kg(lot.getWeightKg())),
                row("receipt.sacks", String.valueOf(lot.getSackCount())),
                row("receipt.rate", Messages.get("rate", Format.number(lot.rentPerKg()))),
                line,
                row("receipt.total", Format.money(lot.getTotalRent())),
                line,
                "      " + Messages.get("receipt.thanks"));
    }

    /** OVERLOADED: one receipt for all of a farmer's lots, with grand totals. */
    public static String buildReceipt(List<StoredCrop> lots) {
        StoredCrop first = lots.get(0);
        String line = "----------------------------------------";
        StringBuilder sb = new StringBuilder();
        sb.append("        ").append(Messages.get("receipt.heading1")).append('\n')
          .append("          ").append(Messages.get("receipt.heading2")).append('\n')
          .append(line).append('\n')
          .append(row("receipt.farmer", first.getFarmerName())).append('\n')
          .append(row("receipt.phone", first.getPhone())).append('\n')
          .append(row("receipt.checkedOut", LocalDate.now().toString())).append('\n')
          .append(line).append('\n')
          .append(Messages.get("receipt.items")).append(":\n");
        double kg = 0;
        double rent = 0;
        for (StoredCrop lot : lots) {
            sb.append(lot.getLotId()).append("  ").append(Format.crop(lot))
              .append("  (").append(lot.getStoredOn()).append(")\n")
              .append("    ").append(Messages.get("receipt.itemDetail", Format.kg(lot.getWeightKg()), lot.getSackCount(),
                      Messages.get("rate", Format.number(lot.rentPerKg())), Format.money(lot.getTotalRent())))
              .append('\n');
            kg += lot.getWeightKg();
            rent += lot.getTotalRent();
        }
        sb.append(line).append('\n')
          .append(row("receipt.totalWeight", Format.kg(kg))).append('\n')
          .append(row("receipt.total", Format.money(rent))).append('\n')
          .append(line).append('\n')
          .append("      ").append(Messages.get("receipt.thanks"));
        return sb.toString();
    }

    private static String row(String key, String value) {
        // English is padded into columns; Bangla letters have no fixed width, so no padding
        return Messages.isBangla()
                ? Messages.get(key) + ": " + value
                : String.format("%-13s: %s", Messages.get(key), value);
    }

    /** FILE I/O: writes the receipt to a text file chosen by the user. */
    private void saveToFile() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("receipt_" + lots.get(0).getLotId() + ".txt"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        try (PrintWriter out = new PrintWriter(file, StandardCharsets.UTF_8)) {
            out.println(area.getText());
            JOptionPane.showMessageDialog(this, Messages.get("receipt.saved", file.getAbsolutePath()));
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, Messages.get("receipt.saveFailed", ex.getMessage()),
                    Messages.get("receipt.failTitle"), JOptionPane.ERROR_MESSAGE);
        }
    }

    private void printReceipt() {
        try {
            area.print();
        } catch (PrinterException ex) {
            JOptionPane.showMessageDialog(this, Messages.get("receipt.printFailed", ex.getMessage()),
                    Messages.get("receipt.failTitle"), JOptionPane.ERROR_MESSAGE);
        }
    }
}
