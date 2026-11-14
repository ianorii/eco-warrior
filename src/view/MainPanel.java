package view;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.List;

import model.GameConfig;
import model.Tachievement;
import presenter.AchievementPresenter;

public class MainPanel extends JFrame {
    private JPanel mainPanel;
    private JLabel titleLabel;
    private JTextField usernameField;
    private JTable achievementTable;
    private JButton playButton;
    private JButton exitButton;
    private JButton settingButton;

    private AchievementPresenter presenter;

    public MainPanel() {
        initComponents();
        initListener();

        setTitle(GameConfig.get("game.title"));
        setSize(GameConfig.getInt("game.width"), GameConfig.getInt("game.height"));
        setLocationRelativeTo(null);
        setContentPane(mainPanel);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setVisible(true);
    }

    // setter presenter
    public void setPresenter(AchievementPresenter presenter) {
        this.presenter = presenter;
    }

    // method menampilkan table
    public void setTable(Object[] cols, List<Tachievement> list) {
        // membuat object tabel berdasarkan cols
        DefaultTableModel table = new DefaultTableModel(null, cols);

        // memasukan data dari list ke dalam tabel
        for (Tachievement t : list) {
            Object[] row = new Object[4];
            row[0] = t.getUsername();
            row[1] = t.getDestroyer();
            row[2] = t.getFire();
            row[3] = t.getAchievement();

            table.addRow(row);
        }

        // membuat tabel
        achievementTable.setModel(table);
    }

    private void initComponents() {
        // panel utama
        mainPanel = new JPanel(new BorderLayout(0, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 40, 20, 40));

        // Bagian Atas
        JPanel topPanel = new JPanel();
        topPanel.setLayout(new BoxLayout(topPanel, BoxLayout.Y_AXIS));

        // label heaader tabel
        titleLabel = new JLabel("Eco Warrior");
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        topPanel.add(titleLabel);

        // panel input username
        JPanel panel1 = new JPanel(new BorderLayout(10, 0));
        JLabel label1 = new JLabel("Username");
        panel1.setBorder(BorderFactory.createEmptyBorder(0,40, 0, 0));
        
        usernameField = new JTextField();
        usernameField.setPreferredSize(new Dimension(0, 24));
        panel1.add(label1, BorderLayout.WEST);
        panel1.add(usernameField, BorderLayout.CENTER);
        topPanel.add(panel1);

        // masukan top panel ke panel utama
        topPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        mainPanel.add(topPanel, BorderLayout.NORTH);

        // panel tabel dan scroll tabel
        JScrollPane scrollPane1 = new JScrollPane();
        achievementTable = new JTable();
        scrollPane1.setViewportView(achievementTable);
        mainPanel.add(scrollPane1, BorderLayout.CENTER);

        // panel bawah untuk button
        JPanel bottomPanel = new JPanel();
        bottomPanel.setLayout(new BoxLayout(bottomPanel, BoxLayout.Y_AXIS));

        // button di panel paling bawah
        JPanel panel2 = new JPanel(new GridLayout(1, 3, 10, 0));
        playButton = new JButton("Play");
        settingButton = new JButton("Setting");
        exitButton = new JButton("Exit");
        panel2.add(playButton);
        panel2.add(settingButton);
        panel2.add(exitButton);
        bottomPanel.add(panel2);

        mainPanel.add(bottomPanel, BorderLayout.SOUTH);
    }

    // mtehod untuk listener button
    public void initListener() {
        // litener play button
        playButton.addActionListener(e -> {
            presenter.onPlayClicked(usernameField.getText().trim());
        });

        // listener settings button
        settingButton.addActionListener(e -> {
            presenter.onSettingClicked();
        });

        // listener exit button
        exitButton.addActionListener(e -> {
            presenter.onExitClicked();
        });
    }

    // TODO : ketika baris pada tabel di-klik
}