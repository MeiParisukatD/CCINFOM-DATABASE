/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JDialog.java to edit this template
 */
package gui;

import dao.RequestDAO;
import model.Request;
/**
 *
 * @author rhian
 */
public class RequestDialog extends javax.swing.JDialog {
    
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(RequestDialog.class.getName());

    /**
     * Creates new form RequestDialog
     */
    public RequestDialog(java.awt.Frame parent, boolean modal) {
        super(parent, modal);
        initComponents();
    }
    
    private final RequestDAO requestDao = new RequestDAO();
    private Request editing;      // null = creating a new request
    private Request original;     // fresh copy, used to detect stale saves
    private boolean saved = false;

    public static boolean showDialog(java.awt.Component parent, Request existing) {
        java.awt.Window w = javax.swing.SwingUtilities.getWindowAncestor(parent);
        RequestDialog d = new RequestDialog(w instanceof java.awt.Frame ? (java.awt.Frame) w : null, true);
        d.load(existing);                 // fills the fields (this line was missing)
        d.pack();
        Theme.style(d.getContentPane());
        d.pack();
        d.setLocationRelativeTo(parent);
        d.setVisible(true);
        return d.saved;
    }

    private static String blankToNull(String s) {
        return s == null || s.trim().isEmpty() ? null : s.trim();
    }

    private static java.time.LocalDateTime toLdt(javax.swing.JSpinner sp) {
        return ((java.util.Date) sp.getValue()).toInstant()
                .atZone(java.time.ZoneId.systemDefault()).toLocalDateTime()
                .truncatedTo(java.time.temporal.ChronoUnit.MINUTES);
    }

    private static java.util.Date toDate(java.time.LocalDateTime t) {
        return java.util.Date.from(t.atZone(java.time.ZoneId.systemDefault()).toInstant());
    }

    private void error(String msg) {
        javax.swing.JOptionPane.showMessageDialog(this, msg, "Cannot save",
                javax.swing.JOptionPane.WARNING_MESSAGE);
    }

    private void applyKind() {
        boolean sched = rdoScheduled.isSelected();
        boolean creating = editing == null;
        spnAppt.setEnabled(sched && creating);
        txtApptRef.setEnabled(sched && creating);
        cmbIncd.setEnabled(!sched && creating);
        txtCallRef.setEnabled(!sched && creating);
    }

