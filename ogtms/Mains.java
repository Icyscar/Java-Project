/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package ogtms;

import db.DBConnection;
import ui.login;

public class Mains {

    /**
     * @param args the command line arguments
     */
    public static void main(String[] args) {
        DBConnection.connect();

        java.awt.EventQueue.invokeLater(() -> {
            new login().setVisible(true);
        });
    }

}
