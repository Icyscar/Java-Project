package ui;

import java.awt.CardLayout;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;
import db.DBConnection;

public class Dashboard extends javax.swing.JFrame {

    private int userId;
    private String username;
    private String userRole;

    public Dashboard(int userId, String username, String userRole) {
        this.userId = userId;
        this.username = username;
        this.userRole = userRole;
        initComponents();
        setLocationRelativeTo(null);
        lblWelcome.setText("Welcome, " + username + "!");
        // Set default page to home
        ((CardLayout) mainPanel.getLayout()).show(mainPanel, "home");
    }

    public Dashboard() {
        this(0, "Guest", "Player");
    }

    private void loadTournaments() {
        DefaultTableModel model = new DefaultTableModel(new String[] { "ID", "Tournament Name", "Game" }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblTourney.setModel(model);

        try (Connection conn = DBConnection.connect()) {
            // Joinable if no results published yet
            String sql = "SELECT T_ID, NAME, GAME FROM TOURNAMENTS WHERE T_ID NOT IN (SELECT T_ID FROM RESULTS)";
            ResultSet rs = conn.createStatement().executeQuery(sql);
            while (rs.next()) {
                model.addRow(new Object[] { rs.getInt(1), rs.getString(2), rs.getString(3) });
            }
            if (model.getRowCount() == 0) {
                JOptionPane.showMessageDialog(this, "No tournaments available");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadResults() {
        DefaultTableModel model = new DefaultTableModel(new String[] { "Tournament", "Winner", "Score" }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblResults.setModel(model);

        try (Connection conn = DBConnection.connect()) {
            String sql = "SELECT t.NAME, u.USERNAME, r.SCORE FROM RESULTS r " +
                    "JOIN TOURNAMENTS t ON r.T_ID = t.T_ID " +
                    "JOIN USERS u ON r.WINNER_ID = u.USER_ID " +
                    "WHERE r.T_ID IN (SELECT T_ID FROM PARTICIPATION WHERE USER_ID = ?)";
            PreparedStatement pst = conn.prepareStatement(sql);
            pst.setInt(1, userId);
            ResultSet rs = pst.executeQuery();
            while (rs.next()) {
                model.addRow(new Object[] { rs.getString(1), rs.getString(2), rs.getString(3) });
            }
            if (model.getRowCount() == 0) {
                JOptionPane.showMessageDialog(this, "No results published yet for tournaments you joined");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void joinTournament() {
        int row = tblTourney.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Please select a tournament to join");
            return;
        }

        int tournamentId = (int) tblTourney.getValueAt(row, 0);

        try (Connection conn = DBConnection.connect()) {
            // Check if already joined
            String checkSql = "SELECT COUNT(*) FROM PARTICIPATION WHERE USER_ID = ? AND T_ID = ?";
            PreparedStatement checkPst = conn.prepareStatement(checkSql);
            checkPst.setInt(1, userId);
            checkPst.setInt(2, tournamentId);
            ResultSet rs = checkPst.executeQuery();
            if (rs.next() && rs.getInt(1) > 0) {
                JOptionPane.showMessageDialog(this, "You have already joined this tournament!");
                return;
            }

            // Insert into participation
            String sql = "INSERT INTO PARTICIPATION (USER_ID, T_ID) VALUES (?, ?)";
            PreparedStatement pst = conn.prepareStatement(sql);
            pst.setInt(1, userId);
            pst.setInt(2, tournamentId);
            pst.executeUpdate();
            JOptionPane.showMessageDialog(this, "Joined successfully!");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error joining tournament: " + e.getMessage());
        }
    }

    private void loadProfile() {
        try (Connection conn = DBConnection.connect()) {
            String sql = "SELECT USER_ID, USERNAME, EMAIL FROM USERS WHERE USER_ID = ?";
            PreparedStatement pst = conn.prepareStatement(sql);
            pst.setInt(1, userId);
            ResultSet rs = pst.executeQuery();
            if (rs.next()) {
                lblProfIdVal.setText(String.valueOf(rs.getInt("USER_ID")));
                txtProfileUser.setText(rs.getString("USERNAME"));
                txtProfileEmail.setText(rs.getString("EMAIL"));
                txtProfilePass.setText("");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void updateProfile() {
        String newUsername = txtProfileUser.getText().trim();
        String newEmail = txtProfileEmail.getText().trim();
        String newPassword = new String(txtProfilePass.getPassword());

        if (newUsername.isEmpty() || newEmail.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Username and Email cannot be empty");
            return;
        }

        if (!newEmail.matches("^[A-Za-z0-9+_.-]+@(.+)$")) {
            JOptionPane.showMessageDialog(this, "Invalid email format");
            return;
        }

        if (!newPassword.isEmpty()) {
            if (!newPassword.matches("^(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%^&+=!]).{8,}$")) {
                JOptionPane.showMessageDialog(this,
                        "Password must be at least 8 characters\nInclude uppercase, lowercase, and special character");
                return;
            }
        }

        try (Connection conn = DBConnection.connect()) {
            String sql;
            PreparedStatement pst;
            if (newPassword.isEmpty()) {
                sql = "UPDATE USERS SET USERNAME = ?, EMAIL = ? WHERE USER_ID = ?";
                pst = conn.prepareStatement(sql);
                pst.setString(1, newUsername);
                pst.setString(2, newEmail);
                pst.setInt(3, userId);
            } else {
                sql = "UPDATE USERS SET USERNAME = ?, EMAIL = ?, PASSWORD = ? WHERE USER_ID = ?";
                pst = conn.prepareStatement(sql);
                pst.setString(1, newUsername);
                pst.setString(2, newEmail);
                pst.setString(3, newPassword);
                pst.setInt(4, userId);
            }

            int updated = pst.executeUpdate();
            if (updated > 0) {
                this.username = newUsername;
                lblWelcome.setText("Welcome, " + username + "!");
                JOptionPane.showMessageDialog(this, "Profile updated successfully!");
                ((CardLayout) mainPanel.getLayout()).show(mainPanel, "home");
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error updating profile: " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private void initComponents() {

        sidePanel = new javax.swing.JPanel();
        btnHome = new javax.swing.JButton();
        btnTourney = new javax.swing.JButton();
        btnResults = new javax.swing.JButton();
        btnProfile = new javax.swing.JButton();
        btnLogout = new javax.swing.JButton();
        mainPanel = new javax.swing.JPanel();
        tourneyPanel = new javax.swing.JPanel();
        jScrollPane1 = new javax.swing.JScrollPane();
        tblTourney = new javax.swing.JTable();
        btnJoin = new javax.swing.JButton();

        resultsPage = new javax.swing.JPanel();
        jScrollPane2 = new javax.swing.JScrollPane();
        tblResults = new javax.swing.JTable();
        profilePanel = new javax.swing.JPanel();
        lblProfTitle = new javax.swing.JLabel();
        lblProfId = new javax.swing.JLabel();
        lblProfIdVal = new javax.swing.JLabel();
        lblProfUser = new javax.swing.JLabel();
        txtProfileUser = new javax.swing.JTextField();
        lblProfEmail = new javax.swing.JLabel();
        txtProfileEmail = new javax.swing.JTextField();
        lblProfPass = new javax.swing.JLabel();
        txtProfilePass = new javax.swing.JPasswordField();
        btnUpdateProfile = new javax.swing.JButton();
        homePanel = new javax.swing.JPanel();
        lblWelcome = new javax.swing.JLabel();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("OGTMS - Player Dashboard");

        sidePanel.setBackground(new java.awt.Color(82, 115, 148));

        btnHome.setText("Home");
        btnHome.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnHomeActionPerformed(evt);
            }
        });

        btnTourney.setText("Tournaments");
        btnTourney.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnTourneyActionPerformed(evt);
            }
        });

        btnResults.setText("Results");
        btnResults.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnResultsActionPerformed(evt);
            }
        });

        btnProfile.setText("Profile");
        btnProfile.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnProfileActionPerformed(evt);
            }
        });

        btnLogout.setText("Logout");
        btnLogout.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnLogoutActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout sidePanelLayout = new javax.swing.GroupLayout(sidePanel);
        sidePanel.setLayout(sidePanelLayout);
        sidePanelLayout.setHorizontalGroup(
                sidePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(sidePanelLayout.createSequentialGroup()
                                .addContainerGap()
                                .addGroup(sidePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                        .addComponent(btnHome, javax.swing.GroupLayout.DEFAULT_SIZE,
                                                javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                        .addComponent(btnTourney, javax.swing.GroupLayout.DEFAULT_SIZE, 168,
                                                Short.MAX_VALUE)
                                        .addComponent(btnResults, javax.swing.GroupLayout.DEFAULT_SIZE,
                                                javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                        .addComponent(btnProfile, javax.swing.GroupLayout.DEFAULT_SIZE,
                                                javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                        .addComponent(btnLogout, javax.swing.GroupLayout.DEFAULT_SIZE,
                                                javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                                .addContainerGap()));
        sidePanelLayout.setVerticalGroup(
                sidePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(sidePanelLayout.createSequentialGroup()
                                .addGap(25, 25, 25)
                                .addComponent(btnHome, javax.swing.GroupLayout.PREFERRED_SIZE, 35,
                                        javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(btnTourney, javax.swing.GroupLayout.PREFERRED_SIZE, 35,
                                        javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(btnResults, javax.swing.GroupLayout.PREFERRED_SIZE, 35,
                                        javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(btnProfile, javax.swing.GroupLayout.PREFERRED_SIZE, 35,
                                        javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED,
                                        javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(btnLogout, javax.swing.GroupLayout.PREFERRED_SIZE, 35,
                                        javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addContainerGap()));

        mainPanel.setBackground(new java.awt.Color(236, 240, 241));
        mainPanel.setLayout(new java.awt.CardLayout());

        tourneyPanel.setLayout(new java.awt.BorderLayout());

        jScrollPane1.setViewportView(tblTourney);

        tourneyPanel.add(jScrollPane1, java.awt.BorderLayout.CENTER);

        btnJoin.setText("Join Tournament");
        btnJoin.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnJoinActionPerformed(evt);
            }
        });
        tourneyPanel.add(btnJoin, java.awt.BorderLayout.PAGE_END);

        mainPanel.add(tourneyPanel, "tourney");

        resultsPage.setLayout(new java.awt.BorderLayout());

        jScrollPane2.setViewportView(tblResults);

        resultsPage.add(jScrollPane2, java.awt.BorderLayout.CENTER);

        mainPanel.add(resultsPage, "results");

        profilePanel.setBackground(new java.awt.Color(255, 255, 255));

        lblProfTitle.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        lblProfTitle.setText("Update Profile");

        lblProfId.setText("User ID:");

        lblProfIdVal.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N

        lblProfUser.setText("Username:");

        lblProfEmail.setText("Email:");

        lblProfPass.setText("New Password (leave blank to keep current):");

        btnUpdateProfile.setText("Update Profile");
        btnUpdateProfile.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnUpdateProfileActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout profilePanelLayout = new javax.swing.GroupLayout(profilePanel);
        profilePanel.setLayout(profilePanelLayout);
        profilePanelLayout.setHorizontalGroup(
                profilePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(profilePanelLayout.createSequentialGroup()
                                .addGap(50, 50, 50)
                                .addGroup(profilePanelLayout
                                        .createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                        .addComponent(lblProfTitle)
                                        .addGroup(profilePanelLayout.createSequentialGroup()
                                                .addComponent(lblProfId)
                                                .addGap(18, 18, 18)
                                                .addComponent(lblProfIdVal))
                                        .addComponent(lblProfUser)
                                        .addComponent(txtProfileUser)
                                        .addComponent(lblProfEmail)
                                        .addComponent(txtProfileEmail)
                                        .addComponent(lblProfPass)
                                        .addComponent(txtProfilePass)
                                        .addComponent(btnUpdateProfile, javax.swing.GroupLayout.DEFAULT_SIZE, 300,
                                                Short.MAX_VALUE))
                                .addContainerGap(254, Short.MAX_VALUE)));
        profilePanelLayout.setVerticalGroup(
                profilePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(profilePanelLayout.createSequentialGroup()
                                .addGap(40, 40, 40)
                                .addComponent(lblProfTitle)
                                .addGap(20, 20, 20)
                                .addGroup(profilePanelLayout
                                        .createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                        .addComponent(lblProfId)
                                        .addComponent(lblProfIdVal))
                                .addGap(20, 20, 20)
                                .addComponent(lblProfUser)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(txtProfileUser, javax.swing.GroupLayout.PREFERRED_SIZE, 30,
                                        javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(15, 15, 15)
                                .addComponent(lblProfEmail)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(txtProfileEmail, javax.swing.GroupLayout.PREFERRED_SIZE, 30,
                                        javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(15, 15, 15)
                                .addComponent(lblProfPass)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(txtProfilePass, javax.swing.GroupLayout.PREFERRED_SIZE, 30,
                                        javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(25, 25, 25)
                                .addComponent(btnUpdateProfile, javax.swing.GroupLayout.PREFERRED_SIZE, 35,
                                        javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addContainerGap(70, Short.MAX_VALUE)));

        mainPanel.add(profilePanel, "profile");

        homePanel.setBackground(new java.awt.Color(255, 255, 255));

        lblWelcome.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        lblWelcome.setText("Welcome to OGTMS");

        javax.swing.GroupLayout homePanelLayout = new javax.swing.GroupLayout(homePanel);
        homePanel.setLayout(homePanelLayout);
        homePanelLayout.setHorizontalGroup(
                homePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(homePanelLayout.createSequentialGroup()
                                .addGap(164, 164, 164)
                                .addComponent(lblWelcome)
                                .addContainerGap(213, Short.MAX_VALUE)));
        homePanelLayout.setVerticalGroup(
                homePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(homePanelLayout.createSequentialGroup()
                                .addGap(133, 133, 133)
                                .addComponent(lblWelcome)
                                .addContainerGap(273, Short.MAX_VALUE)));

        mainPanel.add(homePanel, "home");

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
                layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(layout.createSequentialGroup()
                                .addComponent(sidePanel, javax.swing.GroupLayout.PREFERRED_SIZE,
                                        javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(0, 0, 0)
                                .addComponent(mainPanel, javax.swing.GroupLayout.DEFAULT_SIZE,
                                        javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)));
        layout.setVerticalGroup(
                layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(sidePanel, javax.swing.GroupLayout.DEFAULT_SIZE,
                                javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(mainPanel, javax.swing.GroupLayout.DEFAULT_SIZE,
                                javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE));

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void btnHomeActionPerformed(java.awt.event.ActionEvent evt) {
        ((CardLayout) mainPanel.getLayout()).show(mainPanel, "home");
    }// GEN-LAST:event_btnHomeActionPerformed

    private void btnTourneyActionPerformed(java.awt.event.ActionEvent evt) {
        loadTournaments();
        ((CardLayout) mainPanel.getLayout()).show(mainPanel, "tourney");
    }// GEN-LAST:event_btnTourneyActionPerformed

    private void btnResultsActionPerformed(java.awt.event.ActionEvent evt) {
        loadResults();
        ((CardLayout) mainPanel.getLayout()).show(mainPanel, "results");
    }// GEN-LAST:event_btnResultsActionPerformed

    private void btnLogoutActionPerformed(java.awt.event.ActionEvent evt) {
        new login().setVisible(true);
        this.dispose();
    }// GEN-LAST:event_btnLogoutActionPerformed

    private void btnProfileActionPerformed(java.awt.event.ActionEvent evt) {
        loadProfile();
        ((CardLayout) mainPanel.getLayout()).show(mainPanel, "profile");
    }

    private void btnUpdateProfileActionPerformed(java.awt.event.ActionEvent evt) {
        updateProfile();
    }

    private void btnJoinActionPerformed(java.awt.event.ActionEvent evt) {
        joinTournament();
    }

    public static void main(String args[]) {
        java.awt.EventQueue.invokeLater(() -> new Dashboard().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnHome;
    private javax.swing.JButton btnJoin;
    private javax.swing.JButton btnLogout;

    private javax.swing.JButton btnProfile;
    private javax.swing.JButton btnResults;
    private javax.swing.JButton btnTourney;
    private javax.swing.JButton btnUpdateProfile;
    private javax.swing.JPanel homePanel;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JLabel lblProfEmail;
    private javax.swing.JLabel lblProfId;
    private javax.swing.JLabel lblProfIdVal;
    private javax.swing.JLabel lblProfPass;
    private javax.swing.JLabel lblProfTitle;
    private javax.swing.JLabel lblProfUser;
    private javax.swing.JLabel lblWelcome;
    private javax.swing.JPanel mainPanel;
    private javax.swing.JPanel profilePanel;
    private javax.swing.JPanel resultsPage;
    private javax.swing.JPanel sidePanel;
    private javax.swing.JTable tblResults;
    private javax.swing.JTable tblTourney;
    private javax.swing.JPanel tourneyPanel;
    private javax.swing.JTextField txtProfileEmail;
    private javax.swing.JPasswordField txtProfilePass;
    private javax.swing.JTextField txtProfileUser;
    // End of variables declaration//GEN-END:variables
}