    private void load(Request r) {
        cmbState.setModel(new javax.swing.DefaultComboBoxModel<>(
                new String[]{"Pending", "Accepted", "InService", "Completed", "Cancelled"}));
        cmbIncd.setModel(new javax.swing.DefaultComboBoxModel<>(
                new String[]{"RoadIncident", "MedicalTransport", "InjuryReport", "Assistance", "Other"}));
        spnReceived.setModel(new javax.swing.SpinnerDateModel());
        spnReceived.setEditor(new javax.swing.JSpinner.DateEditor(spnReceived, "yyyy-MM-dd HH:mm"));
        spnAppt.setModel(new javax.swing.SpinnerDateModel());
        spnAppt.setEditor(new javax.swing.JSpinner.DateEditor(spnAppt, "yyyy-MM-dd HH:mm"));
        try {
            for (String[] b : requestDao.barangays()) {
                cmbBrgy.addItem(b[0] + " - " + b[1]);
            }
            editing = r;
            if (r == null) {
                setTitle("New request");
                rdoScheduled.setSelected(true);
                cmbState.setSelectedItem("Pending");
                cmbState.setEnabled(false);
                cmbBrgy.setSelectedIndex(-1);
                cmbIncd.setSelectedIndex(-1);
            } else {
                original = requestDao.findById(r.getReqNo());
                setTitle("Edit request " + r.getReqNo());
                lblReqNo.setText(r.getReqNo());
                rdoScheduled.setSelected(r.getReqType().equals("Scheduled"));
                rdoEmergency.setSelected(r.getReqType().equals("Emergency"));
                rdoScheduled.setEnabled(false);
                rdoEmergency.setEnabled(false);
                spnReceived.setValue(toDate(r.getReceived()));
                spnReceived.setEnabled(false);
                txtCaller.setText(r.getCaller());
                txtPhone.setText(r.getPhone() == null ? "" : r.getPhone());
                txtPatRef.setText(r.getPatRef());
                txtPickup.setText(r.getPickup());
                txtDest.setText(r.getDest() == null ? "" : r.getDest());
                txtRemarks.setText(r.getRemarks() == null ? "" : r.getRemarks());
                for (int i = 0; i < cmbBrgy.getItemCount(); i++) {
                    if (cmbBrgy.getItemAt(i).startsWith(r.getBrgyCode() + " - ")) {
                        cmbBrgy.setSelectedIndex(i);
                    }
                }
                if (r.getApptAt() != null) {
                    spnAppt.setValue(toDate(r.getApptAt()));
                }
                txtApptRef.setText(r.getApptRef() == null ? "" : r.getApptRef());
                if (r.getIncdType() != null) {
                    cmbIncd.setSelectedItem(r.getIncdType());
                }
                txtCallRef.setText(r.getCallRef() == null ? "" : r.getCallRef());
                cmbState.setSelectedItem(r.getReqStat());
            }
            applyKind();
        } catch (java.sql.SQLException e) {
            javax.swing.JOptionPane.showMessageDialog(this, "Database error: " + e.getMessage());
        }
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        grpKind = new javax.swing.ButtonGroup();
        lblReqNo = new javax.swing.JLabel();
        rdoScheduled = new javax.swing.JRadioButton();
        rdoEmergency = new javax.swing.JRadioButton();
        spnReceived = new javax.swing.JSpinner();
        txtCaller = new javax.swing.JTextField();
        txtPhone = new javax.swing.JTextField();
        txtPatRef = new javax.swing.JTextField();
        txtPickup = new javax.swing.JTextField();
        txtDest = new javax.swing.JTextField();
        txtRemarks = new javax.swing.JTextField();
        cmbBrgy = new javax.swing.JComboBox<>();
        spnAppt = new javax.swing.JSpinner();
        txtApptRef = new javax.swing.JTextField();
        cmbIncd = new javax.swing.JComboBox<>();
        txtCallRef = new javax.swing.JTextField();
        cmbState = new javax.swing.JComboBox<>();
        btnSave = new javax.swing.JButton();
        btnCancel = new javax.swing.JButton();
        jLabel1 = new javax.swing.JLabel();
        jLabel2 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        jLabel5 = new javax.swing.JLabel();
        jLabel6 = new javax.swing.JLabel();
        jLabel7 = new javax.swing.JLabel();
        jLabel8 = new javax.swing.JLabel();
        jLabel9 = new javax.swing.JLabel();
        jLabel10 = new javax.swing.JLabel();
        jSeparator1 = new javax.swing.JSeparator();
        jLabel11 = new javax.swing.JLabel();
        jLabel12 = new javax.swing.JLabel();
        jSeparator2 = new javax.swing.JSeparator();
        jLabel13 = new javax.swing.JLabel();
        jLabel14 = new javax.swing.JLabel();
        jLabel15 = new javax.swing.JLabel();
        jSeparator3 = new javax.swing.JSeparator();
        jLabel16 = new javax.swing.JLabel();
        jLabel17 = new javax.swing.JLabel();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);

        lblReqNo.setText("(assigned on save)");

        grpKind.add(rdoScheduled);
        rdoScheduled.setText("Scheduled");
        rdoScheduled.addActionListener(this::rdoScheduledActionPerformed);

        grpKind.add(rdoEmergency);
        rdoEmergency.setText("Emergency");
        rdoEmergency.addActionListener(this::rdoEmergencyActionPerformed);

        txtPickup.addActionListener(this::txtPickupActionPerformed);

