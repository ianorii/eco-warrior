package view;

import java.awt.BorderLayout;
import java.awt.Component;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

import presenter.SettingPresenter;

public class SettingPanel extends JPanel {
    private JLabel titleLabel;

    private SettingPresenter presenter;

    // Constructor
    public SettingPanel() {
        initComponents();
    }

    // Setter presenter
    public void setPresenter(SettingPresenter presenter) {
        this.presenter = presenter;
    }

    // Inisialisasi dan penataan komponen tampilan (UI)
    private void initComponents() {
        // Panel utama
        setLayout(new BorderLayout(0, 10));
        setBorder(BorderFactory.createEmptyBorder(20, 40, 20, 40));

        // Bagian atas
        JPanel topPanel = new JPanel();
        topPanel.setLayout(new BoxLayout(topPanel, BoxLayout.Y_AXIS));

        // label header tabel
        titleLabel = new JLabel("Eco Warrior");
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        topPanel.add(titleLabel);

        add(topPanel, BorderLayout.NORTH);
    }
}
