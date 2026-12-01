/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JDialog.java to edit this template
 */
package gui;

import dao.DeploymentDAO;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import model.Deployment;
import model.enums.DeploymentStatus;
/**
 *
 * @author rhian
 */
public class DeploymentDialog extends javax.swing.JDialog {
    
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(DeploymentDialog.class.getName());

    /**
     * Creates new form RequestDialog
     */
    public DeploymentDialog(java.awt.Frame parent, boolean modal) {
        super(parent, modal);
        initComponents();
    }
    
        private final DeploymentDAO dao = new DeploymentDAO();
    private Deployment editing;      // null = creating a new deployment
    private Deployment original;     // fresh copy from the DB, used to detect stale saves
    private boolean saved = false;

    public static boolean showDialog(java.awt.Component parent, Deployment existing) {
        java.awt.Window w = javax.swing.SwingUtilities.getWindowAncestor(parent);
        DeploymentDialog d = new DeploymentDialog(w instanceof java.awt.Frame ? (java.awt.Frame) w : null, true);
        d.load(existing);
        Theme.style(d.getContentPane());
        d.pack();
        d.setLocationRelativeTo(parent);
        d.setVisible(true);
        return d.saved;
    }

    private static String blankToNull(String s) {
        return s == null || s.trim().isEmpty() ? null : s.trim();
    }

    private void error(String msg) {
        javax.swing.JOptionPane.showMessageDialog(this, msg, "Cannot save",
                javax.swing.JOptionPane.WARNING_MESSAGE);
    }

    // a milestone spinner is only usable while its checkbox is ticked
    private void wire(javax.swing.JCheckBox chk, javax.swing.JSpinner spn) {
        spn.setEnabled(chk.isSelected());
        chk.addActionListener(e -> spn.setEnabled(chk.isSelected()));
    }

    private void setMilestone(javax.swing.JCheckBox chk, javax.swing.JSpinner spn, LocalDateTime t) {
        chk.setSelected(t != null);
        spn.setEnabled(t != null);
        if (t != null) {
            spn.setValue(DateUtil.toDate(t));
        }
    }

    private LocalDateTime getMilestone(javax.swing.JCheckBox chk, javax.swing.JSpinner spn) {
        return chk.isSelected() ? DateUtil.toLdt(spn) : null;
    }

    private void load(Deployment d) {
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);
        DateUtil.setupDateTime(spnAssigned, now);
        DateUtil.setupDateTime(spnPlanEnd, now.plusHours(2));
        DateUtil.setupDateTime(spnDepart, now);
        DateUtil.setupDateTime(spnArrive, now);
        DateUtil.setupDateTime(spnDest, now);
        DateUtil.setupDateTime(spnClear, now);
        wire(chkDepart, spnDepart);
        wire(chkArrive, spnArrive);
        wire(chkDest, spnDest);
        wire(chkClear, spnClear);

        // state list comes from the enum, which replaces the hard-coded one in the design
        String[] states = new String[DeploymentStatus.values().length];
        for (int i = 0; i < states.length; i++) {
            states[i] = DeploymentStatus.values()[i].getDatabaseValue();
        }
        cmbStat.setModel(new javax.swing.DefaultComboBoxModel<>(states));

