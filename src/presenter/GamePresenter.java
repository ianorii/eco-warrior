/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : GamePresenter.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Class presenter untuk mengatur logika permainan, siklus animasi
             sprite peta (efek air & pohon), dan koordinasi tampilan ke view
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import view.GamePanel;

import javax.swing.Timer;
import java.awt.Graphics2D;

public class GamePresenter {
    private GamePanel view;       // View yang dikendalikan presenter ini
    private TiledMap model;       // Model peta dan kumpulan sprite
    private Timer animTimer;      // Timer siklus animasi (game loop sederhana)

    /**
     * Constructor : menghubungkan presenter dengan view dan map model,
     * serta memulai timer animasi peta.
     *
     * @param view  panel tampilan arena permainan
     * @param model objek peta permainan TiledMap
     */
    public GamePresenter(GamePanel view, TiledMap model) {
        this.view = view;
        this.model = model;

        // Pasangkan presenter ke view
        if (view != null) {
            view.setPresenter(this);
        }

        // Inisialisasi dan jalankan timer animasi (~10 FPS / 100ms)
        initAnimation();
    }

    /**
     * Menyiapkan timer animasi untuk memutakhirkan frame sprite busa air dan pohon.
     */
    private void initAnimation() {
        animTimer = new Timer(100, e -> {
            if (model != null) {
                model.updateAnimation();
            }
            if (view != null) {
                view.repaint();
            }
        });
        animTimer.start();
    }

    /**
     * Memulai timer animasi jika belum berjalan.
     */
    public void startAnimation() {
        if (animTimer != null && !animTimer.isRunning()) {
            animTimer.start();
        }
    }

    /**
     * Menghentikan timer animasi (misalnya saat jeda atau keluar permainan).
     */
    public void stopAnimation() {
        if (animTimer != null && animTimer.isRunning()) {
            animTimer.stop();
        }
    }

    /**
     * Meminta model peta untuk menggambar seluruh layer beserta sprite ke canvas.
     *
     * @param g2d objek Graphics2D dari view
     */
    public void draw(Graphics2D g2d) {
        if (model != null) {
            model.draw(g2d);
        }
    }

    // Getter model peta TiledMap yang dikelola presenter
    public TiledMap getModel() {
        return model;
    }

    // Setter model peta TiledMap
    public void setModel(TiledMap model) {
        this.model = model;
    }

    // Getter view GamePanel yang dikendalikan presenter
    public GamePanel getView() {
        return view;
    }

    // Setter view GamePanel
    public void setView(GamePanel view) {
        this.view = view;
    }
}
