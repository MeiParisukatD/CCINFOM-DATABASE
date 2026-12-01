/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JPanel.java to edit this template
 */
package gui;

import dao.ReportDAO;
import dao.RequestDAO;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.ZoneId;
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

/**
 * Report 1: Requests by Barangay, Kind, and Current State. Built in code; all
 * colours come from Theme.
 */
  

    public class ReportPanel extends JPanel {

        private static final String[] STATES = {"Pending", "Accepted", "InService", "Completed", "Cancelled"};
        private static final Color[] STATE_BARS
                = {Theme.WARNING, Theme.INFO, Theme.MUTED, Theme.SUCCESS, Theme.ERROR};

        private final ReportDAO reportDao = new ReportDAO();

        private final JSpinner spnFrom = new JSpinner();
        private final JSpinner spnTo = new JSpinner();
        private final JSpinner spnMin = new JSpinner();
        private final JComboBox<String> cmbBrgy = new JComboBox<>();
        private final JComboBox<String> cmbKind = new JComboBox<>();
        private final JComboBox<String> cmbState = new JComboBox<>();
        private final JButton btnRun = new JButton("Generate");

        private final JLabel vDates = value(), vBasis = value(), vFilters = value(), vMin = value();
        private final JLabel lblNote = new JLabel();
        private final JLabel[] cardNum = new JLabel[6];

        private final JTable tblReport = new JTable();
        private final CardLayout switcher = new CardLayout();
        private final JPanel results = new JPanel(switcher);
        private final JLabel emptyLabel = new JLabel("", SwingConstants.CENTER);
        private final JLabel lblTotal = new JLabel(" ");
        private String footerBase = " ";

        public ReportPanel() {
            setLayout(new BorderLayout(0, 8));
            setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

            setupInputs();
            setupTable();

            JLabel title = new JLabel("Report 1: Requests by Barangay, Kind, and Current State");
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
            Theme.style(this);   // same look as the other tabs, whatever order MainFrame builds things in
        }

        // ---------- building the screen ----------
        private JPanel buildFilters() {
            JLabel lf = small("Received from");
            JLabel lt = small("Received to");
            Theme.required(lf, lt);

            JPanel row = new JPanel(new GridLayout(1, 7, 12, 0));
            row.setOpaque(false);
            row.add(field(lf, spnFrom));
            row.add(field(lt, spnTo));
            row.add(field(small("Barangay (optional)"), cmbBrgy));
            row.add(field(small("Kind (optional)"), cmbKind));
            row.add(field(small("State (optional)"), cmbState));
            row.add(field(small("Minimum count"), spnMin));
            row.add(field(small(" "), btnRun));

            return row;
        }

        private JPanel buildDetails() {
            JPanel row = new JPanel(new GridBagLayout());
            row.setOpaque(false);
            addCell(row, kv("Dates (inclusive)", vDates), 0, 0.27);
            addCell(row, kv("Date basis", vBasis), 1, 0.20);
            addCell(row, kv("Filters", vFilters), 2, 0.40);
            addCell(row, kv("Minimum count", vMin), 3, 0.13);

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
            JPanel row = new JPanel(new GridLayout(1, 6, 8, 0));
            row.setOpaque(false);
            String[] names = {"Total requests", "Pending", "Accepted", "InService", "Completed", "Cancelled"};
            Color[] bars = {Theme.NAVY, STATE_BARS[0], STATE_BARS[1], STATE_BARS[2], STATE_BARS[3], STATE_BARS[4]};
            for (int i = 0; i < 6; i++) {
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
            c.setToolTipText("Adds up the rows shown, so it follows your filters and minimum.");
            return c;
        }

        private void setupInputs() {
            setupDate(spnFrom);
            setupDate(spnTo);
            spnFrom.setValue(toDate(LocalDate.now().minusYears(3)));      // wide enough to include the seed data
            spnMin.setModel(new SpinnerNumberModel(0, 0, 1000000, 1));    // whole numbers, 0 or higher
            cmbKind.setModel(new DefaultComboBoxModel<>(new String[]{"(any)", "Scheduled", "Emergency"}));
            cmbState.setModel(new DefaultComboBoxModel<>(
                    new String[]{"(any)", "Pending", "Accepted", "InService", "Completed", "Cancelled"}));
            List<String> items = new ArrayList<>();
            items.add("(any)");
            try {
                for (String[] b : new RequestDAO().barangays()) {
                    items.add(b[0] + " - " + b[1]);
                }
            } catch (java.sql.SQLException e) {
                JOptionPane.showMessageDialog(this, "Database error: " + e.getMessage());
            }
            cmbBrgy.setModel(new DefaultComboBoxModel<>(items.toArray(new String[0])));
        }

        private void setupTable() {
            tblReport.setModel(new DefaultTableModel(
                    new Object[]{"BRGY", "BARANGAY", "KIND", "STATE", "COUNT"}, 0) {
                @Override
                public boolean isCellEditable(int r, int c) {
                    return false;
                }
            });
            int[] w = {90, 240, 150, 150, 90};
            for (int i = 0; i < w.length; i++) {
                tblReport.getColumnModel().getColumn(i).setPreferredWidth(w[i]);
            }

            // Clicking a header sorts that column (click again to reverse, once more to go back to the report order).
            // The report order from the database (count, barangay, kind, state) stays the starting order.
            TableRowSorter<DefaultTableModel> sorter
                    = new TableRowSorter<>((DefaultTableModel) tblReport.getModel());
            sorter.setComparator(4, (Comparator<Object>) (a, b)
                    -> Integer.compare(Integer.parseInt(a.toString()), Integer.parseInt(b.toString())));
            tblReport.setRowSorter(sorter);
            sorter.addRowSorterListener(e -> refreshFooter());
        }

        // ---------- running the report ----------
        private void showIntro() {
            vDates.setText("press Generate");
            vBasis.setText("request received time");
            vFilters.setText("none applied yet");
            vMin.setText("-");
            setNote("the end date");
            emptyLabel.setText("Choose the received dates and press Generate.");
            switcher.show(results, "empty");
        }

        private void run() {
            LocalDate from = toLocalDate(spnFrom);
            LocalDate to = toLocalDate(spnTo);
            if (from.isAfter(to)) {
                JOptionPane.showMessageDialog(this, "Start date cannot be after end date.");
                return;
            }
            int min = ((Number) spnMin.getValue()).intValue();
            String brgy = cmbBrgy.getSelectedIndex() <= 0 ? null : code((String) cmbBrgy.getSelectedItem());
            String kind = cmbKind.getSelectedIndex() <= 0 ? null : (String) cmbKind.getSelectedItem();
            String state = cmbState.getSelectedIndex() <= 0 ? null : (String) cmbState.getSelectedItem();
            try {
                List<String[]> rows = reportDao.requestsByBarangay(from, to, brgy, kind, state, min);

                vDates.setText(from + " to " + to);
                vBasis.setText("request received time");
                vFilters.setText("brgy " + show(brgy) + " \u00B7 kind " + show(kind) + " \u00B7 state " + show(state));
                vMin.setText(String.valueOf(min));
                setNote(to.toString());

                DefaultTableModel tm = (DefaultTableModel) tblReport.getModel();
                tm.setRowCount(0);
                int[] byState = new int[STATES.length];
                int total = 0;
                for (String[] r : rows) {
                    int n = Integer.parseInt(r[4]);
                    tm.addRow(new Object[]{r[0], r[1], r[2], r[3], r[4]});
                    total += n;
                    for (int i = 0; i < STATES.length; i++) {
                        if (STATES[i].equals(r[3])) {
                            byState[i] += n;
                        }
                    }
                }
                cardNum[0].setText(String.valueOf(total));
                for (int i = 0; i < STATES.length; i++) {
                    cardNum[i + 1].setText(String.valueOf(byState[i]));
                }

                if (rows.isEmpty()) {
                    emptyLabel.setText("<html><div style='width:460px;text-align:center'>No requests matched. "
                            + "Possible reasons: nothing was received in that period, the filters are too narrow, "
                            + "or the minimum count is too high.</div></html>");
                    switcher.show(results, "empty");
                    footerBase = "Rows: 0  |  Requests in these rows: 0";
                } else {
                    switcher.show(results, "table");
                    footerBase = "Rows: " + rows.size() + "  |  Requests in these rows: " + total;
                }
                refreshFooter();
            } catch (java.sql.SQLException e) {
                JOptionPane.showMessageDialog(this, "Database error: " + e.getMessage());
            }
        }

        // the footer says which order the table is in
        private void refreshFooter() {
            if (footerBase.isBlank()) {
                lblTotal.setText(" ");
                return;
            }
            boolean custom = tblReport.getRowSorter() != null
                    && !tblReport.getRowSorter().getSortKeys().isEmpty();
            lblTotal.setText(footerBase + (custom
                    ? "  |  Sorted by the column you clicked (click it again to reverse, once more to reset)"
                    : "  |  Sorted by count, then barangay, kind, state"));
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

        // Theme resets fonts to its base size, so a different size has to be declared as the base size
        private static void sized(JLabel l, int px, boolean bold) {
            l.putClientProperty("theme.baseSize", (float) px);
            l.setFont(l.getFont().deriveFont(bold ? Font.BOLD : Font.PLAIN));
        }

        private void setNote(String endText) {
            lblNote.setText("<html><b>Note:</b> states are the <b>CURRENT</b> states, not the states as of "
                    + endText + ".</html>");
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
            return item.substring(0, item.indexOf(" - "));
        }

        private static String show(String s) {
            return s == null ? "all" : s;
        }
    
    

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 400, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 300, Short.MAX_VALUE)
        );
    }// </editor-fold>//GEN-END:initComponents


    // Variables declaration - do not modify//GEN-BEGIN:variables
    // End of variables declaration//GEN-END:variables
}
