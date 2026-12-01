/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JDialog.java to edit this template
 */
package gui;

import dao.RequestDAO;
import dao.ReservationDAO;
import model.Request;
import model.Reservation;
import java.time.LocalDateTime;
import javax.swing.JOptionPane;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import javax.swing.RowFilter;
import javax.swing.table.TableRowSorter;
import java.util.regex.Pattern;
/**
 *
 * @author rhian
 */
public class BookingDialog extends javax.swing.JDialog {
    
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(BookingDialog.class.getName());

    /**
     * Creates new form BookingDialog
     */
    public BookingDialog(java.awt.Frame parent, boolean modal) {
        super(parent, modal);
        initComponents();
    }
    
    private final ReservationDAO resDao = new ReservationDAO();
    private final java.util.List<Request> requests = new java.util.ArrayList<>();
    private java.util.List<String[]> ambs = new java.util.ArrayList<>();
    private Reservation old;                       // null = new booking, else superseding this one
    private LocalDateTime checkedFrom, checkedTo;
    private boolean saved = false;

// returns true if a booking was saved
    public static boolean showDialog(java.awt.Component parent, Reservation oldBooking) {
        java.awt.Window w = javax.swing.SwingUtilities.getWindowAncestor(parent);
        BookingDialog d = new BookingDialog(w instanceof java.awt.Frame ? (java.awt.Frame) w : null, true);
        if (!d.load(oldBooking)) {
            return false;
        }
        Theme.style(d.getContentPane());
        d.setSize(1000, 750);
        d.setMinimumSize(new java.awt.Dimension(1000, 750));
        d.setLocationRelativeTo(parent);
        d.setVisible(true);
        return d.saved;
    }

    private static String blankToNull(String s) {
        return s == null || s.trim().isEmpty() ? null : s.trim();
    }

    private void error(String m) {
        JOptionPane.showMessageDialog(this, m, "Cannot continue", JOptionPane.WARNING_MESSAGE);
    }

