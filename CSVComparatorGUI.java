import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.io.*;

public class CSVComparatorGUI extends JFrame {
    private JTextField masterFileField, changesFileField, searchField;
    private JButton browseMasterBtn, browseChangesBtn, runCompareBtn, clearBtn;
    private JTable table, summaryTable, newJoineesTable;
    private DefaultTableModel tableModel, summaryTableModel, newJoineesTableModel;
    private JFileChooser fileChooser;
    private java.util.List<java.util.Map<String, String>> masterData = new java.util.ArrayList<>();
    private java.util.List<java.util.Map<String, String>> changesData = new java.util.ArrayList<>();
    private java.util.List<String> headers = new java.util.ArrayList<>();

    public CSVComparatorGUI() {
        setTitle("CSV Comparison Tool");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1100, 700);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        // Top panel for file selection
        JPanel topPanel = new JPanel(new GridLayout(3, 3, 5, 5));
        masterFileField = new JTextField();
        changesFileField = new JTextField();
        browseMasterBtn = new JButton("Browse");
        browseChangesBtn = new JButton("Browse");
        runCompareBtn = new JButton("Run Comparison");
        clearBtn = new JButton("Clear File Contents");

        topPanel.add(new JLabel("Master CSV File"));
        topPanel.add(masterFileField);
        topPanel.add(browseMasterBtn);
        topPanel.add(new JLabel("Changes CSV File"));
        topPanel.add(changesFileField);
        topPanel.add(browseChangesBtn);
        topPanel.add(runCompareBtn);
        topPanel.add(clearBtn);
        topPanel.add(new JLabel()); // filler

        add(topPanel, BorderLayout.NORTH);

        // Tabbed pane
        JTabbedPane tabbedPane = new JTabbedPane();

        //Comparison Tab
        JPanel comparisonPanel = new JPanel(new BorderLayout());
        tableModel = new DefaultTableModel();
        table = new JTable(tableModel);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        JScrollPane scrollPane = new JScrollPane(table, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, 
		JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        comparisonPanel.add(scrollPane, BorderLayout.CENTER);

        // Summary table for field change counts
        summaryTableModel = new DefaultTableModel(new String[]{"Field", "No. of Changes"}, 0);
        summaryTable = new JTable(summaryTableModel);
        summaryTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        JScrollPane summaryScrollPane = new JScrollPane(summaryTable);
        summaryScrollPane.setPreferredSize(new Dimension(300, 150));
        comparisonPanel.add(summaryScrollPane, BorderLayout.SOUTH);

        //New Joinees Tab
        JPanel newJoineesPanel = new JPanel(new BorderLayout());
        newJoineesTableModel = new DefaultTableModel();
        newJoineesTable = new JTable(newJoineesTableModel);
        newJoineesTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        JScrollPane newJoineesScrollPane = new JScrollPane(newJoineesTable, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, 
		JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        newJoineesPanel.add(newJoineesScrollPane, BorderLayout.CENTER);

        // Add tabs
        tabbedPane.addTab("Comparison", comparisonPanel);
        tabbedPane.addTab("New Joinees", newJoineesPanel);
        add(tabbedPane, BorderLayout.CENTER);

        // Bottom panel for search
        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        searchField = new JTextField(20);
        JButton searchBtn = new JButton("Search");
        JButton clearSearchBtn = new JButton("Clear");
        bottomPanel.add(new JLabel("Search:"));
        bottomPanel.add(searchField);
        bottomPanel.add(searchBtn);
        bottomPanel.add(clearSearchBtn);
        add(bottomPanel, BorderLayout.SOUTH);

        fileChooser = new JFileChooser();

        // Action Listeners
        browseMasterBtn.addActionListener(e -> chooseFile(masterFileField));
        browseChangesBtn.addActionListener(e -> chooseFile(changesFileField));
        runCompareBtn.addActionListener(e -> runComparison());
        clearBtn.addActionListener(e -> clearTable());
        searchBtn.addActionListener(e -> searchCurrentTab(tabbedPane));
        clearSearchBtn.addActionListener(e -> {
            searchField.setText("");
            reloadCurrentTab(tabbedPane);
        });
    }

    private void chooseFile(JTextField field) {
        if (fileChooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            field.setText(fileChooser.getSelectedFile().getAbsolutePath());
        }
    }

    private void runComparison() {
        String masterPath = masterFileField.getText();
        String changesPath = changesFileField.getText();
        if (masterPath.isEmpty() || changesPath.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please select both files.");
            return;
        }
        try {
            masterData = readCSVToListOfMaps(masterPath);
            changesData = readCSVToListOfMaps(changesPath);
            java.util.Map<String, java.util.Map<String, String>> masterMap = mapBySAIL_PERNO(masterData);
            java.util.Map<String, java.util.Map<String, String>> changedMap = mapBySAIL_PERNO(changesData);
            java.util.List<String[]> diffRows = getDifferencesRows(masterMap, changedMap);
            showDiffsInTable(diffRows);
            showFieldChangeSummary(diffRows);
            showNewJoineesTable(masterMap, changedMap);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage());
        }
    }

