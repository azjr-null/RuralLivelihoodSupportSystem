package rlsms.ui;

import rlsms.exception.DuplicateBeneficiaryException;
import rlsms.exception.InvalidBeneficiaryDataException;
import rlsms.exception.SchemeNotEligibleException;
import rlsms.model.*;
import rlsms.net.CentralReportServer;
import rlsms.net.ReportClient;
import rlsms.service.AllocationService;
import rlsms.service.ConcurrencyDemo;
import rlsms.util.ReportFormatter;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

/** Swing desktop interface: Registration, Scheme Allocation & Concurrency Demo, Reports & Sync. */
public class RuralLivelihoodAppGUI extends JFrame {
    private final AllocationService service = new AllocationService();
    private final Path dataDir = Paths.get("data");
    private CentralReportServer localServer;

    // registration tab
    private final JTextField nameField = new JTextField(18), villageField = new JTextField(18),
            ageField = new JTextField(6), incomeField = new JTextField(10), phoneField = new JTextField(12);
    private final DefaultTableModel beneficiaryModel = model("ID", "Name", "Village", "Age", "Income (Rs)", "Category", "Phone");

    // allocation tab
    private final DefaultComboBoxModel<String> beneficiaryCombo = new DefaultComboBoxModel<>();
    private final DefaultComboBoxModel<String> schemeCombo = new DefaultComboBoxModel<>();
    private final DefaultTableModel schemeModel = model("ID", "Scheme", "Type", "Grant (Rs)", "Slots left", "Max slots");
    private final JTextArea demoOutput = new JTextArea(8, 60);
    private final JSpinner threadSpinner = new JSpinner(new SpinnerNumberModel(10, 2, 200, 1));
    private final JSpinner slotSpinner = new JSpinner(new SpinnerNumberModel(3, 1, 100, 1));

    // reports tab
    private final DefaultComboBoxModel<String> villageFilter = new DefaultComboBoxModel<>();
    private final JComboBox<String> villageFilterBox = new JComboBox<>(villageFilter);
    private final DefaultTableModel recordModel = model("Record", "Beneficiary", "Scheme", "Amount (Rs)", "Status", "Date");
    private final JTextArea reportArea = new JTextArea(14, 60);
    private final JTextField hostField = new JTextField("localhost", 10), portField = new JTextField("5050", 5);
    private final JLabel statusLabel = new JLabel("Ready");

    public RuralLivelihoodAppGUI() {
        super("Rural Livelihood Support Management System");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) { }

