package ui;

import java.awt.CardLayout;
import java.awt.GridLayout;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import db.DBConnection;

public class AdminDashboard extends javax.swing.JFrame {

    private int userId;
    private String username;
    private String userRole;

    public AdminDashboard(int userId, String username, String userRole) {
        this.userId = userId;
        this.username = username;
        this.userRole = userRole;
        initComponents();
        setLocationRelativeTo(null);
        // Initial pre-fill
        lblProfIdVal.setText(String.valueOf(userId));
        txtProfileUser.setText(username);
        loadStatistics();
        loadProfile();
        // Set default page to home
        ((CardLayout) mainPanel.getLayout()).show(mainPanel, "home");
    }

    public AdminDashboard() {
        this(0, "Admin", "admin");
    }

    private void loadStatistics() {
        try (Connection conn = DBConnection.connect()) {
            ResultSet rs = conn.createStatement().executeQuery(
                    "SELECT (SELECT COUNT(*) FROM USERS), (SELECT COUNT(*) FROM TOURNAMENTS), (SELECT COUNT(*) FROM PARTICIPATION) FROM DUAL");
            if (rs.next()) {
                lblStatUsers.setText(rs.getString(1));
                lblStatTourneys.setText(rs.getString(2));
                lblStatPlayers.setText(rs.getString(3));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadAllUsers() {
        DefaultTableModel model = (DefaultTableModel) tblUsers.getModel();
        model.setRowCount(0);
        try (Connection conn = DBConnection.connect()) {
            ResultSet rs = conn.createStatement().executeQuery("SELECT USER_ID, USERNAME, EMAIL, ROLE FROM USERS");
            while (rs.next()) {
                model.addRow(new Object[] { rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4) });
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadTournaments() {
        DefaultTableModel model = (DefaultTableModel) tblTourneys.getModel();
        model.setRowCount(0);
        try (Connection conn = DBConnection.connect()) {
            ResultSet rs = conn.createStatement().executeQuery("SELECT T_ID, NAME, GAME FROM TOURNAMENTS");
            while (rs.next()) {
                model.addRow(new Object[] { rs.getInt(1), rs.getString(2), rs.getString(3) });
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadResults() {
        DefaultTableModel model = (DefaultTableModel) tblResults.getModel();
        model.setRowCount(0);
        try (Connection conn = DBConnection.connect()) {
            String sql = "SELECT t.NAME, u.USERNAME, r.SCORE FROM RESULTS r " +
                    "JOIN TOURNAMENTS t ON r.T_ID = t.T_ID " +
                    "JOIN USERS u ON r.WINNER_ID = u.USER_ID";
            ResultSet rs = conn.createStatement().executeQuery(sql);
            while (rs.next()) {
                model.addRow(new Object[] { rs.getString(1), rs.getString(2), rs.getString(3) });
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadProfile() {
        if (userId <= 0)
            return;
        try (Connection conn = DBConnection.connect()) {
            String sql = "SELECT USER_ID, USERNAME, EMAIL FROM USERS WHERE USER_ID = ?";
            PreparedStatement pst = conn.prepareStatement(sql);
            pst.setInt(1, userId);
            ResultSet rs = pst.executeQuery();
            if (rs.next()) {
                lblProfIdVal.setText(String.valueOf(rs.getInt(1)));
                txtProfileUser.setText(rs.getString(2));
                txtProfileEmail.setText(rs.getString(3));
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
                JOptionPane.showMessageDialog(this, "Admin Profile updated successfully!");
                ((CardLayout) mainPanel.getLayout()).show(mainPanel, "home");
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error updating profile: " + e.getMessage());
        }
    }

    private void removeTournament() {
        int row = tblTourneys.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Please select a tournament to remove");
            return;
        }

        int tId = (int) tblTourneys.getValueAt(row, 0);
        String name = (String) tblTourneys.getValueAt(row, 1);

        int resp = JOptionPane.showConfirmDialog(this, "Remove tournament " + name + " and its results?", "Confirm",
                JOptionPane.YES_NO_OPTION);
        if (resp == JOptionPane.YES_OPTION) {
            try (Connection conn = DBConnection.connect()) {
                // Delete results
                PreparedStatement p1 = conn.prepareStatement("DELETE FROM RESULTS WHERE T_ID = ?");
                p1.setInt(1, tId);
                p1.executeUpdate();

                // Delete participation
                PreparedStatement p2 = conn.prepareStatement("DELETE FROM PARTICIPATION WHERE T_ID = ?");
                p2.setInt(1, tId);
                p2.executeUpdate();

                // Delete tournament
                PreparedStatement p3 = conn.prepareStatement("DELETE FROM TOURNAMENTS WHERE T_ID = ?");
                p3.setInt(1, tId);
                p3.executeUpdate();

                JOptionPane.showMessageDialog(this, "Tournament removed!");
                loadTournaments();
                loadStatistics();
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Error: " + e.getMessage());
            }
        }
    }

    private void removeResult() {
        int row = tblResults.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Please select a result to remove");
            return;
        }

        String tName = (String) tblResults.getValueAt(row, 0);

        int resp = JOptionPane.showConfirmDialog(this, "Remove result for " + tName + "?", "Confirm",
                JOptionPane.YES_NO_OPTION);
        if (resp == JOptionPane.YES_OPTION) {
            try (Connection conn = DBConnection.connect()) {
                String sql = "DELETE FROM RESULTS WHERE T_ID = (SELECT T_ID FROM TOURNAMENTS WHERE NAME = ?)";
                PreparedStatement pst = conn.prepareStatement(sql);
                pst.setString(1, tName);
                pst.executeUpdate();

                JOptionPane.showMessageDialog(this, "Result removed!");
                loadResults();
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Error: " + e.getMessage());
            }
        }
    }

    private void removeUser() {

        int row = tblUsers.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Please select a user to remove");
            return;
        }

        int targetId = (int) tblUsers.getValueAt(row, 0);
        String targetName = (String) tblUsers.getValueAt(row, 1);

        if (targetId == this.userId) {
            JOptionPane.showMessageDialog(this, "You cannot remove yourself!");
            return;
        }

        int resp = JOptionPane.showConfirmDialog(this, "Remove user " + targetName + "?", "Confirm",
                JOptionPane.YES_NO_OPTION);
        if (resp == JOptionPane.YES_OPTION) {
            try (Connection conn = DBConnection.connect()) {
                // Delete participation
                PreparedStatement p1 = conn.prepareStatement("DELETE FROM PARTICIPATION WHERE USER_ID = ?");
                p1.setInt(1, targetId);
                p1.executeUpdate();

                // Delete results
                PreparedStatement p2 = conn.prepareStatement("DELETE FROM RESULTS WHERE WINNER_ID = ?");
                p2.setInt(1, targetId);
                p2.executeUpdate();

                // Delete user
                PreparedStatement p3 = conn.prepareStatement("DELETE FROM USERS WHERE USER_ID = ?");
                p3.setInt(1, targetId);
                p3.executeUpdate();

                JOptionPane.showMessageDialog(this, "User removed!");
                loadAllUsers();
                loadStatistics();
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Error: " + e.getMessage());
            }
        }
    }

    // <editor-fold defaultstate="collapsed" desc="Generated

    // Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        sidePanel = new javax.swing.JPanel();
        btnHome = new javax.swing.JButton();
        btnUsers = new javax.swing.JButton();
        btnTourney = new javax.swing.JButton();
        btnResults = new javax.swing.JButton();
        btnProfile = new javax.swing.JButton();
        btnLogout = new javax.swing.JButton();
        mainPanel = new javax.swing.JPanel();
        homePanel = new javax.swing.JPanel();
        statWrapper = new javax.swing.JPanel();
        cardUsers = new javax.swing.JPanel();
        jLabel1 = new javax.swing.JLabel();
        lblStatUsers = new javax.swing.JLabel();
        cardTourneys = new javax.swing.JPanel();
        jLabel2 = new javax.swing.JLabel();
        lblStatTourneys = new javax.swing.JLabel();
        cardPlayers = new javax.swing.JPanel();
        jLabel3 = new javax.swing.JLabel();
        lblStatPlayers = new javax.swing.JLabel();
        userPanel = new javax.swing.JPanel();
        jScrollPane2 = new javax.swing.JScrollPane();
        tblUsers = new javax.swing.JTable();
        tourneyPanel = new javax.swing.JPanel();
        jScrollPane3 = new javax.swing.JScrollPane();
        tblTourneys = new javax.swing.JTable();
        btnAddTourney = new javax.swing.JButton();
        resultPanel = new javax.swing.JPanel();
        jScrollPane1 = new javax.swing.JScrollPane();
        tblResults = new javax.swing.JTable();
        btnPostResult = new javax.swing.JButton();
        btnRemoveResult = new javax.swing.JButton();
        btnRemoveUser = new javax.swing.JButton();
        btnRemoveTourney = new javax.swing.JButton();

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

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("OGTMS - Admin Dashboard");

        sidePanel.setBackground(new java.awt.Color(44, 62, 80));

        btnHome.setText("Admin Home");
        btnHome.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnHomeActionPerformed(evt);
            }
        });

        btnUsers.setText("Manage Users");
        btnUsers.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnUsersActionPerformed(evt);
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
                                        .addComponent(btnUsers, javax.swing.GroupLayout.DEFAULT_SIZE, 168,
                                                Short.MAX_VALUE)
                                        .addComponent(btnTourney, javax.swing.GroupLayout.DEFAULT_SIZE,
                                                javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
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
                                .addComponent(btnUsers, javax.swing.GroupLayout.PREFERRED_SIZE, 35,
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
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 128,
                                        Short.MAX_VALUE)
                                .addComponent(btnLogout, javax.swing.GroupLayout.PREFERRED_SIZE, 35,
                                        javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addContainerGap()));

        mainPanel.setBackground(new java.awt.Color(236, 240, 241));
        mainPanel.setLayout(new java.awt.CardLayout());

        homePanel.setBackground(new java.awt.Color(255, 255, 255));
        homePanel.setLayout(new java.awt.BorderLayout());

        statWrapper.setBackground(new java.awt.Color(255, 255, 255));
        statWrapper.setPreferredSize(new java.awt.Dimension(800, 120));
        statWrapper.setLayout(new java.awt.GridLayout(1, 3, 20, 20));

        cardUsers.setBackground(new java.awt.Color(82, 152, 219));
        cardUsers.setLayout(new java.awt.BorderLayout());

        jLabel1.setForeground(new java.awt.Color(255, 255, 255));
        jLabel1.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel1.setText("Total Users");
        cardUsers.add(jLabel1, java.awt.BorderLayout.PAGE_START);

        lblStatUsers.setFont(new java.awt.Font("Segoe UI", 1, 36)); // NOI18N
        lblStatUsers.setForeground(new java.awt.Color(255, 255, 255));
        lblStatUsers.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        lblStatUsers.setText("0");
        cardUsers.add(lblStatUsers, java.awt.BorderLayout.CENTER);

        statWrapper.add(cardUsers);

        cardTourneys.setBackground(new java.awt.Color(70, 204, 179));
        cardTourneys.setLayout(new java.awt.BorderLayout());

        jLabel2.setForeground(new java.awt.Color(255, 255, 255));
        jLabel2.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel2.setText("Tournaments");
        cardTourneys.add(jLabel2, java.awt.BorderLayout.PAGE_START);

        lblStatTourneys.setFont(new java.awt.Font("Segoe UI", 1, 36)); // NOI18N
        lblStatTourneys.setForeground(new java.awt.Color(255, 255, 255));
        lblStatTourneys.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        lblStatTourneys.setText("0");
        cardTourneys.add(lblStatTourneys, java.awt.BorderLayout.CENTER);

        statWrapper.add(cardTourneys);

        cardPlayers.setBackground(new java.awt.Color(230, 126, 52));
        cardPlayers.setLayout(new java.awt.BorderLayout());

        jLabel3.setForeground(new java.awt.Color(255, 255, 255));
        jLabel3.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel3.setText("Joined Players");
        cardPlayers.add(jLabel3, java.awt.BorderLayout.PAGE_START);

        lblStatPlayers.setFont(new java.awt.Font("Segoe UI", 1, 36)); // NOI18N
        lblStatPlayers.setForeground(new java.awt.Color(255, 255, 255));
        lblStatPlayers.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        lblStatPlayers.setText("0");
        cardPlayers.add(lblStatPlayers, java.awt.BorderLayout.CENTER);

        statWrapper.add(cardPlayers);

        homePanel.add(statWrapper, java.awt.BorderLayout.PAGE_START);

        mainPanel.add(homePanel, "home");

        userPanel.setLayout(new java.awt.BorderLayout());

        tblUsers.setModel(new javax.swing.table.DefaultTableModel(
                new Object[][] {},
                new String[] { "ID", "Username", "Email", "Role" }));
        jScrollPane2.setViewportView(tblUsers);

        userPanel.add(jScrollPane2, java.awt.BorderLayout.CENTER);

        btnRemoveUser.setText("Remove User");
        btnRemoveUser.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRemoveUserActionPerformed(evt);
            }
        });
        userPanel.add(btnRemoveUser, java.awt.BorderLayout.PAGE_END);

        mainPanel.add(userPanel, "users");

        tourneyPanel.setLayout(new java.awt.BorderLayout());

        tblTourneys.setModel(new javax.swing.table.DefaultTableModel(
                new Object[][] {},
                new String[] { "ID", "Name", "Game" }));
        jScrollPane3.setViewportView(tblTourneys);

        tourneyPanel.add(jScrollPane3, java.awt.BorderLayout.CENTER);

        JPanel pnlTourneyBtns = new JPanel();
        btnAddTourney.setText("+ Add Tournament");
        btnAddTourney.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAddTourneyActionPerformed(evt);
            }
        });
        pnlTourneyBtns.add(btnAddTourney);

