package gui;

import inventory.Inventory;
import model.*;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.util.ArrayList;

/** Simple Swing screen for the Toy Store Inventory. It only calls Inventory methods. */
public class InventoryGUI extends JFrame {

    // ---------- Colors and fonts ----------
    private static final Color SKY = new Color(41, 182, 246);
    private static final Color CREAM = new Color(253, 236, 186);
    private static final Color BROWN = new Color(84, 44, 8);
    private static final Color ORANGE = new Color(245, 140, 20);
    private static final Color GREEN = new Color(25, 175, 105);
    private static final Color TEAL = new Color(0, 185, 195);
    private static final Color BLUE = new Color(35, 140, 230);
    private static final Color RED = new Color(225, 55, 45);
    private static final Color LOW_ROW = new Color(255, 205, 190);
    private static final Font BOLD = new Font("SansSerif", Font.BOLD, 14);

    private static final String[] COLUMNS =
            {"ID", "Name", "Category", "Price (PHP)", "Qty", "Reorder", "Details", "Status"};
    private static final String[] CATEGORIES = {"Action Figure", "Board Game", "Building Set", "Snack"};
    private static final String[] EXTRA_LABELS = {"Brand:", "Minimum players:", "Piece count:", "Weight (grams):"};

    // ---------- Data ----------
    private final Inventory inventory = new Inventory();
    private ArrayList<Product> shown = new ArrayList<>();   // products currently in the table

    // ---------- Components ----------
    private final CardLayout cards = new CardLayout();
    private final JPanel cardPanel = new JPanel(cards);

    private final DefaultTableModel productModel = new DefaultTableModel(COLUMNS, 0);
    private final DefaultTableModel lowModel = new DefaultTableModel(COLUMNS, 0);
    private final DefaultTableModel historyModel = new DefaultTableModel(
            new String[]{"#", "Type", "Product ID", "Qty Changed", "Date & Time"}, 0);

    private final JTable productTable = makeTable(productModel, 70, 270, 120, 110, 60, 70, 140, 80);
    private final JTable lowTable = makeTable(lowModel, 70, 270, 120, 110, 60, 70, 140, 80);
    private final JTable historyTable = makeTable(historyModel, 60, 130, 120, 120, 220);

    private final JTextArea reportArea = new JTextArea();
    private final JLabel statsLabel = new JLabel("", JLabel.CENTER);
    private final JComboBox<String> searchBy = new JComboBox<>(new String[]{"Name", "ID"});
    private final JTextField searchField = new JTextField(16);
    private final JComboBox<String> sortBy = new JComboBox<>(new String[]{"Name", "Price", "Quantity"});
    private final JComboBox<String> sortOrder = new JComboBox<>(new String[]{"Ascending", "Descending"});

    public InventoryGUI() {
        super("Toy Store Inventory Management System");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1150, 740);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(SKY);
        root.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        setContentPane(root);

