/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package gui;

import dao.AmbulanceDAO;
import dao.ReportTwoDAO;
import dao.ReportTwoDAO.ParticipationRow;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.SpinnerDateModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import model.Ambulance;
import model.enums.DeploymentStatus;
import model.enums.VehicleStatus;

/**
 * Report 2: Ambulance Deployment Participation.
 * Built in code; colours and typography come from Theme.
 */
public class ReportTwoPanel extends JPanel {

    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ReportTwoDAO reportTwoDao = new ReportTwoDAO();
    private final AmbulanceDAO ambulanceDao = new AmbulanceDAO();

    private final JSpinner spnRegEnd = new JSpinner();
    private final JSpinner spnAssignedFrom = new JSpinner();
    private final JSpinner spnAssignedTo = new JSpinner();
    private final JSpinner spnMinAttempts = new JSpinner();

    private final JComboBox<String> cmbAmb = new JComboBox<>();
    private final JComboBox<String> cmbBase = new JComboBox<>();
    private final JComboBox<String> cmbVehStat = new JComboBox<>();
    private final JComboBox<String> cmbDepStat = new JComboBox<>();
    private final JButton btnRun = new JButton("Generate");

    private final JLabel vDates = value();
    private final JLabel vBasis = value();
    private final JLabel vFilters = value();
    private final JLabel vMin = value();
    private final JLabel lblNote = new JLabel();

    private final JLabel[] cardNum = new JLabel[4];

    private final JTable tblReport = new JTable();
    private final CardLayout switcher = new CardLayout();
    private final JPanel results = new JPanel(switcher);
    private final JLabel emptyLabel = new JLabel("", SwingConstants.CENTER);
    private final JLabel lblTotal = new JLabel(" ");
    private String footerBase = " ";

    public ReportTwoPanel() {
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        setupInputs();
        setupTable();

        JLabel title = new JLabel("Report 2: Ambulance Deployment Participation");
        sized(title, Theme.SUBTITLE_SIZE, true);
        title.setForeground(Theme.NAVY);

        add(stack(title, buildFilters(), buildDetails(), buildCards()), BorderLayout.NORTH);

        results.setOpaque(false);
        JScrollPane sp = new JScrollPane(tblReport);
        JPanel empty = new JPanel(new GridBagLayout());
        empty.setBackground(Theme.CARD_BG);
        empty.putClientProperty("theme.keepBg", Boolean.TRUE);
        empty.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        empty.add(emptyLabel);
        results.add(sp, "table");
        results.add(empty, "empty");
        add(results, BorderLayout.CENTER);

        Theme.muted(lblTotal);
        add(lblTotal, BorderLayout.SOUTH);

        btnRun.addActionListener(e -> run());
        showIntro();
        Theme.style(this);
    }

    // ---------- building the screen ----------

    private JPanel buildFilters() {
        JLabel lReg = small("Registered on/before");
        JLabel lFrom = small("Assigned from");
        JLabel lTo = small("Assigned to");
        Theme.required(lReg, lFrom, lTo);

        JPanel row1 = new JPanel(new GridLayout(1, 4, 12, 0));
        row1.setOpaque(false);
        row1.add(field(lReg, spnRegEnd));
        row1.add(field(lFrom, spnAssignedFrom));
        row1.add(field(lTo, spnAssignedTo));
        row1.add(field(small("Minimum attempts"), spnMinAttempts));

        JPanel row2 = new JPanel(new GridLayout(1, 5, 12, 0));
        row2.setOpaque(false);
        row2.add(field(small("Ambulance (optional)"), cmbAmb));
        row2.add(field(small("Base (optional)"), cmbBase));
        row2.add(field(small("Vehicle status (optional)"), cmbVehStat));
        row2.add(field(small("Deployment status (optional)"), cmbDepStat));
        row2.add(field(small(" "), btnRun));

        JPanel container = new JPanel(new GridLayout(2, 1, 0, 8));
        container.setOpaque(false);
        container.add(row1);
        container.add(row2);
        return container;
    }