    private void loadCSVToTable(String filePath) {
        if (filePath.isEmpty()) return;
        try {
            java.util.List<java.util.Map<String, String>> data = readCSVToListOfMaps(filePath);
            if (data.isEmpty()) return;
            headers = new java.util.ArrayList<>(data.get(0).keySet());
            tableModel.setColumnIdentifiers(headers.toArray());
            tableModel.setRowCount(0);
            for (java.util.Map<String, String> row : data) {
                tableModel.addRow(headers.stream().map(row::get).toArray());
            }
            for (int i = 0; i < table.getColumnCount(); i++) {
                table.getColumnModel().getColumn(i).setPreferredWidth(120);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage());
        }
    }

    private void clearTable() {
        tableModel.setRowCount(0);
    }

    private void searchCurrentTab(JTabbedPane tabbedPane) {
        int selectedTab = tabbedPane.getSelectedIndex();
        String query = searchField.getText().trim().toLowerCase();
        if (query.isEmpty()) return;
        if (selectedTab == 0) { // Comparison tab
            filterTable(table, tableModel, query);
        } else if (selectedTab == 1) { // New Joinees tab
            filterTable(newJoineesTable, newJoineesTableModel, query);
        }
    }

    private void reloadCurrentTab(JTabbedPane tabbedPane) {
        int selectedTab = tabbedPane.getSelectedIndex();
        if (selectedTab == 0) {
            runComparison(); // reloads comparison data
        } else if (selectedTab == 1) {
            runComparison(); // reloads new joinees data 
        }
    }