    private boolean load(Reservation oldBooking) {
        old = oldBooking;
        LocalDateTime now = LocalDateTime.now().truncatedTo(java.time.temporal.ChronoUnit.MINUTES);
        DateUtil.setupDateTime(spnBooked, now);
        DateUtil.setupDateTime(spnFrom, old == null ? now : old.getPlanFrom());
        DateUtil.setupDateTime(spnTo, old == null ? now.plusHours(2) : old.getPlanTo());

        tblEligible.setModel(new DefaultTableModel(
                new Object[]{"REQ_NO", "APPOINTMENT", "CALLER", "PICKUP"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        });
        tblAmb.setModel(new DefaultTableModel(
                new Object[]{"AMB_NO", "UNIT", "BASE", "CAP", "AVAILABILITY"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        });
        tblEligible.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblAmb.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        try {
            if (old == null) {
                setTitle("New booking");
                requests.addAll(resDao.eligibleRequests(50));
                if (requests.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "No eligible requests. A request must be Scheduled, "
                            + "Pending or Accepted, and have no current Reserved booking.");
                    return false;
                }
            } else {
                setTitle("Supersede " + old.getResNo());
                Request q = new RequestDAO().findById(old.getReqNo());
                if (q == null) {
                    JOptionPane.showMessageDialog(this, "The request for this booking was not found.");
                    return false;
                }
                requests.add(q);
            }
            DefaultTableModel tm = (DefaultTableModel) tblEligible.getModel();
            for (Request q : requests) {
                tm.addRow(new Object[]{q.getReqNo(), DateUtil.fmt(q.getApptAt()), q.getCaller(), q.getPickup()});
            }
            // search box (txtEligible): filters the request table as you type
            TableRowSorter<DefaultTableModel> sorter
                    = new TableRowSorter<>((DefaultTableModel) tblEligible.getModel());
            tblEligible.setRowSorter(sorter);
            txtEligible.setText("");   // clears the designer's "jTextField1" placeholder
            txtEligible.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
                private void filter() {
                    String text = txtEligible.getText().trim();
                    sorter.setRowFilter(text.isEmpty() ? null
                            : RowFilter.regexFilter("(?i)" + Pattern.quote(text)));
                }

                @Override
                public void insertUpdate(javax.swing.event.DocumentEvent e) {
                    filter();
                }

                @Override
                public void removeUpdate(javax.swing.event.DocumentEvent e) {
                    filter();
                }

                @Override
                public void changedUpdate(javax.swing.event.DocumentEvent e) {
                    filter();
                }
            });
            if (old != null) {
                tblEligible.setRowSelectionInterval(0, 0);
                tblEligible.setEnabled(false);
            }
            return true;
        } catch (java.sql.SQLException e) {
            JOptionPane.showMessageDialog(this, "Database error: " + e.getMessage());
            return false;
        }
    }

    private Request selectedRequest() {
        int row = tblEligible.getSelectedRow();
        if (row < 0) {
            error("Select a request first.");
            return null;
        }
        return requests.get(tblEligible.convertRowIndexToModel(row));
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel1 = new javax.swing.JLabel();
        jScrollPane1 = new javax.swing.JScrollPane();
        tblEligible = new javax.swing.JTable();
        jLabel2 = new javax.swing.JLabel();
        spnBooked = new javax.swing.JSpinner();
        spnFrom = new javax.swing.JSpinner();
        jLabel3 = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        spnTo = new javax.swing.JSpinner();
        btnCheck = new javax.swing.JButton();
        jLabel5 = new javax.swing.JLabel();
        jScrollPane2 = new javax.swing.JScrollPane();
        tblAmb = new javax.swing.JTable();
        jLabel6 = new javax.swing.JLabel();
        txtRemarks = new javax.swing.JTextField();
        btnCancel = new javax.swing.JButton();
        btnSave = new javax.swing.JButton();
        txtEligible = new javax.swing.JTextField();
        jLabel7 = new javax.swing.JLabel();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);

        jLabel1.setText("Search:");

        jScrollPane1.setPreferredSize(new java.awt.Dimension(450, 400));

        tblEligible.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null}
            },
            new String [] {
                "Title 1", "Title 2", "Title 3", "Title 4"
            }
        ));
        jScrollPane1.setViewportView(tblEligible);

        jLabel2.setText("Booking time:");

        jLabel3.setText("Planned start:");

        jLabel4.setText("Planned end:");

        btnCheck.setText("Check Ambulances");
        btnCheck.addActionListener(this::btnCheckActionPerformed);

        jLabel5.setText("Ambulances for that window:");

        tblAmb.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null}
            },
            new String [] {
                "Title 1", "Title 2", "Title 3", "Title 4"
            }
        ));
        tblAmb.setPreferredSize(new java.awt.Dimension(450, 400));
        jScrollPane2.setViewportView(tblAmb);

        jLabel6.setText("Remarks:");

        btnCancel.setText("Cancel");
        btnCancel.addActionListener(this::btnCancelActionPerformed);

        btnSave.setText("Save");
        btnSave.addActionListener(this::btnSaveActionPerformed);

        txtEligible.setText("jTextField1");

        jLabel7.setText("Requests that can take a booking:");

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jScrollPane1, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jScrollPane2)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jLabel2)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(spnBooked, javax.swing.GroupLayout.PREFERRED_SIZE, 148, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(132, 132, 132)
                        .addComponent(jLabel3, javax.swing.GroupLayout.PREFERRED_SIZE, 71, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(spnFrom, javax.swing.GroupLayout.PREFERRED_SIZE, 146, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 152, Short.MAX_VALUE)
                        .addComponent(jLabel4, javax.swing.GroupLayout.PREFERRED_SIZE, 68, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(spnTo, javax.swing.GroupLayout.PREFERRED_SIZE, 170, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jLabel1, javax.swing.GroupLayout.PREFERRED_SIZE, 83, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(txtEligible))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jLabel5, javax.swing.GroupLayout.PREFERRED_SIZE, 190, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(0, 0, Short.MAX_VALUE))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jLabel6, javax.swing.GroupLayout.PREFERRED_SIZE, 79, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(txtRemarks)))
                .addContainerGap())
            .addGroup(layout.createSequentialGroup()
                .addGap(334, 334, 334)
                .addComponent(btnCheck, javax.swing.GroupLayout.PREFERRED_SIZE, 309, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(btnCancel, javax.swing.GroupLayout.PREFERRED_SIZE, 162, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnSave, javax.swing.GroupLayout.PREFERRED_SIZE, 137, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(353, 353, 353))
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(layout.createSequentialGroup()
                    .addContainerGap()
                    .addComponent(jLabel7, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addContainerGap()))
        );

        layout.linkSize(javax.swing.SwingConstants.HORIZONTAL, new java.awt.Component[] {jLabel2, jLabel3, jLabel4});

        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(31, 31, 31)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel1)
                    .addComponent(txtEligible, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 201, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel2)
                    .addComponent(spnBooked, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel3)
                    .addComponent(spnFrom, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel4)
                    .addComponent(spnTo, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(18, 18, 18)
                .addComponent(btnCheck)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel5)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 202, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel6)
                    .addComponent(txtRemarks, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(btnCancel)
                    .addComponent(btnSave))
                .addContainerGap())
            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(layout.createSequentialGroup()
                    .addGap(16, 16, 16)
                    .addComponent(jLabel7)
                    .addContainerGap(718, Short.MAX_VALUE)))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void btnCheckActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCheckActionPerformed
        // TODO add your handling code here:
        Request q = selectedRequest();
        if (q == null) {
            return;
        }
        LocalDateTime booked = DateUtil.toLdt(spnBooked), from = DateUtil.toLdt(spnFrom), to = DateUtil.toLdt(spnTo);
        if (booked.isBefore(q.getReceived())) {
            error("Booking time cannot be before the request was received (" + DateUtil.fmt(q.getReceived()) + ").");
            return;
        }
        if (!to.isAfter(from)) {
            error("Planned end must be later than the planned start.");
            return;
        }
        try {
            ambs = resDao.ambulanceChoices(from, to, old == null ? null : old.getResNo());
            DefaultTableModel tm = (DefaultTableModel) tblAmb.getModel();
            tm.setRowCount(0);
            boolean anyFree = false;
            for (String[] a : ambs) {
                boolean free = a[4].equals("FREE");
                anyFree |= free;
                tm.addRow(new Object[]{a[0], a[1], a[2], a[3], free ? "free" : "BUSY - overlapping commitment"});
            }
            checkedFrom = from;
            checkedTo = to;
            if (!anyFree) {
                error("No ambulance is free in that window. Change the times and check again.");
            }
        } catch (java.sql.SQLException e) {
            JOptionPane.showMessageDialog(this, "Database error: " + e.getMessage());
        }
    }//GEN-LAST:event_btnCheckActionPerformed

    private void btnCancelActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCancelActionPerformed
        // TODO add your handling code here:
        dispose();
    }//GEN-LAST:event_btnCancelActionPerformed

    private void btnSaveActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveActionPerformed
        // TODO add your handling code here:
        Request q = selectedRequest();
        if (q == null) {
            return;
        }
        int row = tblAmb.getSelectedRow();
        if (row < 0 || checkedFrom == null) {
            error("Press \"Check ambulances\", then select a free ambulance.");
            return;
        }
        LocalDateTime booked = DateUtil.toLdt(spnBooked), from = DateUtil.toLdt(spnFrom), to = DateUtil.toLdt(spnTo);
        if (!from.equals(checkedFrom) || !to.equals(checkedTo)) {
            error("The times changed after you checked. Press \"Check ambulances\" again.");
            return;
        }
        String[] a = ambs.get(tblAmb.convertRowIndexToModel(row));
        if (!a[4].equals("FREE")) {
            error("That ambulance is busy in this window. Pick a free one.");
            return;
        }

        Reservation r = new Reservation();             // reservation number is generated on save
        r.setReqNo(q.getReqNo());
        r.setAmbNo(a[0]);
        r.setBookedAt(booked);
        r.setPlanFrom(from);
        r.setPlanTo(to);
        r.setRemarks(blankToNull(txtRemarks.getText()));
        try {
            String err = old == null ? resDao.insert(r) : resDao.supersede(old.getResNo(), r);
            if (err != null) {
                error(err);
                return;
            }
            saved = true;
            JOptionPane.showMessageDialog(this, "Saved as " + r.getResNo() + ".");
            dispose();
        } catch (java.sql.SQLException e) {
            JOptionPane.showMessageDialog(this, "Database error: " + e.getMessage());
        }
    }//GEN-LAST:event_btnSaveActionPerformed

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        /* If Nimbus (introduced in Java SE 6) is not available, stay with the default look and feel.
         * For details see http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html 
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
            logger.log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /* Create and display the dialog */
        java.awt.EventQueue.invokeLater(new Runnable() {
            @Override
            public void run() {
                BookingDialog dialog = new BookingDialog(new javax.swing.JFrame(), true);
                dialog.addWindowListener(new java.awt.event.WindowAdapter() {
                    @Override
                    public void windowClosing(java.awt.event.WindowEvent e) {
                        System.exit(0);
                    }
                });
                dialog.setVisible(true);
            }
        });
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnCancel;
    private javax.swing.JButton btnCheck;
    private javax.swing.JButton btnSave;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JSpinner spnBooked;
    private javax.swing.JSpinner spnFrom;
    private javax.swing.JSpinner spnTo;
    private javax.swing.JTable tblAmb;
    private javax.swing.JTable tblEligible;
    private javax.swing.JTextField txtEligible;
    private javax.swing.JTextField txtRemarks;
    // End of variables declaration//GEN-END:variables
}