    private JPanel buildDetails() {
        JPanel row = new JPanel(new GridBagLayout());
        row.setOpaque(false);
        addCell(row, kv("Assigned dates (inclusive)", vDates), 0, 0.25);
        addCell(row, kv("Date basis", vBasis), 1, 0.25);
        addCell(row, kv("Filters", vFilters), 2, 0.37);
        addCell(row, kv("Minimum attempts", vMin), 3, 0.13);

        lblNote.setForeground(Theme.WARNING);

        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setBackground(Theme.CARD_BG);
        p.putClientProperty("theme.keepBg", Boolean.TRUE);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 4, 0, 0, Theme.NAVY),
                        BorderFactory.createEmptyBorder(8, 12, 8, 12))));
        p.add(row, BorderLayout.NORTH);
        p.add(lblNote, BorderLayout.CENTER);
        return p;
    }

    private JPanel buildCards() {
        JPanel row = new JPanel(new GridLayout(1, 4, 8, 0));
        row.setOpaque(false);
        String[] names = {
            "Ambulances listed",
            "Total attempts",
            "Distinct requests",
            "Active units (>= 1 attempt)"
        };
        Color[] bars = {Theme.NAVY, Theme.INFO, Theme.SUCCESS, Theme.WARNING};
        for (int i = 0; i < 4; i++) {
            row.add(statCard(i, names[i], bars[i]));
        }
        return row;
    }

    private JPanel statCard(int i, String caption, Color bar) {
        JPanel c = new JPanel(new BorderLayout());
        c.setBackground(Theme.CARD_BG);
        c.putClientProperty("theme.keepBg", Boolean.TRUE);
        c.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 4, 0, 0, bar),
                        BorderFactory.createEmptyBorder(6, 10, 6, 10))));
        cardNum[i] = new JLabel("-");
        sized(cardNum[i], 22, true);
        cardNum[i].setForeground(Theme.TEXT);
        c.add(cardNum[i], BorderLayout.CENTER);
        c.add(small(caption), BorderLayout.SOUTH);
        c.setToolTipText("Summarizes the rows currently shown after applying your filters and minimum attempts.");
        return c;
    }

    private void setupInputs() {
        setupDate(spnRegEnd);
        setupDate(spnAssignedFrom);
        setupDate(spnAssignedTo);

        LocalDate today = LocalDate.now();
        spnRegEnd.setValue(toDate(today));
        spnAssignedFrom.setValue(toDate(today.minusYears(3)));
        spnAssignedTo.setValue(toDate(today));

        spnMinAttempts.setModel(new SpinnerNumberModel(0, 0, 1_000_000, 1));

        List<String> vehItems = new ArrayList<>();
        vehItems.add("(any)");
        for (VehicleStatus vs : VehicleStatus.values()) {
            vehItems.add(vs.getDatabaseValue());
        }
        cmbVehStat.setModel(new DefaultComboBoxModel<>(vehItems.toArray(new String[0])));

        List<String> depItems = new ArrayList<>();
        depItems.add("(any)");
        for (DeploymentStatus ds : DeploymentStatus.values()) {
            depItems.add(ds.getDatabaseValue());
        }
        cmbDepStat.setModel(new DefaultComboBoxModel<>(depItems.toArray(new String[0])));

        List<String> ambItems = new ArrayList<>();
        ambItems.add("(any)");
        List<String> baseItems = new ArrayList<>();
        baseItems.add("(any)");

        try {
            for (Ambulance a : ambulanceDao.search(null, null, null, null, null)) {
                String unit = (a.getUnitName() == null || a.getUnitName().isBlank())
                        ? ""
                        : " - " + a.getUnitName();
                ambItems.add(a.getAmbNo() + unit);
            }
            for (String[] b : ambulanceDao.bases()) {
                String name = (b.length > 1 && b[1] != null && !b[1].isBlank())
                        ? " - " + b[1]
                        : "";
                baseItems.add(b[0] + name);
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Database error: " + e.getMessage());
        }

        cmbAmb.setModel(new DefaultComboBoxModel<>(ambItems.toArray(new String[0])));
        cmbBase.setModel(new DefaultComboBoxModel<>(baseItems.toArray(new String[0])));
    }

    private void setupTable() {
        tblReport.setModel(new DefaultTableModel(
                new Object[]{
                    "AMB_NO", "UNIT_NAME", "BASE", "BASE_NAME", "VEH_STAT",
                    "ATTEMPTS", "REQUESTS", "FIRST_ASSIGNED", "LAST_ASSIGNED"
                }, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        });

        int[] widths = {95, 175, 85, 170, 120, 90, 90, 145, 145};
        for (int i = 0; i < widths.length; i++) {
            tblReport.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        TableRowSorter<DefaultTableModel> sorter
                = new TableRowSorter<>((DefaultTableModel) tblReport.getModel());
        Comparator<Object> intCmp = (a, b) ->
                Integer.compare(Integer.parseInt(String.valueOf(a)), Integer.parseInt(String.valueOf(b)));
        sorter.setComparator(5, intCmp);
        sorter.setComparator(6, intCmp);
        tblReport.setRowSorter(sorter);
        sorter.addRowSorterListener(e -> refreshFooter());
    }

    // ---------- running the report ----------

    private void showIntro() {
        vDates.setText("press Generate");
        vBasis.setText("deployment assignment timestamp");
        vFilters.setText("none applied yet");
        vMin.setText("-");
        setNote(LocalDate.now().toString());
        emptyLabel.setText("Set the registration cutoff and assignment dates, then press Generate.");
        switcher.show(results, "empty");
    }

    private void run() {
        LocalDate regEnd = toLocalDate(spnRegEnd);
        LocalDate from = toLocalDate(spnAssignedFrom);
        LocalDate to = toLocalDate(spnAssignedTo);

        if (from.isAfter(to)) {
            JOptionPane.showMessageDialog(this, "Assigned start date cannot be after end date.");
            return;
        }

        int minAttempts = ((Number) spnMinAttempts.getValue()).intValue();
        String ambNo = cmbAmb.getSelectedIndex() <= 0
                ? null : code((String) cmbAmb.getSelectedItem());
        String baseCode = cmbBase.getSelectedIndex() <= 0
                ? null : code((String) cmbBase.getSelectedItem());

        VehicleStatus vehStat = cmbVehStat.getSelectedIndex() <= 0
                ? null : VehicleStatus.fromDatabase((String) cmbVehStat.getSelectedItem());
        DeploymentStatus depStat = cmbDepStat.getSelectedIndex() <= 0
                ? null : DeploymentStatus.fromDatabase((String) cmbDepStat.getSelectedItem());

        try {
            List<ParticipationRow> rows = reportTwoDao.deploymentParticipationReport(
                    regEnd, from, to, ambNo, baseCode, vehStat, depStat, minAttempts);

            vDates.setText(from + " to " + to);
            vBasis.setText("assigned timestamp (reg <= " + regEnd + ")");
            vFilters.setText("amb " + show(ambNo)
                    + " \u00B7 base " + show(baseCode)
                    + " \u00B7 veh " + show(vehStat == null ? null : vehStat.getDatabaseValue())
                    + " \u00B7 dep " + show(depStat == null ? null : depStat.getDatabaseValue()));
            vMin.setText(">= " + minAttempts);
            setNote(regEnd.toString());

            DefaultTableModel tm = (DefaultTableModel) tblReport.getModel();
            tm.setRowCount(0);

            int totalAttempts = 0;
            int totalDistinctRequests = 0;
            int activeUnits = 0;

            for (ParticipationRow r : rows) {
                tm.addRow(new Object[]{
                    r.ambNo(),
                    safe(r.unitName()),
                    safe(r.baseCode()),
                    safe(r.baseName()),
                    r.vehStat() == null ? "(none)" : r.vehStat().getDatabaseValue(),
                    r.attemptCount(),
                    r.distinctRequestCount(),
                    fmt(r.firstAssignment()),
                    fmt(r.lastAssignment())
                });
                totalAttempts += r.attemptCount();
                totalDistinctRequests += r.distinctRequestCount();
                if (r.attemptCount() > 0) {
                    activeUnits++;
                }
            }

            cardNum[0].setText(String.valueOf(rows.size()));
            cardNum[1].setText(String.valueOf(totalAttempts));
            cardNum[2].setText(String.valueOf(totalDistinctRequests));
            cardNum[3].setText(String.valueOf(activeUnits));

            if (rows.isEmpty()) {
                emptyLabel.setText("<html><div style='width:480px;text-align:center'>No ambulances matched. "
                        + "Possible reasons: the registration cutoff is too early, no deployments fell in the "
                        + "selected date range, filters are too narrow, or minimum attempts is too high.</div></html>");
                switcher.show(results, "empty");
                footerBase = "Ambulances: 0  |  Total deployment attempts: 0";
            } else {
                switcher.show(results, "table");
                footerBase = "Ambulances: " + rows.size()
                        + "  |  Total deployment attempts: " + totalAttempts;
            }
            refreshFooter();
        } catch (IllegalArgumentException e) {
            JOptionPane.showMessageDialog(this, "Invalid parameters: " + e.getMessage());
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Database error: " + e.getMessage());
        }
    }

    private void refreshFooter() {
        if (footerBase.isBlank()) {
            lblTotal.setText(" ");
            return;
        }
        boolean custom = tblReport.getRowSorter() != null
                && !tblReport.getRowSorter().getSortKeys().isEmpty();
        lblTotal.setText(footerBase + (custom
                ? "  |  Sorted by the column you clicked (click again to reverse, once more to reset)"
                : "  |  Sorted by attempts descending, then ambulance number"));
    }

    // ---------- small helpers ----------

    private static JPanel stack(JComponent... rows) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(0, 0, 10, 0);
        for (int i = 0; i < rows.length; i++) {
            g.gridy = i;
            p.add(rows[i], g);
        }
        return p;
    }

    private static void addCell(JPanel row, JComponent c, int x, double weight) {
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = x;
        g.weightx = weight;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.anchor = GridBagConstraints.NORTHWEST;
        g.insets = new Insets(0, 0, 0, 12);
        row.add(c, g);
    }

    private static JPanel field(JLabel label, JComponent input) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setOpaque(false);
        p.add(label, BorderLayout.NORTH);
        p.add(input, BorderLayout.CENTER);
        return p;
    }

    private static JPanel kv(String key, JLabel value) {
        JPanel p = new JPanel(new BorderLayout(0, 2));
        p.setOpaque(false);
        p.add(small(key), BorderLayout.NORTH);
        p.add(value, BorderLayout.CENTER);
        return p;
    }

    private static JLabel small(String text) {
        JLabel l = new JLabel(text);
        sized(l, Theme.SMALL_SIZE, false);
        Theme.muted(l);
        return l;
    }

    private static JLabel value() {
        JLabel l = new JLabel("-");
        sized(l, Theme.FONT_SIZE, true);
        l.setForeground(Theme.TEXT);
        return l;
    }

    private static void sized(JLabel l, int px, boolean bold) {
        l.putClientProperty("theme.baseSize", (float) px);
        l.setFont(l.getFont().deriveFont(bold ? Font.BOLD : Font.PLAIN));
    }

    private void setNote(String regCutoffText) {
        lblNote.setText("<html><b>Note:</b> counts reflect recorded deployment activity only "
                + "(registered on or before <b>" + regCutoffText + "</b>), not vehicle availability, "
                + "operational fitness, or completed-service rate.</html>");
    }

    private static void setupDate(JSpinner sp) {
        sp.setModel(new SpinnerDateModel());
        sp.setEditor(new JSpinner.DateEditor(sp, "yyyy-MM-dd"));
    }

    private static Date toDate(LocalDate d) {
        return Date.from(d.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    private static LocalDate toLocalDate(JSpinner sp) {
        return ((Date) sp.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private static String code(String item) {
        int idx = item.indexOf(" - ");
        return idx >= 0 ? item.substring(0, idx).trim() : item.trim();
    }

    private static String show(String s) {
        return s == null || s.isBlank() ? "all" : s;
    }

    private static String safe(String s) {
        return s == null || s.isBlank() ? "(none)" : s;
    }

    private static String fmt(LocalDateTime t) {
        return t == null ? "(none)" : t.format(TS_FMT);
    }
}