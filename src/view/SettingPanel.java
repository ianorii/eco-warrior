package view;

import java.awt.BorderLayout;

import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;

import model.GameConfig;
import presenter.SettingPresenter;

public class SettingPanel extends JFrame {
    private JPanel mainPanel;
    private JLabel titleLabel;

    private SettingPresenter presenter;

    // Constructor
    public SettingPanel() {
        initComponents();

        setTitle(GameConfig.get("game.title"));
        setSize(GameConfig.getInt("game.width"), GameConfig.getInt("game.height"));
        setLocationRelativeTo(null);
        setContentPane(mainPanel);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setVisible(true);
    }

    // Inisialisasi dan penataan komponen tampilan (UI)
    private void initComponents() {
        // Panel utama
        mainPanel = new JPanel(new BorderLayout(0, 10));
    }
}
