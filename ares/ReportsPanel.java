
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.print.PrinterException;
import java.sql.*;

public class ReportsPanel extends JPanel {
    private DefaultTableModel reportModel;
    private JTable tblReport;
    private JTextField txtSearch;
    private JLabel lblSummary;

    public ReportsPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        txtSearch = new JTextField(20);
        JButton btnFilter = new JButton("Search Student / Course");
        JButton btnPrint = new JButton("Print Report");

        filterBar.add(new JLabel("Filter:"));
        filterBar.add(txtSearch);
        filterBar.add(btnFilter);
        filterBar.add(btnPrint);

        reportModel = new DefaultTableModel(
            new String[]{"Enroll ID", "Student ID", "Student Name", "Course", "Term", "Subjects Enrolled", "Total Units"}, 0
        );
        tblReport = new JTable(reportModel);

        lblSummary = new JLabel("Total Enrollment Records: 0");
        lblSummary.setFont(new Font("SansSerif", Font.BOLD, 13));

        add(filterBar, BorderLayout.NORTH);
        add(new JScrollPane(tblReport), BorderLayout.CENTER);
        add(lblSummary, BorderLayout.SOUTH);

        loadReports("");

        btnFilter.addActionListener(e -> loadReports(txtSearch.getText().trim()));
        btnPrint.addActionListener(e -> {
            try {
                tblReport.print();
            } catch (PrinterException ex) {
                JOptionPane.showMessageDialog(this, "Print Error: " + ex.getMessage());
            }
        });
    }

    public void loadReports(String keyword) {
        reportModel.setRowCount(0);
        String sql = "SELECT e.enrollment_id, s.student_id, s.full_name, c.course_code, " +
                     "CONCAT(e.school_year, ' (', e.semester, ')') AS term, " +
                     "COUNT(ed.subject_id) AS sub_count, IFNULL(SUM(sub.units), 0) AS total_units " +
                     "FROM enrollments e " +
                     "JOIN students s ON e.student_id = s.student_id " +
                     "LEFT JOIN courses c ON s.course_id = c.course_id " +
                     "LEFT JOIN enrollment_details ed ON e.enrollment_id = ed.enrollment_id " +
                     "LEFT JOIN subjects sub ON ed.subject_id = sub.subject_id " +
                     "WHERE s.full_name LIKE ? OR c.course_code LIKE ? OR s.student_id LIKE ? " +
                     "GROUP BY e.enrollment_id ORDER BY e.enrollment_id DESC";

        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            String queryParam = "%" + keyword + "%";
            ps.setString(1, queryParam);
            ps.setString(2, queryParam);
            ps.setString(3, queryParam);
            ResultSet rs = ps.executeQuery();

            int count = 0;
            while (rs.next()) {
                reportModel.addRow(new Object[]{
                    rs.getInt("enrollment_id"),
                    rs.getString("student_id"),
                    rs.getString("full_name"),
                    rs.getString("course_code"),
                    rs.getString("term"),
                    rs.getInt("sub_count"),
                    rs.getInt("total_units")
                });
                count++;
            }
            lblSummary.setText("Total Enrollment Records: " + count);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Report Error: " + ex.getMessage());
        }
    }
}
