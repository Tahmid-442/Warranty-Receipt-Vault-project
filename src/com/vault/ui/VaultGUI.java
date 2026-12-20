package com.vault.ui;

import com.vault.model.Purchase;
import com.vault.model.Warranty;
import com.vault.service.VaultService;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

public class VaultGUI extends JFrame {
    private final VaultService service;

    private final DefaultListModel<String> quickListModel = new DefaultListModel<>();
    private final JList<String> quickList = new JList<>(quickListModel);

    private final DefaultTableModel tableModel;
    private final JTable table;

    private final JComboBox<String> filterBox =
            new JComboBox<>(new String[]{"All Items", "Warranties Only", "Expiring Soon"});

    private final JLabel detailTitle = new JLabel("Select an item");
    private final JLabel detailMeta = new JLabel(" ");
    private final JLabel summaryLabel = new JLabel("Total: Tk 0.00");

    private List<Purchase> visibleItems = new ArrayList<>();

    public VaultGUI(VaultService service) {
        super("Warranty & Receipt Vault — Split View");
        this.service = service;

        String[] cols = {"Item", "Type", "Price", "Expires", "Status"};
        this.tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        this.table = new JTable(tableModel);
        table.setRowHeight(24);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(4).setCellRenderer(new StatusRenderer());

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(820, 460);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(8, 8));

        add(buildToolbar(), BorderLayout.NORTH);
        add(buildSplitWorkspace(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);

        wireEvents();
        refresh();
    }

