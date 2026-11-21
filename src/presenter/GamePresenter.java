/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : GamePresenter.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Class presenter untuk mengatur logika permainan, siklus animasi
             sprite peta (efek air & pohon), dan koordinasi tampilan ke view.
             Presenter bergantung pada interface GameView, bukan GamePanel.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import java.awt.Graphics2D;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

public class GamePresenter {
    private static final long ANIM_PERIOD_MS = 100;   // Periode animasi (~10 FPS)

    private GameView view;            // View (interface) yang dikendalikan presenter
    private TiledMap model;           // Model peta dan kumpulan sprite
    private ScheduledExecutorService animScheduler;   // Penjadwal siklus animasi
    private ScheduledFuture<?> animTask;              // Tugas animasi yang sedang berjalan

    /**
     * Constructor : menghubungkan presenter dengan view dan map model,
     * serta memulai timer animasi peta.
     *
     * @param view  view halaman permainan (implementasi GameView)
     * @param model objek peta permainan TiledMap
     */
    public GamePresenter(GameView view, TiledMap model) {
        this.view = view;
        this.model = model;

        // Pasangkan presenter ke view dan terapkan kursor permainan
        if (view != null) {
            view.setPresenter(this);
            view.changeCursor(GameView.JenisCursor.NORMAL);
        }

        // Inisialisasi dan jalankan timer animasi
        initAnimation();
    }

    /**
     * Menyiapkan penjadwal animasi untuk memutakhirkan frame sprite
     * busa air dan pohon secara berkala.
     */
    private void initAnimation() {
        // Thread daemon agar tidak menahan aplikasi saat ditutup
        animScheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "game-animation");
            thread.setDaemon(true);
            return thread;
        });

        startAnimation();
    }

    /**
     * Satu siklus animasi : perbarui model lalu minta view menggambar ulang.
     */
    private void tick() {
        if (model != null) {
            model.updateAnimation();
        }
        if (view != null) {
            view.refresh();
        }
    }

    /**
     * Memulai timer animasi jika belum berjalan.
     */
    public void startAnimation() {
        if (animScheduler == null || (animTask != null && !animTask.isDone())) {
            return;
        }

        animTask = animScheduler.scheduleAtFixedRate(
            this::tick, 0, ANIM_PERIOD_MS, TimeUnit.MILLISECONDS
        );
    }

    /**
     * Menghentikan timer animasi (misalnya saat jeda atau keluar permainan).
     */
    public void stopAnimation() {
        if (animTask != null) {
            animTask.cancel(false);
            animTask = null;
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

    // Getter view yang dikendalikan presenter
    public GameView getView() {
        return view;
    }

    // Setter view
    public void setView(GameView view) {
        this.view = view;
    }
}