        // --- top: title and totals ---
        JLabel title = new JLabel("TOY STORE INVENTORY", JLabel.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 28));
        title.setForeground(Color.WHITE);
        title.setOpaque(true);
        title.setBackground(ORANGE);

        statsLabel.setFont(BOLD);
        statsLabel.setForeground(Color.WHITE);
        statsLabel.setOpaque(true);
        statsLabel.setBackground(BROWN);
        statsLabel.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));

        JPanel top = new JPanel(new GridLayout(2, 1, 0, 8));
        top.setOpaque(false);
        top.add(title);
        top.add(statsLabel);
        root.add(top, BorderLayout.NORTH);

        // --- middle: the pages ---
        cardPanel.setBackground(CREAM);
        cardPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BROWN, 3), BorderFactory.createEmptyBorder(10, 10, 10, 10)));
        cardPanel.add(buildProductsPage(), "Products");
        cardPanel.add(new JScrollPane(lowTable), "Low Stock");
        cardPanel.add(new JScrollPane(reportArea), "Summary Report");
        cardPanel.add(new JScrollPane(historyTable), "History");
        root.add(cardPanel, BorderLayout.CENTER);

        reportArea.setEditable(false);
        reportArea.setFont(new Font("Monospaced", Font.PLAIN, 15));
        reportArea.setMargin(new Insets(10, 12, 10, 12));

        // --- bottom: page buttons ---
        JPanel nav = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 10));
        nav.setBackground(new Color(67, 170, 60));
        for (String page : new String[]{"Products", "Low Stock", "Summary Report", "History"}) {
            nav.add(makeButton(page, ORANGE, () -> {
                refreshAll();
                cards.show(cardPanel, page);
            }));
        }
        root.add(nav, BorderLayout.SOUTH);

        refreshAll();
    }

    /** Page 1: search, sort, the table and the action buttons. */
    private JPanel buildProductsPage() {
        JPanel searchRow = makePanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchRow.add(new JLabel("Search by:"));
        searchRow.add(searchBy);
        searchRow.add(searchField);
        searchRow.add(makeButton("Search", TEAL, this::searchProducts));
        searchRow.add(makeButton("Show All", TEAL, () -> {
            searchField.setText("");
            refreshAll();
        }));

        JPanel sortRow = makePanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        sortRow.add(new JLabel("Sort by:"));
        sortRow.add(sortBy);
        sortRow.add(sortOrder);
        sortRow.add(makeButton("Sort", TEAL, this::sortProducts));

        JPanel top = makePanel(new GridLayout(2, 1, 0, 6));
        top.add(searchRow);
        top.add(sortRow);

        JPanel buttons = makePanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        buttons.add(makeButton("Add", GREEN, this::addProduct));
        buttons.add(makeButton("Edit", ORANGE, this::editProduct));
        buttons.add(makeButton("Delete", RED, this::deleteProduct));
        buttons.add(makeButton("Stock In", TEAL, () -> changeStock(true)));
        buttons.add(makeButton("Stock Out", BLUE, () -> changeStock(false)));

        JPanel page = makePanel(new BorderLayout(0, 8));
        page.add(top, BorderLayout.NORTH);
        page.add(new JScrollPane(productTable), BorderLayout.CENTER);
        page.add(buttons, BorderLayout.SOUTH);
        return page;
    }

    // =====================================================================
    //  Showing data
    // =====================================================================

    /** Reloads every page from Inventory. */
    private void refreshAll() {
        showProducts(inventory.getProducts());
        fillTable(lowModel, inventory.getLowStock());

        historyModel.setRowCount(0);
        for (StockTransaction t : inventory.getTransactions()) {
            historyModel.addRow(new Object[]{t.getTransactionId(), t.getType(), t.getProductId(),
                    t.getQuantityChanged(), t.getTimestamp()});
        }

        reportArea.setText(inventory.getSummaryReport());
        statsLabel.setText(String.format("Products: %d      Units: %,d      Total Value: PHP %,.2f      Low Stock: %d",
                inventory.getProductCount(), inventory.getTotalUnits(),
                inventory.getTotalValue(), inventory.getLowStock().size()));
    }

    private void showProducts(ArrayList<Product> list) {
        shown = list;
        fillTable(productModel, list);
    }

    private void fillTable(DefaultTableModel model, ArrayList<Product> list) {
        model.setRowCount(0);
        for (Product p : list) {
            model.addRow(new Object[]{p.getId(), p.getName(), p.getCategory(),
                    String.format("%,.2f", p.getUnitPrice()), p.getQuantity(), p.getReorderLevel(),
                    p.getCategoryDetails(), p.isLowStock() ? "LOW" : "OK"});
        }
    }

    // =====================================================================
    //  Button actions
    // =====================================================================

    private void searchProducts() {
        ArrayList<Product> results = new ArrayList<>();
        if (searchBy.getSelectedItem().equals("ID")) {
            Product found = inventory.findById(searchField.getText());
            if (found != null) {
                results.add(found);
            }
        } else {
            results = inventory.searchByName(searchField.getText());
        }

        if (results.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No products found.");
        } else {
            showProducts(results);
        }
    }

    private void sortProducts() {
        // "Name" / "Price" / "Quantity" -> "name" / "price" / "quantity"
        String field = ((String) sortBy.getSelectedItem()).toLowerCase();
        inventory.sortProducts(field, sortOrder.getSelectedIndex() == 0);
        refreshAll();
    }

    private void addProduct() {
        ProductForm form = new ProductForm(null);
        showForm("Add Product", form, () -> {
            if (!inventory.addProduct(form.buildProduct())) {
                throw new IllegalArgumentException("A product with that ID already exists.");
            }
            refreshAll();
        });
    }

    private void editProduct() {
        Product selected = getSelectedProduct();
        if (selected == null) {
            return;
        }
        ProductForm form = new ProductForm(selected);
        showForm("Edit Product", form, () -> {
            inventory.updateProduct(selected.getId(), form.nameField.getText(),
                    Double.parseDouble(form.priceField.getText().trim()),
                    Integer.parseInt(form.reorderField.getText().trim()),
                    form.extraField.getText());
            refreshAll();
        });
    }

    private void deleteProduct() {
        Product selected = getSelectedProduct();
        if (selected == null) {
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this,
                "Delete " + selected.getName() + " (" + selected.getId() + ")?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            inventory.deleteProduct(selected.getId());
            refreshAll();
        }
    }

    /** Stock In (true) or Stock Out (false) for the selected product. */
    private void changeStock(boolean stockIn) {
        Product selected = getSelectedProduct();
        if (selected == null) {
            return;
        }
        String text = JOptionPane.showInputDialog(this, "How many units to "
                + (stockIn ? "add to " : "remove from ") + selected.getName() + "?");
        if (text == null) {
            return; // cancelled
        }

        try {
            int amount = Integer.parseInt(text.trim());
            boolean nowLow = false;
            if (stockIn) {
                inventory.stockIn(selected.getId(), amount);
            } else {
                nowLow = inventory.stockOut(selected.getId(), amount);
            }
            refreshAll();
            if (nowLow) {
                JOptionPane.showMessageDialog(this,
                        "WARNING: " + selected.getName() + " is now at or below its reorder level!\n"
                                + "Quantity: " + selected.getQuantity()
                                + "   Reorder level: " + selected.getReorderLevel(),
                        "Low Stock Warning", JOptionPane.WARNING_MESSAGE);
            }
        } catch (IllegalArgumentException e) {
            showError(e);
        }
    }

    // =====================================================================
    //  Helpers
    // =====================================================================

    /** Shows the form again after an error, so the user does not have to retype everything. */
    private void showForm(String title, ProductForm form, Runnable save) {
        while (JOptionPane.showConfirmDialog(this, form, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                save.run();
                return;
            } catch (IllegalArgumentException e) {
                showError(e);
            }
        }
    }

    /** The product of the selected row, or null (with a message) if nothing is selected. */
    private Product getSelectedProduct() {
        int row = productTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a product in the table first.");
            return null;
        }
        return shown.get(row);
    }

    /** NumberFormatException is a kind of IllegalArgumentException, so it lands here too. */
    private void showError(IllegalArgumentException e) {
        String message = (e instanceof NumberFormatException) ? "Please enter a valid number." : e.getMessage();
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    private static JPanel makePanel(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setBackground(CREAM);
        return panel;
    }

    private static JButton makeButton(String text, Color color, Runnable action) {
        JButton button = new JButton(text);
        button.setBackground(color);
        button.setForeground(Color.WHITE);
        button.setFont(BOLD);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.WHITE, 2), BorderFactory.createEmptyBorder(6, 16, 6, 16)));
        button.addActionListener(e -> action.run());
        return button;
    }

    private static JTable makeTable(DefaultTableModel model, int... columnWidths) {
        JTable table = new JTable(model);
        table.setRowHeight(26);
        table.setFillsViewportHeight(true);
        table.setDefaultEditor(Object.class, null);                 // cells cannot be edited
        table.setDefaultRenderer(Object.class, new RowRenderer());  // red rows for LOW stock
        table.setSelectionBackground(new Color(255, 180, 70));
        table.setSelectionForeground(BROWN);

        JTableHeader header = table.getTableHeader();
        header.setBackground(ORANGE);
        header.setForeground(Color.WHITE);
        header.setFont(BOLD);
        header.setReorderingAllowed(false);

        for (int i = 0; i < columnWidths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(columnWidths[i]);
        }
        return table;
    }

    /** Paints a row light red when its last column says "LOW". */
    private static class RowRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focus, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focus, row, column);
            boolean low = "LOW".equals(table.getValueAt(row, table.getColumnCount() - 1));
            if (!selected) {
                setBackground(low ? LOW_ROW : Color.WHITE);
            }
            return this;
        }
    }

    // =====================================================================
    //  Add / Edit form (Edit = existing product is given)
    // =====================================================================

    private static class ProductForm extends JPanel {
        private final JComboBox<String> categoryBox = new JComboBox<>(CATEGORIES);
        private final JTextField idField = new JTextField(15);
        private final JTextField nameField = new JTextField(15);
        private final JTextField priceField = new JTextField(15);
        private final JTextField quantityField = new JTextField(15);
        private final JTextField reorderField = new JTextField(15);
        private final JTextField extraField = new JTextField(15);
        private final JLabel extraLabel = new JLabel(EXTRA_LABELS[0]);

        ProductForm(Product existing) {
            super(new GridLayout(0, 2, 8, 8));
            add(new JLabel("Category:"));
            add(categoryBox);
            add(new JLabel("Product ID:"));
            add(idField);
            add(new JLabel("Name:"));
            add(nameField);
            add(new JLabel("Unit price (PHP):"));
            add(priceField);
            add(new JLabel("Quantity:"));
            add(quantityField);
            add(new JLabel("Reorder level:"));
            add(reorderField);
            add(extraLabel);
            add(extraField);

            // the last label depends on the category
            categoryBox.addActionListener(e -> extraLabel.setText(EXTRA_LABELS[categoryBox.getSelectedIndex()]));

            if (existing != null) {   // Edit: fill the form; ID, category and quantity stay fixed
                categoryBox.setSelectedItem(existing.getCategory());
                idField.setText(existing.getId());
                nameField.setText(existing.getName());
                priceField.setText(String.valueOf(existing.getUnitPrice()));
                quantityField.setText(String.valueOf(existing.getQuantity()));
                reorderField.setText(String.valueOf(existing.getReorderLevel()));
                extraField.setText(existing.getSpecificFieldValue());
                categoryBox.setEnabled(false);
                idField.setEnabled(false);
                quantityField.setEnabled(false);
            }
        }

        /** Makes the right subclass. Wrong numbers or invalid values throw IllegalArgumentException. */
        Product buildProduct() {
            String id = idField.getText();
            String name = nameField.getText();
            double price = Double.parseDouble(priceField.getText().trim());
            int quantity = Integer.parseInt(quantityField.getText().trim());
            int reorder = Integer.parseInt(reorderField.getText().trim());
            String extra = extraField.getText().trim();

            switch (categoryBox.getSelectedIndex()) {
                case 0:
                    return new ActionFigure(id, name, price, quantity, reorder, extra);
                case 1:
                    return new BoardGame(id, name, price, quantity, reorder, Integer.parseInt(extra));
                case 2:
                    return new BuildingSet(id, name, price, quantity, reorder, Integer.parseInt(extra));
                default:
                    return new Snack(id, name, price, quantity, reorder, Double.parseDouble(extra));
            }
        }
    }

    // =====================================================================

    public static void main(String[] args) {
        // colors for the pop-up dialogs
        UIManager.put("Panel.background", CREAM);
        UIManager.put("OptionPane.background", CREAM);
        UIManager.put("OptionPane.messageForeground", BROWN);

        SwingUtilities.invokeLater(() -> new InventoryGUI().setVisible(true));
    }
}
