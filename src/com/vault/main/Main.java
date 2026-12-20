package com.vault.main;

import com.vault.service.VaultService;
import com.vault.ui.VaultGUI;
import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new VaultGUI(new VaultService()).setVisible(true));
    }
}