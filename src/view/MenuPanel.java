package view;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

import model.Tachievement;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.List;

import presenter.MenuPresenter;

public class MenuPanel extends JPanel {
    private JLabel titleLabel;
    private JTextField usernameField;
    private JTable achievementTable;
    private JButton playButton;
    private JButton settingButton;
    private JButton exitButton;

    private MenuPresenter presenter;

    // Constructor
    public MenuPanel() {
        initComponent();
        initListener();
    }

    // Setter presenter
    public void setPresenter(MenuPresenter presenter) {
        this.presenter = presenter;
    }

    // Method menampilkan table
    public void setTable(Object[] cols, List<Tachievement> list) {
        // Membuat object tabel berdasarkan cols
        DefaultTableModel table = new DefaultTableModel(null, cols);

        // Memasukan data dari list ke dalam tabel
        for (Tachievement t : list) {
            Object[] row = new Object[4];
            row[0] = t.getUsername();
            row[1] = t.getDestroyer();
            row[2] = t.getFire();
            row[3] = t.getAchievement();

            table.addRow(row);
        }

        // Membuat tabel
        achievementTable.setModel(table);
    }

    // Ininstansiasi komponen UI
    private void initComponent() {
        // Panel utama
        setLayout(new BorderLayout(0, 10));
        setBorder(BorderFactory.createEmptyBorder(20, 40, 20, 40));

        // Bagian Atas
        JPanel topPanel = new JPanel();
        topPanel.setLayout(new BoxLayout(topPanel, BoxLayout.Y_AXIS));

        // Label heaader tabel
        titleLabel = new JLabel("Eco Warrior");
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        topPanel.add(titleLabel);

        // Panel input username
        JPanel panel1 = new JPanel(new BorderLayout(10, 0));
        JLabel label1 = new JLabel("Username");
        panel1.setBorder(BorderFactory.createEmptyBorder(0,40, 0, 0));
        
        usernameField = new JTextField();
        usernameField.setPreferredSize(new Dimension(0, 24));
        panel1.add(label1, BorderLayout.WEST);
        panel1.add(usernameField, BorderLayout.CENTER);
        topPanel.add(panel1);

        // Masukan top panel ke panel utama
        topPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        add(topPanel, BorderLayout.NORTH);

        // Panel tabel dan scroll tabel
        JScrollPane scrollPane1 = new JScrollPane();
        achievementTable = new JTable();
        scrollPane1.setViewportView(achievementTable);
        add(scrollPane1, BorderLayout.CENTER);

        // Panel bawah untuk button
        JPanel bottomPanel = new JPanel();
        bottomPanel.setLayout(new BoxLayout(bottomPanel, BoxLayout.Y_AXIS));

        // Button di panel paling bawah
        JPanel panel2 = new JPanel(new GridLayout(1, 3, 10, 0));
        playButton = new JButton("Play");
        settingButton = new JButton("Setting");
        exitButton = new JButton("Exit");
        panel2.add(playButton);
        panel2.add(settingButton);
        panel2.add(exitButton);
        bottomPanel.add(panel2);

        add(bottomPanel, BorderLayout.SOUTH);
    }

    // Listener untuk setiap button
    private void initListener() {
        // Listener ketika play di-klik
        playButton.addActionListener(e -> {
            presenter.onPlayClicked(usernameField.getText().trim());
        });

        // Listener ketika setting di-klik
        settingButton.addActionListener(e -> {
            presenter.onSettingClicked();
        });

        // Listener ketika exit di-klik
        exitButton.addActionListener(e -> {
            presenter.onExitClicked();
        });
    }
}