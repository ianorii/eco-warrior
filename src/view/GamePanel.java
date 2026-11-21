/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : GamePanel.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Class panel untuk menampilkan dan menggambar peta
             permainan pada layar (strict view, tanpa logika)
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package view;

import presenter.GamePresenter;
import presenter.TiledMap;

import javax.swing.JPanel;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;

public class GamePanel extends JPanel {
    private GamePresenter presenter;  // Presenter pengatur logika & render
    private TiledMap tiledMap;        // Referensi peta (fallback jika presenter belum diset)

    /**
     * Constructor default.
     */
    public GamePanel() {
        // Strict view: inisialisasi awal panel kosong
    }

    /**
     * Constructor dengan TiledMap: mengatur ukuran panel sesuai peta.
     *
     * @param tiledMap peta permainan yang akan ditampilkan
     */
    public GamePanel(TiledMap tiledMap) {
        this.tiledMap = tiledMap;
        if (tiledMap != null) {
            setPreferredSize(new Dimension(tiledMap.getScreenWidth(), tiledMap.getScreenHeight()));
        }
    }

    // Getter presenter pengendali permainan
    public GamePresenter getPresenter() {
        return presenter;
    }

    // Setter presenter pengendali permainan
    public void setPresenter(GamePresenter presenter) {
        this.presenter = presenter;
        if (presenter != null && presenter.getModel() != null) {
            TiledMap map = presenter.getModel();
            setPreferredSize(new Dimension(map.getScreenWidth(), map.getScreenHeight()));
        }
    }

    // Getter peta permainan TiledMap
    public TiledMap getTiledMap() {
        return tiledMap;
    }

    // Setter peta permainan TiledMap
    public void setTiledMap(TiledMap tiledMap) {
        this.tiledMap = tiledMap;
        if (tiledMap != null) {
            setPreferredSize(new Dimension(tiledMap.getScreenWidth(), tiledMap.getScreenHeight()));
        }
    }

    /**
     * Method yang dipanggil otomatis saat panel digambar ulang.
     * Strict view: hanya meneruskan perintah render ke presenter atau fallback ke map.
     *
     * @param g objek grafis dari sistem
     */
    @Override
    protected void paintComponent(Graphics g) {
        // Membersihkan panel terlebih dahulu (standar Swing)
        super.paintComponent(g);

        Graphics2D g2d = (Graphics2D) g;

        // Delegasi penggambaran sepenuhnya ke presenter
        if (presenter != null) {
            presenter.draw(g2d);
        } else if (tiledMap != null) {
            tiledMap.draw(g2d);
        }
    }
}
