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

import presenter.SettingContract;   // Kontrak MVP untuk komunikasi SettingPanel <-> SettingPresenter

/**
 * Panel halaman pengaturan (Setting) pada antarmuka aplikasi.
 * Mengimplementasikan {@link SettingContract.View} sebagai tampilan pasif
 * yang meneruskan interaksi ke presenter terkait.
 */
public class SettingPanel extends JPanel implements SettingContract.View {
    private JLabel titleLabel;                  // Judul halaman pengaturan

    private SettingContract.Presenter presenter; // Kontrak presenter sebagai pengatur logika

    /**
     * Constructor : menyiapkan komponen tampilan halaman pengaturan.
     */
    public SettingPanel() {
        initComponents();
    }

    /**
     * Setter presenter agar view dapat memanggil logika pada presenter.
     *
     * @param presenter kontrak presenter halaman pengaturan
     */
    @Override
    public void setPresenter(SettingContract.Presenter presenter) {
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
