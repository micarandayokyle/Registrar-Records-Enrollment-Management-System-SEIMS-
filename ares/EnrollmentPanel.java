

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

public class EnrollmentPanel extends JPanel {
    private JComboBox<String> cmbStudents, cmbSubjects, cmbSemester;
    private JTextField txtSchoolYear;
    private DefaultTableModel cartModel;
    private JTable tblCart;

    public EnrollmentPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JPanel topForm = new JPanel(new GridLayout(3, 4, 10, 10));
        cmbStudents = new JComboBox<>();
        cmbSubjects = new JComboBox<>();
        txtSchoolYear = new JTextField("2026-2027");
        cmbSemester = new JComboBox<>(new String[]{"1st Semester", "2nd Semester", "Summer"});
        JButton btnAddSub = new JButton("Add Subject");
        JButton btnRefresh = new JButton("Reload Lists");

        topForm.add(new JLabel("Select Student:")); topForm.add(cmbStudents);
        topForm.add(new JLabel("School Year:")); topForm.add(txtSchoolYear);
        topForm.add(new JLabel("Select Subject:")); topForm.add(cmbSubjects);
        topForm.add(new JLabel("Semester:")); topForm.add(cmbSemester);
        topForm.add(btnRefresh); topForm.add(btnAddSub);

        cartModel = new DefaultTableModel(new String[]{"Subject ID", "Subject Details"}, 0);
        tblCart = new JTable(cartModel);

        JButton btnEnroll = new JButton("Confirm & Save Enrollment");
        btnEnroll.setBackground(new Color(46, 125, 50));
        btnEnroll.setForeground(Color.WHITE);

        add(topForm, BorderLayout.NORTH);
        add(new JScrollPane(tblCart), BorderLayout.CENTER);
        add(btnEnroll, BorderLayout.SOUTH);

        loadDropdowns();

        btnRefresh.addActionListener(e -> loadDropdowns());
        btnAddSub.addActionListener(e -> addSubjectToCart());
        btnEnroll.addActionListener(e -> saveEnrollment());
    }

    public void loadDropdowns() {
        cmbStudents.removeAllItems();
        cmbSubjects.removeAllItems();
        try (Connection con = DBConnection.getConnection(); Statement st = con.createStatement()) {
            ResultSet rs1 = st.executeQuery("SELECT student_id, full_name FROM students");
            while (rs1.next()) {
                cmbStudents.addItem(rs1.getString("student_id") + " - " + rs1.getString("full_name"));
            }
            ResultSet rs2 = st.executeQuery("SELECT subject_id, subject_code, subject_title FROM subjects");
            while (rs2.next()) {
                cmbSubjects.addItem(rs2.getInt("subject_id") + " - " + rs2.getString("subject_code") + ": " + rs2.getString("subject_title"));
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Load Error: " + ex.getMessage());
        }
    }

    private void addSubjectToCart() {
        if (cmbSubjects.getSelectedItem() == null) return;
        String selected = cmbSubjects.getSelectedItem().toString();
        String subId = selected.split(" - ")[0];

        for (int i = 0; i < cartModel.getRowCount(); i++) {
            if (cartModel.getValueAt(i, 0).toString().equals(subId)) {
                JOptionPane.showMessageDialog(this, "Subject already added!");
                return;
            }
        }
        cartModel.addRow(new Object[]{subId, selected});
    }

    private void saveEnrollment() {
        if (cmbStudents.getSelectedItem() == null || cartModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "Select a student and at least one subject.");
            return;
        }
        String studentId = cmbStudents.getSelectedItem().toString().split(" - ")[0];
        String sy = txtSchoolYear.getText().trim();
        String sem = cmbSemester.getSelectedItem().toString();

        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            String sqlHead = "INSERT INTO enrollments (student_id, school_year, semester) VALUES (?, ?, ?)";
            PreparedStatement psHead = con.prepareStatement(sqlHead, Statement.RETURN_GENERATED_KEYS);
            psHead.setString(1, studentId);
            psHead.setString(2, sy);
            psHead.setString(3, sem);
            psHead.executeUpdate();

            ResultSet keys = psHead.getGeneratedKeys();
            keys.next();
            int enrollmentId = keys.getInt(1);

            String sqlDet = "INSERT INTO enrollment_details (enrollment_id, subject_id) VALUES (?, ?)";
            PreparedStatement psDet = con.prepareStatement(sqlDet);
            for (int i = 0; i < cartModel.getRowCount(); i++) {
                psDet.setInt(1, enrollmentId);
                psDet.setInt(2, Integer.parseInt(cartModel.getValueAt(i, 0).toString()));
                psDet.addBatch();
            }
            psDet.executeBatch();
            con.commit();

            JOptionPane.showMessageDialog(this, "Enrollment Saved! Transaction #" + enrollmentId);
            cartModel.setRowCount(0);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Enrollment Failed: " + ex.getMessage());
        }
    }
}
