package gui;

import dao.PersonnelDAO;
import dao.ReportThreeDAO;
import dao.ReportThreeDAO.ParticipationRow;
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
import model.Personnel;
import model.enums.CrewRole;
import model.enums.JobRole;
import model.enums.StaffStatus;

public class ReportThreePanel extends JPanel {

    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ReportThreeDAO reportThreeDao = new ReportThreeDAO();
    private final PersonnelDAO personnelDao = new PersonnelDAO();

    private final JSpinner spnRegEnd = new JSpinner();
    private final JSpinner spnAssignedFrom = new JSpinner();
    private final JSpinner spnAssignedTo = new JSpinner();
    private final JSpinner spnMinAssignments = new JSpinner();

    private final JComboBox<String> cmbPersonnel = new JComboBox<>();
    private final JComboBox<String> cmbBase = new JComboBox<>();
    private final JComboBox<String> cmbJobRole = new JComboBox<>();
    private final JComboBox<String> cmbStaffStat = new JComboBox<>();
    private final JComboBox<String> cmbCrewRole = new JComboBox<>();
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

    public ReportThreePanel() {
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        setupInputs();
        setupTable();

        JLabel title = new JLabel("Report 3: Personnel Deployment Participation");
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

    private JPanel buildFilters() {
        JLabel lReg = small("Registered on/before");
        JLabel lFrom = small("Assigned from");
        JLabel lTo = small("Assigned to");
        Theme.required(lReg, lFrom, lTo);

        JPanel row1 = new JPanel(new GridLayout(1, 5, 12, 0));
        row1.setOpaque(false);
        row1.add(field(lReg, spnRegEnd));
        row1.add(field(lFrom, spnAssignedFrom));
        row1.add(field(lTo, spnAssignedTo));
        row1.add(field(small("Minimum assignments"), spnMinAssignments));
        row1.add(field(small("Assigned crew role (optional)"), cmbCrewRole));

        JPanel row2 = new JPanel(new GridLayout(1, 5, 12, 0));
        row2.setOpaque(false);
        row2.add(field(small("Personnel (optional)"), cmbPersonnel));
        row2.add(field(small("Base (optional)"), cmbBase));
        row2.add(field(small("Job role (optional)"), cmbJobRole));
        row2.add(field(small("Staff status (optional)"), cmbStaffStat));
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
        addCell(row, kv("Assigned dates (inclusive)", vDates), 0, 0.23);
        addCell(row, kv("Date basis", vBasis), 1, 0.23);
        addCell(row, kv("Filters", vFilters), 2, 0.41);
        addCell(row, kv("Minimum assignments", vMin), 3, 0.13);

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
            "Personnel listed",
            "Total assignments",
            "Distinct requests",
            "Active staff (>= 1 assignment)"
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
        c.setToolTipText("Summarizes the rows currently shown after applying your filters and minimum assignments.");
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

        spnMinAssignments.setModel(new SpinnerNumberModel(0, 0, 1_000_000, 1));

        List<String> jobItems = new ArrayList<>();
        jobItems.add("(any)");
        for (JobRole jr : JobRole.values()) {
            jobItems.add(jr.getDatabaseValue());
        }
        cmbJobRole.setModel(new DefaultComboBoxModel<>(jobItems.toArray(new String[0])));

        List<String> staffItems = new ArrayList<>();
        staffItems.add("(any)");
        for (StaffStatus ss : StaffStatus.values()) {
            staffItems.add(ss.getDatabaseValue());
        }
        cmbStaffStat.setModel(new DefaultComboBoxModel<>(staffItems.toArray(new String[0])));

        List<String> crewItems = new ArrayList<>();
        crewItems.add("(any)");
        for (CrewRole cr : CrewRole.values()) {
            crewItems.add(cr.getDatabaseValue());
        }
        cmbCrewRole.setModel(new DefaultComboBoxModel<>(crewItems.toArray(new String[0])));

        List<String> perItems = new ArrayList<>();
        perItems.add("(any)");
        List<String> baseItems = new ArrayList<>();
        baseItems.add("(any)");

        try {
            for (Personnel p : personnelDao.search(null, null, null, null, null, null, null)) {
                String fullName = buildFullName(p.getLastName(), p.getFirstName());
                perItems.add(p.getPerNo() + (fullName.isEmpty() ? "" : " - " + fullName));
            }
            for (String[] b : personnelDao.bases()) {
                String name = (b.length > 1 && b[1] != null && !b[1].isBlank())
                        ? " - " + b[1]
                        : "";
                baseItems.add(b[0] + name);
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Database error: " + e.getMessage());
        }

        cmbPersonnel.setModel(new DefaultComboBoxModel<>(perItems.toArray(new String[0])));
        cmbBase.setModel(new DefaultComboBoxModel<>(baseItems.toArray(new String[0])));
    }

    private void setupTable() {
        tblReport.setModel(new DefaultTableModel(
                new Object[]{
                    "PER_NO", "LAST_NAME", "FIRST_NAME", "JOB_ROLE",
                    "BASE", "BASE_NAME", "STAFF_STAT",
                    "ASSIGNMENTS", "REQUESTS", "FIRST_ASSIGNED", "LAST_ASSIGNED"
                }, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        });

        int[] widths = {85, 130, 130, 145, 75, 155, 105, 105, 90, 140, 140};
        for (int i = 0; i < widths.length; i++) {
            tblReport.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        TableRowSorter<DefaultTableModel> sorter
                = new TableRowSorter<>((DefaultTableModel) tblReport.getModel());
        Comparator<Object> intCmp = (a, b) ->
                Integer.compare(Integer.parseInt(String.valueOf(a)), Integer.parseInt(String.valueOf(b)));
        sorter.setComparator(7, intCmp);
        sorter.setComparator(8, intCmp);
        tblReport.setRowSorter(sorter);
        sorter.addRowSorterListener(e -> refreshFooter());
    }

    private void showIntro() {
        vDates.setText("press Generate");
        vBasis.setText("crew assignment timestamp");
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

        int minAssignments = ((Number) spnMinAssignments.getValue()).intValue();
        String perNo = cmbPersonnel.getSelectedIndex() <= 0
                ? null : code((String) cmbPersonnel.getSelectedItem());
        String baseCode = cmbBase.getSelectedIndex() <= 0
                ? null : code((String) cmbBase.getSelectedItem());

        JobRole jobRole = cmbJobRole.getSelectedIndex() <= 0
                ? null : JobRole.fromDatabase((String) cmbJobRole.getSelectedItem());
        StaffStatus staffStat = cmbStaffStat.getSelectedIndex() <= 0
                ? null : StaffStatus.fromDatabase((String) cmbStaffStat.getSelectedItem());
        CrewRole crewRole = cmbCrewRole.getSelectedIndex() <= 0
                ? null : CrewRole.fromDatabase((String) cmbCrewRole.getSelectedItem());

        try {
            List<ParticipationRow> rows = reportThreeDao.deploymentParticipationReport(
                    regEnd, from, to, perNo, baseCode, jobRole, staffStat, crewRole, minAssignments);

            vDates.setText(from + " to " + to);
            vBasis.setText("assigned timestamp (reg <= " + regEnd + ")");
            vFilters.setText("per " + show(perNo)
                    + " \u00B7 base " + show(baseCode)
                    + " \u00B7 job " + show(jobRole == null ? null : jobRole.getDatabaseValue())
                    + " \u00B7 stat " + show(staffStat == null ? null : staffStat.getDatabaseValue())
                    + " \u00B7 role " + show(crewRole == null ? null : crewRole.getDatabaseValue()));
            vMin.setText(">= " + minAssignments);
            setNote(regEnd.toString());

            DefaultTableModel tm = (DefaultTableModel) tblReport.getModel();
            tm.setRowCount(0);

            int totalAssignments = 0;
            int totalDistinctRequests = 0;
            int activeStaff = 0;

            for (ParticipationRow r : rows) {
                tm.addRow(new Object[]{
                    r.perNo(),
                    safe(r.lastName()),
                    safe(r.firstName()),
                    r.jobRole() == null ? "(none)" : r.jobRole().getDatabaseValue(),
                    safe(r.baseCode()),
                    safe(r.baseName()),
                    r.staffStat() == null ? "(none)" : r.staffStat().getDatabaseValue(),
                    r.assignmentCount(),
                    r.distinctRequestCount(),
                    fmt(r.firstAssigned()),
                    fmt(r.lastAssigned())
                });
                totalAssignments += r.assignmentCount();
                totalDistinctRequests += r.distinctRequestCount();
                if (r.assignmentCount() > 0) {
                    activeStaff++;
                }
            }

            cardNum[0].setText(String.valueOf(rows.size()));
            cardNum[1].setText(String.valueOf(totalAssignments));
            cardNum[2].setText(String.valueOf(totalDistinctRequests));
            cardNum[3].setText(String.valueOf(activeStaff));

            if (rows.isEmpty()) {
                emptyLabel.setText("<html><div style='width:480px;text-align:center'>No personnel matched. "
                        + "Possible reasons: the registration cutoff is too early, no crew assignments fell in the "
                        + "selected date range, filters are too narrow, or minimum assignments is too high.</div></html>");
                switcher.show(results, "empty");
                footerBase = "Personnel: 0  |  Total crew assignments: 0";
            } else {
                switcher.show(results, "table");
                footerBase = "Personnel: " + rows.size()
                        + "  |  Total crew assignments: " + totalAssignments;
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
                : "  |  Sorted by assignments descending, then personnel number"));
    }

    private static String buildFullName(String last, String first) {
        boolean hasLast = last != null && !last.isBlank();
        boolean hasFirst = first != null && !first.isBlank();
        if (hasLast && hasFirst) return last.trim() + ", " + first.trim();
        if (hasLast) return last.trim();
        if (hasFirst) return first.trim();
        return "";
    }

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
        lblNote.setText("<html><b>Note:</b> counts reflect recorded crew assignment activity only "
                + "(registered on or before <b>" + regCutoffText + "</b>), not staff availability, "
                + "shift readiness, or completed-service rate.</html>");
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