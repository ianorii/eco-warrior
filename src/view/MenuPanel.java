/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : MenuPanel.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Class panel untuk menampilkan halaman menu utama beserta
             tabel achievement dan tombol navigasi
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package view;

import javax.swing.BorderFactory;           // Membuat border/jarak kosong pada panel
import javax.swing.Box;                     // Membuat ruang kosong antar komponen
import javax.swing.BoxLayout;               // Layout yang menata komponen secara vertikal/horizontal
import javax.swing.JButton;                 // Tombol Play, Setting, dan Exit
import javax.swing.JLabel;                  // Label judul halaman
import javax.swing.JPanel;                  // Panel penampung komponen
import javax.swing.JScrollPane;             // Scroll untuk tabel achievement
import javax.swing.JTable;                  // Tabel daftar achievement
import javax.swing.JTextField;              // Input username pemain
import javax.swing.table.DefaultTableModel; // Model tabel sederhana berbasis baris & kolom

import model.Tachievement;  // Model data achievement yang ditampilkan pada tabel

import java.awt.BorderLayout;       // Layout utama : atas, tengah, bawah
import java.awt.Component;          // Untuk mengatur alignment komponen
import java.awt.Dimension;          // Menentukan ukuran komponen
import java.awt.GridLayout;         // Layout baris tombol (3 kolom)
import java.awt.event.MouseAdapter; // Listener klik tabel
import java.awt.event.MouseEvent;   // Listener klik tabel
import java.util.List;              // Menampung data achievement dari presenter

import presenter.MenuContract;  // Kontrak MVP untuk komunikasi MenuPanel <-> MenuPresenter

public class MenuPanel extends JPanel implements MenuContract.View {
    private JLabel titleLabel;                  // Judul "Eco Warrior"
    private JTextField usernameField;           // Input username
    private JTable achievementTable;            // Tabel achievement
    private JButton playButton;                 // Tombol mulai bermain
    private JButton settingButton;              // Tombol membuka pengaturan
    private JButton exitButton;                 // Tombol keluar aplikasi

    private MenuContract.Presenter presenter;   // Kontrak presenter sebagai pengatur logika

    /**
     * Constructor : menyiapkan komponen dan listener pada halaman menu.
     */
    public MenuPanel() {
        initComponent();
        initListener();
    }

    public JTextField getUsernameField() {
        return usernameField;
    }

    /**
     * Mengisi teks pada kolom input username melalui kontrak View.
     *
     * @param username teks username yang akan ditampilkan
     */
    @Override
    public void setUsernameText(String username) {
        usernameField.setText(username);
    }

    /**
     * Setter presenter agar view dapat memanggil logika pada presenter.
     *
     * @param presenter kontrak presenter halaman menu
     */
    @Override
    public void setPresenter(MenuContract.Presenter presenter) {
        this.presenter = presenter;
    }

    /** 
     * Method menampilkan table.
     *
     * @param cols nama-nama kolom tabel
     * @param list data achievement yang akan ditampilkan
     */
    @Override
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

    /**
     * Ininstansiasi komponen UI dan menata layout halaman menu.
     */
    private void initComponent() {
        // Panel utama : konten di tengah, jarak antar bagian 10 px
        setLayout(new BorderLayout(0, 10));
        setBorder(BorderFactory.createEmptyBorder(20, 40, 20, 40));

        JPanel topPanel = new JPanel();
        topPanel.setLayout(new BoxLayout(topPanel, BoxLayout.Y_AXIS));

        // Label header tabel
        titleLabel = new JLabel("Eco Warrior");
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        topPanel.add(titleLabel);

        // Panel input username (label di kiri, text field di tengah)
        JPanel panel1 = new JPanel(new BorderLayout(10, 0));
        JLabel label1 = new JLabel("Username");
        panel1.setBorder(BorderFactory.createEmptyBorder(0, 40, 0, 40));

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

        JPanel bottomPanel = new JPanel();
        bottomPanel.setLayout(new BoxLayout(bottomPanel, BoxLayout.Y_AXIS));

        // Button di panel paling bawah, dibagi rata menjadi 3 kolom
        JPanel panel2 = new JPanel(new GridLayout(1, 3, 10, 0));
        playButton    = new JButton("Play");
        settingButton = new JButton("Setting");
        exitButton    = new JButton("Exit");
        panel2.add(playButton);
        panel2.add(settingButton);
        panel2.add(exitButton);
        bottomPanel.add(panel2);

        add(bottomPanel, BorderLayout.SOUTH);
    }

    /**
     * Listener untuk setiap button pada halaman menu.
     */
    private void initListener() {
        // Listener ketika play di-klik : kirim username (spasi dirapikan) ke presenter
        playButton.addActionListener(e -> {
            presenter.onPlayClicked(usernameField.getText().trim());
        });

        // Listener ketika setting di-klik : minta presenter pindah halaman
        settingButton.addActionListener(e -> {
            presenter.onSettingClicked();
        });

        // Listener ketika exit di-klik : minta presenter menutup aplikasi
        exitButton.addActionListener(e -> {
            presenter.onExitClicked();
        });

        // Listener ketika data pada tabel di-klik
        achievementTable.addMouseListener(new MouseAdapter() {
            @Override 
            public void mouseClicked(MouseEvent e) {
                int selectedIdx = achievementTable.getSelectedRow();
                String selectedUsername = achievementTable.getModel().getValueAt(selectedIdx, 0).toString();
                presenter.onMouseClicked(selectedUsername);
            }
        });
    }
}
