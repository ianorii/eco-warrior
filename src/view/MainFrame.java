/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : MainFrame.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Class frame utama aplikasi dengan navigasi halaman
             menggunakan CardLayout
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package view;

import java.awt.CardLayout;    // Layout untuk menumpuk beberapa halaman dan menampilkan satu per satu
import java.awt.Dimension;     // Menentukan ukuran area konten
import javax.swing.JFrame;     // Jendela utama aplikasi
import javax.swing.JPanel;     // Panel penampung semua halaman

public class MainFrame extends JFrame {
    private CardLayout cardLayout;  // Pengatur perpindahan halaman
    private JPanel container;       // Panel yang menampung seluruh halaman

    /**
     * Constructor : mengatur judul, ukuran, dan layout frame utama.
     *
     * @param title  judul jendela
     * @param width  lebar jendela
     * @param height tinggi jendela
     */
    public MainFrame(String title, int width, int height) {
        setTitle(title);                                        // Menetapkan judul jendela
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);         // Program berhenti saat jendela ditutup

        // Menyiapkan container dengan CardLayout sebagai content pane
        cardLayout = new CardLayout();
        container = new JPanel(cardLayout);

        // Ukuran dari config adalah ukuran AREA KONTEN (peta), bukan ukuran luar jendela.
        // Jadi ukuran ini dipasang pada container, bukan pada frame.
        container.setPreferredSize(new Dimension(width, height));
        setContentPane(container);

        // pack() menghitung ukuran luar jendela = area konten + title bar + border,
        // sehingga gambar peta 1024x768 tidak terpotong saat pertama kali dibuka.
        pack();
        setLocationRelativeTo(null);                            // Menempatkan jendela di tengah layar
    }

    /**
     * Memasukan halaman (JPanel) ke dalam frame.
     *
     * @param page halaman yang akan ditambahkan
     * @param name nama unik halaman untuk keperluan navigasi
     */
    public void addPage(JPanel page, String name) {
        container.add(page, name);
    }

    /**
     * Berpindah/menampilkan halaman tertentu.
     *
     * @param name nama halaman yang ingin ditampilkan
     */
    public void showPage(String name) {
        cardLayout.show(container, name);
    }
}