        try { service.loadAll(dataDir); } catch (IOException e) { status("Could not load saved data: " + e.getMessage()); }
        service.seedDefaultSchemes();
        service.startSummaryDaemon(2000);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Beneficiary Registration", buildRegistrationTab());
        tabs.addTab("Scheme Allocation & Concurrency Demo", buildAllocationTab());
        tabs.addTab("Reports & Sync", buildReportsTab());
        add(tabs, BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));

        refreshAll();
        setSize(980, 700);
        setLocationRelativeTo(null);
    }

    // ------------------------------------------------------------------ tabs
    private JPanel buildRegistrationTab() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("New beneficiary"));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 6, 4, 6);
        c.anchor = GridBagConstraints.WEST;
        String[] labels = {"Full name", "Village", "Age", "Annual income (Rs)", "Mobile (10 digits)"};
        JComponent[] fields = {nameField, villageField, ageField, incomeField, phoneField};
        for (int i = 0; i < labels.length; i++) {
            c.gridx = 0; c.gridy = i; form.add(new JLabel(labels[i]), c);
            c.gridx = 1; form.add(fields[i], c);
        }
        JButton register = new JButton("Register");
        register.addActionListener(e -> onRegister());
        c.gridx = 1; c.gridy = labels.length; form.add(register, c);

        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        p.add(form, BorderLayout.NORTH);
        p.add(new JScrollPane(new JTable(beneficiaryModel)), BorderLayout.CENTER);
        return p;
    }

    private JPanel buildAllocationTab() {
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        top.setBorder(BorderFactory.createTitledBorder("Allocate a scheme"));
        JComboBox<String> bBox = new JComboBox<>(beneficiaryCombo);
        JComboBox<String> sBox = new JComboBox<>(schemeCombo);
        JButton allocate = new JButton("Allocate");
        allocate.addActionListener(e -> onAllocate((String) bBox.getSelectedItem(), (String) sBox.getSelectedItem()));
        top.add(new JLabel("Beneficiary:")); top.add(bBox);
        top.add(new JLabel("Scheme:")); top.add(sBox);
        top.add(allocate);

        JPanel demo = new JPanel(new BorderLayout(4, 4));
        demo.setBorder(BorderFactory.createTitledBorder("Concurrency demo (private sandbox - does not touch real data)"));
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        controls.add(new JLabel("Officer threads:")); controls.add(threadSpinner);
        controls.add(new JLabel("Available slots:")); controls.add(slotSpinner);
        JButton unsafe = new JButton("Run UNSYNCHRONIZED");
        JButton safe = new JButton("Run SYNCHRONIZED");
        unsafe.addActionListener(e -> runDemo(false));
        safe.addActionListener(e -> runDemo(true));
        controls.add(unsafe); controls.add(safe);
        demoOutput.setEditable(false);
        demoOutput.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        demo.add(controls, BorderLayout.NORTH);
        demo.add(new JScrollPane(demoOutput), BorderLayout.CENTER);

        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        p.add(top, BorderLayout.NORTH);
        p.add(new JScrollPane(new JTable(schemeModel)), BorderLayout.CENTER);
        p.add(demo, BorderLayout.SOUTH);
        return p;
    }

    private JPanel buildReportsTab() {
        JPanel filter = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filter.add(new JLabel("Village filter:"));
        filter.add(villageFilterBox);
        JButton refresh = new JButton("Apply filter / Refresh report");
        refresh.addActionListener(e -> refreshRecordsAndReport());
        filter.add(refresh);

        reportArea.setEditable(false);
        reportArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                new JScrollPane(new JTable(recordModel)), new JScrollPane(reportArea));
        split.setResizeWeight(0.35);

        JPanel sync = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        sync.setBorder(BorderFactory.createTitledBorder("Persistence & network sync"));
        JButton save = new JButton("Save to CSV");
        JButton load = new JButton("Reload from CSV");
        JButton startServer = new JButton("Start local server");
        JButton send = new JButton("Send report (TCP)");
        save.addActionListener(e -> onSave(true));
        load.addActionListener(e -> onLoad());
        startServer.addActionListener(e -> onStartServer());
        send.addActionListener(e -> onSend());
        sync.add(save); sync.add(load);
        sync.add(new JLabel("Host:")); sync.add(hostField);
        sync.add(new JLabel("Port:")); sync.add(portField);
        sync.add(startServer); sync.add(send);

        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        p.add(filter, BorderLayout.NORTH);
        p.add(split, BorderLayout.CENTER);
        p.add(sync, BorderLayout.SOUTH);
        return p;
    }

    // ------------------------------------------------------------------ actions
    private void onRegister() {
        try {
            int age;
            long income;
            try {
                age = Integer.parseInt(ageField.getText().trim());
                income = Long.parseLong(incomeField.getText().trim());
            } catch (NumberFormatException nfe) {
                throw new InvalidBeneficiaryDataException("Age and income must be whole numbers.");
            }
            Beneficiary b = service.registerBeneficiary(nameField.getText(), villageField.getText(), age, income, phoneField.getText());
            for (JTextField f : new JTextField[]{nameField, villageField, ageField, incomeField, phoneField}) f.setText("");
            refreshAll();
            onSave(false);
            status("Registered " + b.getName() + " as " + b.getId() + " (" + b.getIncomeCategory() + ")");
        } catch (InvalidBeneficiaryDataException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Invalid data", JOptionPane.ERROR_MESSAGE);
        } catch (DuplicateBeneficiaryException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Duplicate registration", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void onAllocate(String beneficiaryItem, String schemeItem) {
        if (beneficiaryItem == null || schemeItem == null) {
            JOptionPane.showMessageDialog(this, "Register a beneficiary and select a scheme first.");
            return;
        }
        try {
            SupportRecord r = service.allocateScheme(idOf(beneficiaryItem), idOf(schemeItem));
            refreshAll();
            onSave(false);
            status("Allocated: " + r);
        } catch (SchemeNotEligibleException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Not eligible", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void runDemo(boolean safe) {
        final int threads = (Integer) threadSpinner.getValue();
        final int slots = (Integer) slotSpinner.getValue();
        status("Running " + (safe ? "synchronized" : "unsynchronized") + " demo...");
        new Thread(() -> {
            String text;
            try { text = ConcurrencyDemo.run(threads, slots, safe).toString(); }
            catch (RuntimeException ex) { text = "Demo failed: " + ex.getMessage(); }
            final String line = text;
            SwingUtilities.invokeLater(() -> { demoOutput.append(line + "\n"); status("Demo finished"); });
        }, "demo-runner").start();
    }

    private void onSave(boolean verbose) {
        try {
            service.saveAll(dataDir);
            if (verbose) status("Saved CSV files to " + dataDir.toAbsolutePath());
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Save failed: " + ex.getMessage(), "I/O error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void onLoad() {
        try {
            service.loadAll(dataDir);
            service.seedDefaultSchemes();
            refreshAll();
            status("Reloaded data from " + dataDir.toAbsolutePath());
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Load failed: " + ex.getMessage(), "I/O error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void onStartServer() {
        if (localServer != null && localServer.isRunning()) { status("Local server already running on port " + localServer.getPort()); return; }
        try {
            localServer = new CentralReportServer(Integer.parseInt(portField.getText().trim()));
            localServer.start();
            status("Local CentralReportServer listening on port " + localServer.getPort());
        } catch (IOException | NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Could not start server: " + ex.getMessage(), "Network error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** TCP call runs on a background thread so the Event Dispatch Thread never freezes; result comes back via invokeLater. */
    private void onSend() {
        final String host = hostField.getText().trim();
        final String report = ReportFormatter.formatReport(service, (String) villageFilterBox.getSelectedItem());
        final int port;
        try { port = Integer.parseInt(portField.getText().trim()); }
        catch (NumberFormatException ex) { status("Port must be a number"); return; }
        status("Sending report to " + host + ":" + port + " ...");
        new Thread(() -> {
            try {
                String ack = ReportClient.send(host, port, report, 3000);
                SwingUtilities.invokeLater(() -> status("Server replied: " + ack));
            } catch (IOException ex) {
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this,
                        "Could not reach server " + host + ":" + port + "\n" + ex.getMessage()
                                + "\n\n(Click 'Start local server' first, or run: java -cp out rlsms.Main --server)",
                        "Network error", JOptionPane.ERROR_MESSAGE));
            }
        }, "report-sender").start();
    }

    // ------------------------------------------------------------------ refresh helpers
    private void refreshAll() {
        beneficiaryModel.setRowCount(0);
        beneficiaryCombo.removeAllElements();
        for (Beneficiary b : service.getBeneficiaries()) {
            beneficiaryModel.addRow(new Object[]{b.getId(), b.getName(), b.getVillage(), b.getAge(),
                    b.getAnnualIncome(), b.getIncomeCategory(), b.getPhone()});
            beneficiaryCombo.addElement(b.getId() + " - " + b.getName());
        }
        schemeModel.setRowCount(0);
        schemeCombo.removeAllElements();
        for (LivelihoodScheme s : service.getSchemes()) {
            schemeModel.addRow(new Object[]{s.getId(), s.getSchemeName(), s.getSchemeType(),
                    (long) s.getGrantAmount(), s.getAvailableSlots(), s.getMaxSlots()});
            schemeCombo.addElement(s.getId() + " - " + s.getSchemeName());
        }
        Object selected = villageFilterBox.getSelectedItem();
        villageFilter.removeAllElements();
        villageFilter.addElement("All");
        for (String v : service.getVillages()) villageFilter.addElement(v);
        if (selected != null && villageFilter.getIndexOf(selected) >= 0) villageFilterBox.setSelectedItem(selected);
        refreshRecordsAndReport();
    }

    private void refreshRecordsAndReport() {
        String village = (String) villageFilterBox.getSelectedItem();
        recordModel.setRowCount(0);
        for (SupportRecord r : service.recordsForVillage(village)) {
            recordModel.addRow(new Object[]{r.getId(), r.getBeneficiaryId(), r.getSchemeId(),
                    String.format("%.2f", r.getAmountDisbursed()), r.getStatus(), r.getDate()});
        }
        reportArea.setText(ReportFormatter.formatReport(service, village));
        reportArea.setCaretPosition(0);
    }

    private void status(String msg) { statusLabel.setText(msg); }
    private static String idOf(String comboItem) { return comboItem.split(" - ")[0]; }

    private static DefaultTableModel model(String... cols) {
        return new DefaultTableModel(cols, 0) {
            private static final long serialVersionUID = 1L;
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
    }
}