    private void filterTable(JTable table, DefaultTableModel originalModel, String query) {
        DefaultTableModel filteredModel = new DefaultTableModel();
        // Copy column headers
        for (int i = 0; i < originalModel.getColumnCount(); i++) {
            filteredModel.addColumn(originalModel.getColumnName(i));
        }
        // Filter rows
        for (int i = 0; i < originalModel.getRowCount(); i++) {
            boolean match = false;
            for (int j = 0; j < originalModel.getColumnCount(); j++) {
                Object val = originalModel.getValueAt(i, j);
                if (val != null && val.toString().toLowerCase().contains(query)) {
                    match = true;
                    break;
                }
            }
            if (match) {
                Object[] row = new Object[originalModel.getColumnCount()];
                for (int j = 0; j < originalModel.getColumnCount(); j++) {
                    row[j] = originalModel.getValueAt(i, j);
                }
                filteredModel.addRow(row);
            }
        }
        table.setModel(filteredModel);
        
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(120);
        }
    }

    //CSV and Comparison Logic (adapted from file.java) 
    private java.util.List<java.util.Map<String, String>> readCSVToListOfMaps(String filePath) throws IOException {
        java.util.List<java.util.Map<String, String>> list = new java.util.ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(filePath))) {
            String[] headers = br.readLine().split(",");
            String line;
            while ((line = br.readLine()) != null) {
                String[] values = line.split(",", -1);
                java.util.Map<String, String> map = new java.util.HashMap<>();
                for (int i = 0; i < headers.length; i++) {
                    map.put(headers[i].trim(), i < values.length ? values[i].trim() : "");
                }
                list.add(map);
            }
        }
        return list;
    }

    private java.util.Map<String, java.util.Map<String, String>> mapBySAIL_PERNO(
	java.util.List<java.util.Map<String, String>> dataList) {
        java.util.Map<String, java.util.Map<String, String>> result = new java.util.HashMap<>();
        for (java.util.Map<String, String> entry : dataList) {
            String perno = entry.get("SAIL_PERNO");
            if (perno != null && !perno.isEmpty()) {
                result.put(perno, entry);
            }
        }
        return result;
    }

    private java.util.List<String[]> getDifferencesRows(java.util.Map<String, java.util.Map<String, String>> master,
                                             java.util.Map<String, java.util.Map<String, String>> changed) {
        java.util.List<String[]> rows = new java.util.ArrayList<>();
        java.util.Map<String, Integer> changeCountMap = new java.util.HashMap<>();
        // First, count total changes per SAIL_PERNO
        for (String perno : master.keySet()) {
            if (changed.containsKey(perno)) {
                java.util.Map<String, String> original = master.get(perno);
                java.util.Map<String, String> modified = changed.get(perno);
                int count = 0;
                for (String key : original.keySet()) {
                    if (key.equals("SAIL_PERNO")) continue;
                    String valOriginal = original.getOrDefault(key, "");
                    String valChanged = modified.getOrDefault(key, "");
                    if (!valOriginal.equals(valChanged)) {
                        count++;
                    }
                }
                if (count > 0) {
                    changeCountMap.put(perno, count);
                }
            }
        }
        // Now, add rows for each change
        for (String perno : master.keySet()) {
            if (changed.containsKey(perno) && changeCountMap.containsKey(perno)) {
                java.util.Map<String, String> original = master.get(perno);
                java.util.Map<String, String> modified = changed.get(perno);
                String name = original.getOrDefault("NAME", "");
                int totalChanges = changeCountMap.get(perno);
                for (String key : original.keySet()) {
                    if (key.equals("SAIL_PERNO")) continue;
                    String valOriginal = original.getOrDefault(key, "");
                    String valChanged = modified.getOrDefault(key, "");
                    if (!valOriginal.equals(valChanged)) {
                        rows.add(new String[]{perno, name, key, valOriginal, valChanged, String.valueOf(totalChanges)});
                    }
                }
            }
        }
        return rows;
    }

    private void showDiffsInTable(java.util.List<String[]> diffRows) {
        String[] diffHeaders = {"SAIL_PERNO", "NAME", "Field", "Old", "New", "Total Changes"};
        tableModel.setColumnIdentifiers(diffHeaders);
        tableModel.setRowCount(0);
        for (String[] row : diffRows) {
            tableModel.addRow(row);
        }
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(120);
        }
    }

    private void showFieldChangeSummary(java.util.List<String[]> diffRows) {
        java.util.Map<String, Integer> fieldCount = new java.util.HashMap<>();
        for (String[] row : diffRows) {
            String field = row[2]; // Field column
            fieldCount.put(field, fieldCount.getOrDefault(field, 0) + 1);
        }
        summaryTableModel.setRowCount(0);
        for (java.util.Map.Entry<String, Integer> entry : fieldCount.entrySet()) {
            summaryTableModel.addRow(new Object[]{entry.getKey(), entry.getValue()});
        }
        for (int i = 0; i < summaryTable.getColumnCount(); i++) {
            summaryTable.getColumnModel().getColumn(i).setPreferredWidth(120);
        }
    }

    private void showNewJoineesTable(java.util.Map<String, java.util.Map<String, String>> masterMap,
                                     java.util.Map<String, java.util.Map<String, String>> changedMap) {
        java.util.List<String> allHeaders = new java.util.ArrayList<>();
        if (!changesData.isEmpty()) {
            allHeaders.addAll(changesData.get(0).keySet());
        }
        newJoineesTableModel.setColumnIdentifiers(allHeaders.toArray());
        newJoineesTableModel.setRowCount(0);
        for (java.util.Map<String, String> row : changesData) {
            String perno = row.get("SAIL_PERNO");
            if (perno != null && !perno.isEmpty() && !masterMap.containsKey(perno)) {
                java.util.List<String> rowData = new java.util.ArrayList<>();
                for (String h : allHeaders) {
                    rowData.add(row.getOrDefault(h, ""));
                }
                newJoineesTableModel.addRow(rowData.toArray());
            }
        }
        for (int i = 0; i < newJoineesTable.getColumnCount(); i++) {
            newJoineesTable.getColumnModel().getColumn(i).setPreferredWidth(120);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new CSVComparatorGUI().setVisible(true));
    }
} 