        btnRemoveTourney.setText("Remove Tournament");
        btnRemoveTourney.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRemoveTourneyActionPerformed(evt);
            }
        });
        pnlTourneyBtns.add(btnRemoveTourney);

        tourneyPanel.add(pnlTourneyBtns, java.awt.BorderLayout.PAGE_END);

        mainPanel.add(tourneyPanel, "tourney");

        resultPanel.setLayout(new java.awt.BorderLayout());

        tblResults.setModel(new javax.swing.table.DefaultTableModel(
                new Object[][] {},
                new String[] { "Tournament", "Winner", "Score" }));
        jScrollPane1.setViewportView(tblResults);

        resultPanel.add(jScrollPane1, java.awt.BorderLayout.CENTER);

        JPanel pnlResultBtns = new JPanel();
        btnPostResult.setText("+ Post Result");
        btnPostResult.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnPostResultActionPerformed(evt);
            }
        });
        pnlResultBtns.add(btnPostResult);

        btnRemoveResult.setText("Remove Result");
        btnRemoveResult.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRemoveResultActionPerformed(evt);
            }
        });
        pnlResultBtns.add(btnRemoveResult);

        resultPanel.add(pnlResultBtns, java.awt.BorderLayout.PAGE_END);

        mainPanel.add(resultPanel, "results");

        profilePanel.setBackground(new java.awt.Color(255, 255, 255));

        lblProfTitle.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        lblProfTitle.setText("Admin Profile");

        lblProfId.setText("Admin ID:");
        lblProfIdVal.setFont(new java.awt.Font("Segoe UI", 1, 12));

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

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
                layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(layout.createSequentialGroup()
                                .addComponent(sidePanel, javax.swing.GroupLayout.PREFERRED_SIZE,
                                        javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(0, 0, 0)
                                .addComponent(mainPanel, javax.swing.GroupLayout.DEFAULT_SIZE, 719, Short.MAX_VALUE)));
        layout.setVerticalGroup(
                layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(sidePanel, javax.swing.GroupLayout.DEFAULT_SIZE,
                                javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(mainPanel, javax.swing.GroupLayout.DEFAULT_SIZE,
                                javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE));

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void btnHomeActionPerformed(java.awt.event.ActionEvent evt) {// GEN-FIRST:event_btnHomeActionPerformed
        loadStatistics();
        ((CardLayout) mainPanel.getLayout()).show(mainPanel, "home");
    }// GEN-LAST:event_btnHomeActionPerformed

    private void btnUsersActionPerformed(java.awt.event.ActionEvent evt) {// GEN-FIRST:event_btnUsersActionPerformed
        loadAllUsers();
        ((CardLayout) mainPanel.getLayout()).show(mainPanel, "users");
    }// GEN-LAST:event_btnUsersActionPerformed

    private void btnTourneyActionPerformed(java.awt.event.ActionEvent evt) {// GEN-FIRST:event_btnTourneyActionPerformed
        loadTournaments();
        ((CardLayout) mainPanel.getLayout()).show(mainPanel, "tourney");
    }// GEN-LAST:event_btnTourneyActionPerformed

    private void btnResultsActionPerformed(java.awt.event.ActionEvent evt) {// GEN-FIRST:event_btnResultsActionPerformed
        loadResults();
        ((CardLayout) mainPanel.getLayout()).show(mainPanel, "results");
    }// GEN-LAST:event_btnResultsActionPerformed

    private void btnLogoutActionPerformed(java.awt.event.ActionEvent evt) {// GEN-FIRST:event_btnLogoutActionPerformed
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

    private void btnRemoveUserActionPerformed(java.awt.event.ActionEvent evt) {
        removeUser();
    }

    private void btnRemoveTourneyActionPerformed(java.awt.event.ActionEvent evt) {
        removeTournament();
    }

    private void btnRemoveResultActionPerformed(java.awt.event.ActionEvent evt) {
        removeResult();
    }

    private void btnAddTourneyActionPerformed(java.awt.event.ActionEvent evt) {// GEN-FIRST:event_btnAddTourneyActionPerformed
        String name = JOptionPane.showInputDialog(this, "Tournament Name:");
        String game = JOptionPane.showInputDialog(this, "Game Name:");
        if (name != null && !name.trim().isEmpty()) {
            try (Connection conn = DBConnection.connect()) {
                String sql = "INSERT INTO TOURNAMENTS (NAME, GAME, T_DATE) VALUES (?, ?, SYSDATE)";
                PreparedStatement pst = conn.prepareStatement(sql);
                pst.setString(1, name);
                pst.setString(2, game);
                pst.executeUpdate();
                JOptionPane.showMessageDialog(this, "Tournament Added!");
                loadTournaments();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }// GEN-LAST:event_btnAddTourneyActionPerformed

    private void btnPostResultActionPerformed(java.awt.event.ActionEvent evt) {// GEN-FIRST:event_btnPostResultActionPerformed
        JComboBox<String> comboT = new JComboBox<>();
        JComboBox<String> comboU = new JComboBox<>();
        JTextField txtScore = new JTextField();

        try (Connection conn = DBConnection.connect()) {
            ResultSet rsT = conn.createStatement().executeQuery("SELECT T_ID, NAME FROM TOURNAMENTS");
            while (rsT.next())
                comboT.addItem(rsT.getInt(1) + " - " + rsT.getString(2));
            ResultSet rsU = conn.createStatement()
                    .executeQuery("SELECT USER_ID, USERNAME FROM USERS WHERE UPPER(ROLE)='PLAYER'");
            while (rsU.next())
                comboU.addItem(rsU.getInt(1) + " - " + rsU.getString(2));
        } catch (Exception e) {
            e.printStackTrace();
        }

        JPanel panel = new JPanel(new GridLayout(3, 2, 10, 10));
        panel.add(new JLabel("Select Tournament:"));
        panel.add(comboT);
        panel.add(new JLabel("Select Winner:"));
        panel.add(comboU);
        panel.add(new JLabel("Score:"));
        panel.add(txtScore);

        if (JOptionPane.showConfirmDialog(this, panel, "Post Result",
                JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            String selT = (String) comboT.getSelectedItem();
            String selU = (String) comboU.getSelectedItem();
            if (selT != null && selU != null) {
                try (Connection conn = DBConnection.connect()) {
                    int tId = Integer.parseInt(selT.split(" - ")[0]);
                    int wId = Integer.parseInt(selU.split(" - ")[0]);
                    String sql = "INSERT INTO RESULTS (T_ID, WINNER_ID, SCORE) VALUES (?, ?, ?)";
                    PreparedStatement pst = conn.prepareStatement(sql);
                    pst.setInt(1, tId);
                    pst.setInt(2, wId);
                    pst.setString(3, txtScore.getText());
                    pst.executeUpdate();
                    JOptionPane.showMessageDialog(this, "Result Posted!");
                    loadResults();
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(this, "Error: " + e.getMessage());
                }
            }
        }
    }// GEN-LAST:event_btnPostResultActionPerformed

    public static void main(String args[]) {
        java.awt.EventQueue.invokeLater(() -> new AdminDashboard().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnAddTourney;
    private javax.swing.JButton btnHome;
    private javax.swing.JButton btnLogout;
    private javax.swing.JButton btnPostResult;
    private javax.swing.JButton btnProfile;
    private javax.swing.JButton btnRemoveResult;
    private javax.swing.JButton btnRemoveTourney;
    private javax.swing.JButton btnRemoveUser;
    private javax.swing.JButton btnResults;
    private javax.swing.JButton btnTourney;

    private javax.swing.JButton btnUpdateProfile;
    private javax.swing.JButton btnUsers;
    private javax.swing.JPanel cardPlayers;
    private javax.swing.JPanel cardTourneys;

    private javax.swing.JPanel cardUsers;
    private javax.swing.JPanel homePanel;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JScrollPane jScrollPane3;
    private javax.swing.JLabel lblProfEmail;
    private javax.swing.JLabel lblProfId;
    private javax.swing.JLabel lblProfIdVal;
    private javax.swing.JLabel lblProfPass;
    private javax.swing.JLabel lblProfTitle;
    private javax.swing.JLabel lblProfUser;
    private javax.swing.JLabel lblStatPlayers;
    private javax.swing.JLabel lblStatTourneys;
    private javax.swing.JLabel lblStatUsers;
    private javax.swing.JPanel mainPanel;
    private javax.swing.JPanel profilePanel;
    private javax.swing.JPanel resultPanel;
    private javax.swing.JPanel sidePanel;
    private javax.swing.JPanel statWrapper;
    private javax.swing.JTable tblResults;
    private javax.swing.JTable tblTourneys;
    private javax.swing.JTable tblUsers;
    private javax.swing.JPanel tourneyPanel;
    private javax.swing.JTextField txtProfileEmail;
    private javax.swing.JPasswordField txtProfilePass;
    private javax.swing.JTextField txtProfileUser;
    private javax.swing.JPanel userPanel;
    // End of variables declaration//GEN-END:variables
}