        editing = d;
        if (d == null) {
            setTitle("New deployment");
            lblDepNo.setText("(assigned on save)");
            // movement can only be recorded after the attempt exists
            for (javax.swing.JCheckBox c : new javax.swing.JCheckBox[]{chkDepart, chkArrive, chkDest, chkClear}) {
                c.setEnabled(false);
            }
            return;
        }
        try {
            original = dao.findById(d.getDepNo());
        } catch (java.sql.SQLException e) {
            javax.swing.JOptionPane.showMessageDialog(this, "Database error: " + e.getMessage());
        }
        setTitle("Update deployment " + d.getDepNo());
        lblDepNo.setText(d.getDepNo());
        txtReq.setText(d.getReqNo());
        txtRes.setText(d.getResNo() == null ? "" : d.getResNo());
        txtAmb.setText(d.getAmbNo());
        spnAssigned.setValue(DateUtil.toDate(d.getAssigned()));
        spnPlanEnd.setValue(DateUtil.toDate(d.getPlanEnd()));
        // identity, link and schedule are fixed once created
        txtReq.setEnabled(false);
        txtRes.setEnabled(false);
        txtAmb.setEnabled(false);
        spnAssigned.setEnabled(false);
        spnPlanEnd.setEnabled(false);
        setMilestone(chkDepart, spnDepart, d.getDepartAt());
        setMilestone(chkArrive, spnArrive, d.getArriveAt());
        setMilestone(chkDest, spnDest, d.getDestAt());
        setMilestone(chkClear, spnClear, d.getClearAt());
        cmbStat.setSelectedItem(d.getDepStat().getDatabaseValue());
        txtNote.setText(d.getEndNote() == null ? "" : d.getEndNote());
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
        lblDepNo = new javax.swing.JLabel();
        spnAssigned = new javax.swing.JSpinner();
        txtReq = new javax.swing.JTextField();
        txtRes = new javax.swing.JTextField();
        txtAmb = new javax.swing.JTextField();
        txtNote = new javax.swing.JTextField();
        spnPlanEnd = new javax.swing.JSpinner();
        cmbStat = new javax.swing.JComboBox<>();
        btnSave = new javax.swing.JButton();
        btnCancel = new javax.swing.JButton();
        jLabel2 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        jLabel5 = new javax.swing.JLabel();
        jLabel6 = new javax.swing.JLabel();
        jLabel11 = new javax.swing.JLabel();
        jLabel16 = new javax.swing.JLabel();
        jLabel17 = new javax.swing.JLabel();
        chkDepart = new javax.swing.JCheckBox();
        spnDepart = new javax.swing.JSpinner();
        spnArrive = new javax.swing.JSpinner();
        chkArrive = new javax.swing.JCheckBox();
        spnDest = new javax.swing.JSpinner();
        chkDest = new javax.swing.JCheckBox();
        spnClear = new javax.swing.JSpinner();
        chkClear = new javax.swing.JCheckBox();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);

        lblDepNo.setText("(assigned on save)");

        cmbStat.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Pending", "Accepted", "InService", "Completed ", "Cancelled" }));

        btnSave.setText("Save");
        btnSave.addActionListener(this::btnSaveActionPerformed);

        btnCancel.setText("Cancel");
        btnCancel.addActionListener(this::btnCancelActionPerformed);

        jLabel2.setText("Deployment No.");

        jLabel3.setText("Assigned");

        jLabel4.setText("Request No.");

        jLabel5.setText("Reservation No.");

        jLabel6.setText("Ambulance No.");

        jLabel11.setText("Planned End");

        jLabel16.setText("Note");

        jLabel17.setText("State");

        chkDepart.setText("Departed");

        chkArrive.setText("Arrived at Scene");

        chkDest.setText("At Destination");

        chkClear.setText("Cleared");

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(30, 30, 30)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jLabel3, javax.swing.GroupLayout.PREFERRED_SIZE, 86, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(0, 0, Short.MAX_VALUE))
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                .addGroup(layout.createSequentialGroup()
                                    .addGap(145, 145, 145)
                                    .addComponent(cmbStat, javax.swing.GroupLayout.PREFERRED_SIZE, 209, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addGroup(javax.swing.GroupLayout.Alignment.LEADING, layout.createSequentialGroup()
                                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                            .addComponent(jLabel2, javax.swing.GroupLayout.PREFERRED_SIZE, 96, javax.swing.GroupLayout.PREFERRED_SIZE)
                                            .addComponent(jLabel4, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                            .addComponent(jLabel6, javax.swing.GroupLayout.DEFAULT_SIZE, 97, Short.MAX_VALUE)
                                            .addComponent(jLabel5, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                                        .addComponent(chkDepart)
                                        .addComponent(chkArrive)
                                        .addComponent(chkDest)
                                        .addComponent(chkClear))
                                    .addGap(48, 48, 48)
                                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                        .addComponent(txtNote)
                                        .addComponent(spnPlanEnd, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, 209, Short.MAX_VALUE)
                                        .addComponent(spnAssigned)
                                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                                            .addComponent(txtAmb, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.DEFAULT_SIZE, 207, Short.MAX_VALUE)
                                            .addComponent(txtRes, javax.swing.GroupLayout.Alignment.LEADING)
                                            .addComponent(txtReq, javax.swing.GroupLayout.Alignment.LEADING))
                                        .addComponent(lblDepNo)
                                        .addComponent(spnDepart)
                                        .addComponent(spnArrive)
                                        .addComponent(spnDest)
                                        .addComponent(spnClear))))
                            .addComponent(jLabel16, javax.swing.GroupLayout.PREFERRED_SIZE, 74, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel17, javax.swing.GroupLayout.PREFERRED_SIZE, 43, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(btnCancel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(btnSave, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                            .addComponent(jLabel11, javax.swing.GroupLayout.PREFERRED_SIZE, 102, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGap(30, 30, 30))))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(30, 30, 30)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblDepNo)
                    .addComponent(jLabel2))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(txtReq, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel4))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(txtRes, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel5))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(txtAmb, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(jLabel6))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(spnAssigned, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel3))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(spnPlanEnd, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel11))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(spnDepart, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(chkDepart))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(spnArrive, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(chkArrive))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(spnDest, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(chkDest))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(spnClear, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(chkClear))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(cmbStat, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel17))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(txtNote, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel16))
                .addGap(18, 18, 18)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnCancel)
                    .addComponent(btnSave))
                .addContainerGap(30, Short.MAX_VALUE))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void btnSaveActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveActionPerformed
        try {
            if (editing == null) {
                create();
            } else {
                update();
            }
        } catch (java.sql.SQLException e) {
            error(e.getMessage());   // the DAO's messages are already written for the user
        }
    }

    private void create() throws java.sql.SQLException {
        if (blankToNull(txtReq.getText()) == null) {
            error("Enter the request number.");
            return;
        }
        if (blankToNull(txtAmb.getText()) == null) {
            error("Enter the ambulance number.");
            return;
        }
        LocalDateTime assigned = DateUtil.toLdt(spnAssigned);
        LocalDateTime planEnd = DateUtil.toLdt(spnPlanEnd);
        if (!planEnd.isAfter(assigned)) {
            error("Planned end must be after the assigned time.");
            return;
        }
        Deployment d = new Deployment();
        d.setDepNo(null);   // DAO generates DP-YYYY-NNNNN
        d.setReqNo(txtReq.getText().trim());
        d.setResNo(blankToNull(txtRes.getText()));
        d.setAmbNo(txtAmb.getText().trim());
        d.setAssigned(assigned);
        d.setPlanEnd(planEnd);
        d.setDepStat(DeploymentStatus.fromDatabase((String) cmbStat.getSelectedItem()));
        d.setEndNote(blankToNull(txtNote.getText()));

        if (dao.insert(d)) {
            saved = true;
            javax.swing.JOptionPane.showMessageDialog(this, "Saved as " + d.getDepNo() + ".");
            dispose();
        }
    }
    
    private void update() throws java.sql.SQLException {
        LocalDateTime[] t = {
            getMilestone(chkDepart, spnDepart), getMilestone(chkArrive, spnArrive),
            getMilestone(chkDest, spnDest), getMilestone(chkClear, spnClear)};
        LocalDateTime prev = editing.getAssigned();
        for (LocalDateTime x : t) {   // each recorded milestone must not be earlier than the one before it
            if (x == null) {
                continue;
            }
            if (x.isBefore(prev)) {
                error("Milestones must be in order: assigned, departed, arrived, at destination, cleared.");
                return;
            }
            prev = x;
        }
        Deployment u = editing;
        u.setDepartAt(t[0]);
        u.setArriveAt(t[1]);
        u.setDestAt(t[2]);
        u.setClearAt(t[3]);
        u.setDepStat(DeploymentStatus.fromDatabase((String) cmbStat.getSelectedItem()));
        u.setEndNote(blankToNull(txtNote.getText()));

        if (original == null || !dao.updateMilestones(u, original)) {
            error("This deployment was changed or removed by someone else. Close this window, search again and retry.");
            return;
        }
        saved = true;
        dispose();
    }//GEN-LAST:event_btnSaveActionPerformed

    private void btnCancelActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCancelActionPerformed
        dispose();
    }//GEN-LAST:event_btnCancelActionPerformed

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
                DeploymentDialog dialog = new DeploymentDialog(new javax.swing.JFrame(), true);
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
    private javax.swing.JCheckBox chkArrive;
    private javax.swing.JCheckBox chkClear;
    private javax.swing.JCheckBox chkDepart;
    private javax.swing.JCheckBox chkDest;
    private javax.swing.JComboBox<String> cmbStat;
    private javax.swing.ButtonGroup grpKind;
    private javax.swing.JLabel jLabel11;
    private javax.swing.JLabel jLabel16;
    private javax.swing.JLabel jLabel17;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel lblDepNo;
    private javax.swing.JSpinner spnArrive;
    private javax.swing.JSpinner spnAssigned;
    private javax.swing.JSpinner spnClear;
    private javax.swing.JSpinner spnDepart;
    private javax.swing.JSpinner spnDest;
    private javax.swing.JSpinner spnPlanEnd;
    private javax.swing.JTextField txtAmb;
    private javax.swing.JTextField txtNote;
    private javax.swing.JTextField txtReq;
    private javax.swing.JTextField txtRes;
    // End of variables declaration//GEN-END:variables
}