        cmbIncd.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "RoadIncident", "MedicalTransport", "InjuryReport", "Assistance", "Other" }));
        cmbIncd.addActionListener(this::cmbIncdActionPerformed);

        cmbState.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Pending", "Accepted", "InService", "Completed ", "Cancelled" }));

        btnSave.setText("Save");
        btnSave.addActionListener(this::btnSaveActionPerformed);

        btnCancel.setText("Cancel");
        btnCancel.addActionListener(this::btnCancelActionPerformed);

        jLabel1.setText("Kind");

        jLabel2.setText("Request no.");

        jLabel3.setText("Received");

        jLabel4.setText("Caller");

        jLabel5.setText("Phone");

        jLabel6.setText("Transport ref");

        jLabel7.setText("Pickup");

        jLabel8.setText("Destination");

        jLabel9.setText("Barangay");

        jLabel10.setText("Scheduled only");

        jLabel11.setText("Appointment");

        jLabel12.setText("Appointment ref");

        jLabel13.setText("Emergency only");

        jLabel14.setText("Incident type");

        jLabel15.setText("Call ref");

        jLabel16.setText("Remarks");

        jLabel17.setText("State");

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jSeparator1, javax.swing.GroupLayout.Alignment.TRAILING)
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(jLabel1, javax.swing.GroupLayout.PREFERRED_SIZE, 37, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(jLabel5, javax.swing.GroupLayout.PREFERRED_SIZE, 37, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(jLabel7, javax.swing.GroupLayout.PREFERRED_SIZE, 37, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(jLabel17, javax.swing.GroupLayout.PREFERRED_SIZE, 43, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(jLabel2, javax.swing.GroupLayout.PREFERRED_SIZE, 96, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(jLabel3, javax.swing.GroupLayout.DEFAULT_SIZE, 97, Short.MAX_VALUE)
                                    .addComponent(jLabel4, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                    .addComponent(jLabel9, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                    .addComponent(jLabel8, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                    .addComponent(jLabel6, javax.swing.GroupLayout.DEFAULT_SIZE, 97, Short.MAX_VALUE)
                                    .addComponent(jLabel11, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                    .addComponent(jLabel10, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                    .addComponent(jLabel16, javax.swing.GroupLayout.PREFERRED_SIZE, 74, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(jLabel12, javax.swing.GroupLayout.PREFERRED_SIZE, 98, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(jLabel14, javax.swing.GroupLayout.PREFERRED_SIZE, 99, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(jLabel15, javax.swing.GroupLayout.PREFERRED_SIZE, 139, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addGap(18, 18, 18)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addGroup(layout.createSequentialGroup()
                                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                            .addGroup(javax.swing.GroupLayout.Alignment.LEADING, layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                                .addComponent(lblReqNo)
                                                .addGroup(layout.createSequentialGroup()
                                                    .addGap(1, 1, 1)
                                                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                                        .addGroup(layout.createSequentialGroup()
                                                            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                                                .addGroup(layout.createSequentialGroup()
                                                                    .addComponent(btnCancel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                                                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                                                    .addComponent(btnSave, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                                                                .addGroup(layout.createSequentialGroup()
                                                                    .addComponent(rdoScheduled, javax.swing.GroupLayout.PREFERRED_SIZE, 98, javax.swing.GroupLayout.PREFERRED_SIZE)
                                                                    .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                                                    .addComponent(rdoEmergency, javax.swing.GroupLayout.PREFERRED_SIZE, 98, javax.swing.GroupLayout.PREFERRED_SIZE))
                                                                .addComponent(spnReceived, javax.swing.GroupLayout.PREFERRED_SIZE, 208, javax.swing.GroupLayout.PREFERRED_SIZE)
                                                                .addComponent(txtCaller, javax.swing.GroupLayout.PREFERRED_SIZE, 208, javax.swing.GroupLayout.PREFERRED_SIZE)
                                                                .addComponent(txtPhone, javax.swing.GroupLayout.PREFERRED_SIZE, 208, javax.swing.GroupLayout.PREFERRED_SIZE)
                                                                .addComponent(txtPatRef, javax.swing.GroupLayout.PREFERRED_SIZE, 208, javax.swing.GroupLayout.PREFERRED_SIZE)
                                                                .addComponent(txtPickup, javax.swing.GroupLayout.PREFERRED_SIZE, 208, javax.swing.GroupLayout.PREFERRED_SIZE)
                                                                .addComponent(txtDest, javax.swing.GroupLayout.PREFERRED_SIZE, 208, javax.swing.GroupLayout.PREFERRED_SIZE)
                                                                .addComponent(cmbBrgy, javax.swing.GroupLayout.PREFERRED_SIZE, 208, javax.swing.GroupLayout.PREFERRED_SIZE)
                                                                .addComponent(cmbState, javax.swing.GroupLayout.PREFERRED_SIZE, 208, javax.swing.GroupLayout.PREFERRED_SIZE)
                                                                .addComponent(txtRemarks, javax.swing.GroupLayout.PREFERRED_SIZE, 208, javax.swing.GroupLayout.PREFERRED_SIZE))
                                                            .addGap(1, 1, 1))
                                                        .addComponent(spnAppt, javax.swing.GroupLayout.PREFERRED_SIZE, 209, javax.swing.GroupLayout.PREFERRED_SIZE))))
                                            .addGroup(javax.swing.GroupLayout.Alignment.LEADING, layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                                .addComponent(txtCallRef, javax.swing.GroupLayout.PREFERRED_SIZE, 206, javax.swing.GroupLayout.PREFERRED_SIZE)
                                                .addComponent(cmbIncd, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.PREFERRED_SIZE, 208, javax.swing.GroupLayout.PREFERRED_SIZE)))
                                        .addGap(20, 20, 20))
                                    .addComponent(txtApptRef, javax.swing.GroupLayout.PREFERRED_SIZE, 230, javax.swing.GroupLayout.PREFERRED_SIZE)))
                            .addComponent(jSeparator2, javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(jSeparator3, javax.swing.GroupLayout.Alignment.TRAILING))
                        .addContainerGap())
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jLabel13)
                        .addGap(0, 0, Short.MAX_VALUE))))
        );

        layout.linkSize(javax.swing.SwingConstants.HORIZONTAL, new java.awt.Component[] {jLabel1, jLabel10, jLabel11, jLabel12, jLabel13, jLabel14, jLabel15, jLabel16, jLabel17, jLabel2, jLabel3, jLabel4, jLabel5, jLabel6, jLabel7, jLabel8, jLabel9});

        layout.linkSize(javax.swing.SwingConstants.HORIZONTAL, new java.awt.Component[] {cmbBrgy, cmbIncd, cmbState, spnAppt, spnReceived, txtApptRef, txtCallRef, txtCaller, txtDest, txtPatRef, txtPhone, txtPickup, txtRemarks});

        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(lblReqNo)
                            .addComponent(jLabel2))
                        .addGap(18, 18, 18)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(rdoScheduled)
                            .addComponent(rdoEmergency)
                            .addComponent(jLabel1))
                        .addGap(18, 18, 18)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(spnReceived, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel3))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(txtCaller, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel4))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(txtPhone, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel5))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(txtPatRef, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(jLabel6))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(txtPickup, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel7))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(txtDest, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel8))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel9)
                    .addComponent(cmbBrgy, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jSeparator1, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel10)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(spnAppt, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel11))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(txtApptRef, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel12))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jSeparator2, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jLabel13)
                .addGap(7, 7, 7)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(cmbIncd, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel14))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(txtCallRef, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel15))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jSeparator3, javax.swing.GroupLayout.PREFERRED_SIZE, 10, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(txtRemarks, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel16))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(cmbState, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel17))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnCancel)
                    .addComponent(btnSave))
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void rdoScheduledActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_rdoScheduledActionPerformed
        applyKind();
    }//GEN-LAST:event_rdoScheduledActionPerformed

    private void rdoEmergencyActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_rdoEmergencyActionPerformed
        applyKind();
    }//GEN-LAST:event_rdoEmergencyActionPerformed

    private void btnSaveActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveActionPerformed
        // TODO add your handling code here:Request r = editing == null ? new Request() : editing;
        Request r = editing == null ? new Request() : editing;
        String brgy = (String) cmbBrgy.getSelectedItem();
        if (brgy == null) {
            error("Choose a barangay.");
            return;
        }
        int sep = brgy.indexOf(" - ");

        if (editing == null) {
            r.setReqType(rdoScheduled.isSelected() ? "Scheduled" : "Emergency");
            r.setReceived(toLdt(spnReceived));
            if (rdoScheduled.isSelected()) {
                r.setApptAt(toLdt(spnAppt));
                r.setApptRef(blankToNull(txtApptRef.getText()));
            } else {
                r.setIncdType((String) cmbIncd.getSelectedItem());
                r.setCallRef(blankToNull(txtCallRef.getText()));
            }
        }
        r.setCaller(blankToNull(txtCaller.getText()));
        r.setPhone(blankToNull(txtPhone.getText()));
        r.setPatRef(blankToNull(txtPatRef.getText()));
        r.setPickup(blankToNull(txtPickup.getText()));
        r.setDest(blankToNull(txtDest.getText()));
        r.setRemarks(blankToNull(txtRemarks.getText()));
        r.setBrgyCode(brgy.substring(0, sep));
        r.setBrgyName(brgy.substring(sep + 3));
        if (editing != null) {
            r.setReqStat((String) cmbState.getSelectedItem());
        }

        try {
            String err = editing == null ? requestDao.create(r) : requestDao.updateChecked(r, original);
            if (err != null) {
                error(err);
                return;
            }
            saved = true;
            if (editing == null) {
                javax.swing.JOptionPane.showMessageDialog(this, "Saved as " + r.getReqNo() + ".");
            }
            dispose();
        } catch (java.sql.SQLException e) {
            javax.swing.JOptionPane.showMessageDialog(this, "Database error: " + e.getMessage());
        }
    }//GEN-LAST:event_btnSaveActionPerformed

    private void btnCancelActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCancelActionPerformed
        dispose();
    }//GEN-LAST:event_btnCancelActionPerformed

    private void cmbIncdActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbIncdActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_cmbIncdActionPerformed

    private void txtPickupActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtPickupActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_txtPickupActionPerformed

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
                RequestDialog dialog = new RequestDialog(new javax.swing.JFrame(), true);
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
    private javax.swing.JButton btnSave;
    private javax.swing.JComboBox<String> cmbBrgy;
    private javax.swing.JComboBox<String> cmbIncd;
    private javax.swing.JComboBox<String> cmbState;
    private javax.swing.ButtonGroup grpKind;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel10;
    private javax.swing.JLabel jLabel11;
    private javax.swing.JLabel jLabel12;
    private javax.swing.JLabel jLabel13;
    private javax.swing.JLabel jLabel14;
    private javax.swing.JLabel jLabel15;
    private javax.swing.JLabel jLabel16;
    private javax.swing.JLabel jLabel17;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JLabel jLabel8;
    private javax.swing.JLabel jLabel9;
    private javax.swing.JSeparator jSeparator1;
    private javax.swing.JSeparator jSeparator2;
    private javax.swing.JSeparator jSeparator3;
    private javax.swing.JLabel lblReqNo;
    private javax.swing.JRadioButton rdoEmergency;
    private javax.swing.JRadioButton rdoScheduled;
    private javax.swing.JSpinner spnAppt;
    private javax.swing.JSpinner spnReceived;
    private javax.swing.JTextField txtApptRef;
    private javax.swing.JTextField txtCallRef;
    private javax.swing.JTextField txtCaller;
    private javax.swing.JTextField txtDest;
    private javax.swing.JTextField txtPatRef;
    private javax.swing.JTextField txtPhone;
    private javax.swing.JTextField txtPickup;
    private javax.swing.JTextField txtRemarks;
    // End of variables declaration//GEN-END:variables
}
