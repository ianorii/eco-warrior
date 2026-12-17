/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Island
Filename   : MainFrame.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Frame utama aplikasi dengan navigasi halaman CardLayout.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package view;

import java.awt.CardLayout;
import java.awt.Dimension;
import javax.swing.JFrame;
import javax.swing.JPanel;

import model.GameConfig;
import presenter.contract.PageNavigator;

/**
 * Frame utama aplikasi Eco Island yang mengelola perpindahan halaman
 * antarmuka (Menu, Setting, dan Game) menggunakan {@link CardLayout}.
 */
public class MainFrame extends JFrame implements PageNavigator {
    private final CardLayout cardLayout; // Pengatur tata letak kartu antarhalaman
    private final JPanel container;      // Panel kontainer utama penampung halaman

    /**
     * Constructor : menginisialisasi jendela utama, ukuran area konten dari konfigurasi,
     * serta menempatkan jendela di tengah layar.
     */
    public MainFrame() {
        setTitle(GameConfig.get("game.title"));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        cardLayout = new CardLayout();
        container = new JPanel(cardLayout);

        // Ukuran dari config adalah ukuran area konten (peta) agar tidak terpotong oleh title bar/border.
        container.setPreferredSize(new Dimension(
            GameConfig.getInt("game.width"),
            GameConfig.getInt("game.height")
        ));
        setContentPane(container);

        pack();
        setLocationRelativeTo(null);
    }

    /**
     * Mendaftarkan panel halaman baru ke dalam kontainer CardLayout.
     *
     * @param page panel halaman yang akan ditambahkan
     * @param name nama pengenal unik halaman untuk navigasi
     */
    public void addPage(JPanel page, String name) {
        container.add(page, name);
    }

    /**
     * Menampilkan halaman tertentu berdasarkan nama pengenalnya.
     *
     * @param name nama halaman yang ingin ditampilkan
     */
    @Override
    public void showPage(String name) {
        cardLayout.show(container, name);
    }
}