    private JPanel buildToolbar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBorder(BorderFactory.createEmptyBorder(8, 10, 0, 10));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        JLabel title = new JLabel("Receipt Vault");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 16f));
        left.add(title);
        left.add(new JLabel("Filter:"));
        left.add(filterBox);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton addBtn = new JButton("+ Add Item");
        addBtn.addActionListener(e -> openAddDialog());
        right.add(addBtn);

        bar.add(left, BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private JSplitPane buildSplitWorkspace() {
        quickList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane leftPane = new JScrollPane(quickList);
        leftPane.setPreferredSize(new Dimension(210, 0));
        leftPane.setBorder(BorderFactory.createTitledBorder("Quick Queue"));

        JPanel rightStack = new JPanel(new BorderLayout(0, 8));
        JScrollPane tablePane = new JScrollPane(table);
        tablePane.setBorder(BorderFactory.createTitledBorder("Records"));
        rightStack.add(tablePane, BorderLayout.CENTER);
        rightStack.add(buildDetailCard(), BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftPane, rightStack);
        split.setDividerLocation(215);
        return split;
    }

    private JPanel buildDetailCard() {
        JPanel card = new JPanel(new BorderLayout(8, 4));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Selected Details"),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)
        ));

        detailTitle.setFont(detailTitle.getFont().deriveFont(Font.BOLD, 13f));
        JPanel textCol = new JPanel(new GridLayout(2, 1));
        textCol.add(detailTitle);
        textCol.add(detailMeta);

        JButton removeBtn = new JButton("Remove");
        removeBtn.addActionListener(e -> removeSelected());

        card.add(textCol, BorderLayout.CENTER);
        card.add(removeBtn, BorderLayout.EAST);
        return card;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBorder(BorderFactory.createEmptyBorder(0, 10, 8, 10));
        summaryLabel.setFont(summaryLabel.getFont().deriveFont(Font.BOLD));
        footer.add(new JLabel("Tip: Click a row or queue entry to inspect remaining days."), BorderLayout.WEST);
        footer.add(summaryLabel, BorderLayout.EAST);
        return footer;
    }

    private void wireEvents() {
        filterBox.addActionListener(e -> refresh());

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int idx = table.getSelectedRow();
                syncSelectionFromTable(idx);
            }
        });

        quickList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int idx = quickList.getSelectedIndex();
                if (idx >= 0 && idx < visibleItems.size()) {
                    table.setRowSelectionInterval(idx, idx);
                    showDetails(visibleItems.get(idx));
                }
            }
        });
    }

    private void openAddDialog() {
        JDialog dialog = new JDialog(this, "Add Purchase", true);
        dialog.setLayout(new GridLayout(5, 2, 8, 8));
        ((JPanel) dialog.getContentPane()).setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JTextField itemField = new JTextField();
        JTextField priceField = new JTextField();
        JCheckBox warrantyCheck = new JCheckBox("Has Warranty", true);
        JTextField monthsField = new JTextField("12");
        JButton saveBtn = new JButton("Save");
        JButton cancelBtn = new JButton("Cancel");

        warrantyCheck.addActionListener(e -> monthsField.setEnabled(warrantyCheck.isSelected()));

        dialog.add(new JLabel("Item name:"));
        dialog.add(itemField);
        dialog.add(new JLabel("Price (Tk):"));
        dialog.add(priceField);
        dialog.add(warrantyCheck);
        dialog.add(new JLabel("Warranty months:"));
        dialog.add(monthsField);
        dialog.add(saveBtn);
        dialog.add(cancelBtn);

        saveBtn.addActionListener(e -> {
            try {
                String name = itemField.getText().trim();
                double price = Double.parseDouble(priceField.getText().trim());
                if (name.isEmpty() || price < 0) {
                    throw new IllegalArgumentException();
                }
                LocalDate today = LocalDate.now();
                Purchase p = warrantyCheck.isSelected()
                        ? new Warranty(name, price, today, Integer.parseInt(monthsField.getText().trim()))
                        : new Purchase(name, price, today);

                service.add(p);
                dialog.dispose();
                refresh();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, "Enter a valid item name, price, and months.");
            }
        });

        cancelBtn.addActionListener(e -> dialog.dispose());
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void removeSelected() {
        int idx = table.getSelectedRow();
        if (idx < 0 || idx >= visibleItems.size()) {
            return;
        }
        Purchase target = visibleItems.get(idx);
        service.getAll().remove(target);
        refresh();
    }

    private void syncSelectionFromTable(int idx) {
        if (idx >= 0 && idx < visibleItems.size()) {
            quickList.setSelectedIndex(idx);
            showDetails(visibleItems.get(idx));
        } else {
            detailTitle.setText("Select an item");
            detailMeta.setText(" ");
        }
    }

    private void showDetails(Purchase p) {
        LocalDate today = LocalDate.now();
        long daysLeft = ChronoUnit.DAYS.between(today, p.getExpiryDate());
        String timing = daysLeft < 0
                ? "Expired " + Math.abs(daysLeft) + " day(s) ago"
                : daysLeft + " day(s) remaining";

        detailTitle.setText(p.getItem() + "  (Tk " + String.format("%.2f", p.getPrice()) + ")");
        detailMeta.setText("Purchased: " + p.getDate() + "   |   Expires: " + p.getExpiryDate() + "   |   " + timing);
    }

    private void refresh() {
        String mode = (String) filterBox.getSelectedItem();
        LocalDate today = LocalDate.now();
        visibleItems = new ArrayList<>();

        for (Purchase p : service.getAll()) {
            boolean isWarranty = p instanceof Warranty;
            long daysLeft = ChronoUnit.DAYS.between(today, p.getExpiryDate());

            if ("Warranties Only".equals(mode) && !isWarranty) {
                continue;
            }
            if ("Expiring Soon".equals(mode) && (daysLeft < 0 || daysLeft > 30)) {
                continue;
            }
            visibleItems.add(p);
        }

        tableModel.setRowCount(0);
        quickListModel.clear();

        for (Purchase p : visibleItems) {
            long daysLeft = ChronoUnit.DAYS.between(today, p.getExpiryDate());
            String status = daysLeft < 0 ? "Expired" : (daysLeft <= 30 ? "Soon" : "Active");
            String type = (p instanceof Warranty) ? "Warranty" : "Receipt";

            tableModel.addRow(new Object[]{
                    p.getItem(),
                    type,
                    String.format("Tk %.2f", p.getPrice()),
                    p.getExpiryDate(),
                    status
            });
            quickListModel.addElement("[" + status + "] " + p.getItem());
        }

        summaryLabel.setText(String.format("Total: Tk %.2f", service.totalSpend()));
        if (!visibleItems.isEmpty()) {
            table.setRowSelectionInterval(0, 0);
        } else {
            detailTitle.setText("No matching items");
            detailMeta.setText(" ");
        }
    }

    private static class StatusRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column
        ) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            if (!isSelected) {
                String status = String.valueOf(value);
                if ("Expired".equals(status)) {
                    c.setForeground(new Color(165, 38, 38));
                } else if ("Soon".equals(status)) {
                    c.setForeground(new Color(176, 108, 0));
                } else {
                    c.setForeground(new Color(28, 125, 68));
                }
            }
            return c;
        }
    }
}