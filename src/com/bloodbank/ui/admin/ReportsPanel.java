package com.bloodbank.ui.admin;

import com.bloodbank.controller.AdminController;
import com.bloodbank.model.Report;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * ReportsPanel - admin picks a report type and a date range, then views it
 * and exports it as CSV (FR-45, UC-31).
 * Owner: Nour
 */
public class ReportsPanel extends JPanel {

    private final AdminController controller = new AdminController();
    private final JComboBox<String> typeBox = new JComboBox<>(AdminController.REPORT_TYPES);
    private final JTextField fromField = new JTextField(10);
    private final JTextField toField = new JTextField(10);
    private final JTextArea output = new JTextArea();
    private Report lastReport;

    public ReportsPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // default range: first day of this month until today
        LocalDate today = LocalDate.now();
        fromField.setText(today.withDayOfMonth(1).toString());
        toField.setText(today.toString());

        JButton generateButton = new JButton("Generate");
        JButton exportButton = new JButton("Export to CSV");

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controls.add(new JLabel("Report:"));
        controls.add(typeBox);
        controls.add(new JLabel("From (yyyy-mm-dd):"));
        controls.add(fromField);
        controls.add(new JLabel("To:"));
        controls.add(toField);
        controls.add(generateButton);
        controls.add(exportButton);

        JLabel title = new JLabel("Reports");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 16f));
        JPanel top = new JPanel(new BorderLayout());
        top.add(title, BorderLayout.NORTH);
        top.add(controls, BorderLayout.CENTER);

        output.setEditable(false);
        output.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(output), BorderLayout.CENTER);

        generateButton.addActionListener(e -> generate());
        exportButton.addActionListener(e -> export());
    }

    private void generate() {
        LocalDate from;
        LocalDate to;
        try {
            from = LocalDate.parse(fromField.getText().trim());
            to = LocalDate.parse(toField.getText().trim());
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, "Dates must look like 2026-12-31.", "Invalid date", JOptionPane.ERROR_MESSAGE);
            return;
        }
        try {
            lastReport = controller.generateReport((String) typeBox.getSelectedItem(), from, to);
            output.setText(lastReport.toText());
            output.setCaretPosition(0);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void export() {
        if (lastReport == null) {
            JOptionPane.showMessageDialog(this, "Generate a report first.");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(lastReport.getType().replace(" ", "_") + "_" + lastReport.getTo() + ".csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try (FileWriter writer = new FileWriter(chooser.getSelectedFile())) {
            writer.write(lastReport.toCsv());
            JOptionPane.showMessageDialog(this, "Report saved to " + chooser.getSelectedFile().getAbsolutePath());
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Could not save file: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
