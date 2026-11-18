/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : GamePanel.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Class panel untuk menampilkan dan menggambar peta
             permainan pada layar
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package view;

import presenter.TiledMap;  // Class pembaca & penggambar peta, wajib import karena beda package

import javax.swing.*;   // Komponen Swing (JPanel) untuk panel permainan
import java.awt.*;      // Kelas grafis AWT (Graphics, Graphics2D, Color, Dimension)

public class GamePanel extends JPanel {
    private TiledMap tiledMap;  // Peta permainan yang akan digambar

    /**
     * Constructor : memuat peta Tiled dan mengatur ukuran panel
     * sesuai ukuran peta.
     */
    public GamePanel(TiledMap tiledMap) {
        this.tiledMap = tiledMap;
    }

    /**
     * Method yang dipanggil otomatis saat panel digambar ulang.
     *
     * @param g objek grafis dari sistem
     */
    @Override
    protected void paintComponent(Graphics g) {
        // Membersihkan panel terlebih dahulu (standar Swing)
        super.paintComponent(g);

        // Menggambar seluruh isi peta ke panel
        Graphics2D g2d = (Graphics2D) g;
        tiledMap.draw(g2d);
    }
}
