/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : SettingPanel.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Class panel untuk menampilkan halaman pengaturan (setting)
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package view;

import java.awt.BorderLayout;   // Layout utama : atas, tengah, bawah
import java.awt.Component;      // Untuk mengatur alignment komponen

import javax.swing.BorderFactory;   // Membuat border/jarak kosong pada panel
import javax.swing.BoxLayout;       // Layout yang menata komponen secara vertikal
import javax.swing.JLabel;          // Label judul halaman
import javax.swing.JPanel;          // Panel penampung komponen

import presenter.SettingPresenter;  // Presenter yang menangani logika halaman pengaturan

public class SettingPanel extends JPanel {
    private JLabel titleLabel;              // Judul halaman pengaturan

    private SettingPresenter presenter;     // Presenter sebagai pengatur logika

    /**
     * Constructor : menyiapkan komponen tampilan halaman pengaturan.
     */
    public SettingPanel() {
        initComponents();
    }

    /**
     * Setter presenter agar view dapat memanggil logika pada presenter.
     *
     * @param presenter presenter halaman pengaturan
     */
    public void setPresenter(SettingPresenter presenter) {
        this.presenter = presenter;
    }

    /**
     * Inisialisasi dan penataan komponen tampilan (UI).
     */
    private void initComponents() {
        // Panel utama : konten di tengah, jarak antar bagian 10 px
        setLayout(new BorderLayout(0, 10));
        setBorder(BorderFactory.createEmptyBorder(20, 40, 20, 40));

        JPanel topPanel = new JPanel();
        topPanel.setLayout(new BoxLayout(topPanel, BoxLayout.Y_AXIS));

        // Label header halaman
        titleLabel = new JLabel("Eco Warrior");
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        topPanel.add(titleLabel);

        add(topPanel, BorderLayout.NORTH);
    }
}
