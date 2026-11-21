/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : GamePresenter.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Class presenter untuk mengatur logika permainan, pergerakan &
             animasi karakter, siklus animasi sprite peta (efek air & pohon),
             serta koordinasi tampilan ke view.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import model.Character;
import model.TiledMap;

import java.awt.event.KeyEvent;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

public class GamePresenter {
    private static final int ANIM_FPS = 10;                            // Animasi berjalan 10 FPS
    private static final long ANIM_PERIOD_MS = 1000 / ANIM_FPS;        // Periode per tick (100 ms)
    private static final int MOVE_SPEED = 8;                           // Kecepatan langkah karakter (pixel per tick)

    private GameView view;                            // View yang dikendalikan presenter
    private TiledMap model;                           // Model peta dan kumpulan sprite lingkungan
    private Character character;                      // Model karakter pemain
    private ScheduledExecutorService animScheduler;   // Penjadwal siklus animasi
    private ScheduledFuture<?> animTask;              // Tugas animasi yang sedang berjalan

    // State tombol kontrol yang sedang aktif ditekan
    private boolean keyUp = false;
    private boolean keyDown = false;
    private boolean keyLeft = false;
    private boolean keyRight = false;
    private boolean keyAttack = false;

    // Arah hadap horizontal karakter (true = menghadap ke kiri)
    private boolean facingLeft = false;

    /**
     * Constructor : menghubungkan presenter dengan view dan map model,
     * membuat karakter pada posisi default daratan, serta memulai timer animasi.
     *
     * @param view  view halaman permainan
     * @param model objek peta permainan TiledMap
     */
    public GamePresenter(GameView view, TiledMap model) {
        this(view, model, new Character(320, 260));
    }

    /**
     * Constructor dengan karakter kustom.
     *
     * @param view      view halaman permainan
     * @param model     objek peta permainan TiledMap
     * @param character objek model karakter
     */
    public GamePresenter(GameView view, TiledMap model, Character character) {
        this.view = view;
        this.model = model;
        this.character = (character != null) ? character : new Character(320, 260);

        // Pasangkan presenter ke view
        if (view != null) {
            view.setPresenter(this);
        }

        // Inisialisasi dan jalankan timer animasi
        initAnimation();
    }

    /**
     * Menyiapkan penjadwal animasi untuk memutakhirkan frame sprite
     * busa air, pohon, pergerakan, dan animasi karakter secara berkala.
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
     * Satu siklus animasi : perbarui pergerakan, model peta, dan karakter lalu minta view menggambar ulang.
     */
    private void tick() {
        if (model != null) {
            model.updateAnimation();
        }
        if (character != null) {
            updateMovement();
            character.update((int) ANIM_PERIOD_MS);
        }
        if (view != null) {
            view.refresh();
        }
    }

    /**
     * Memperbarui posisi koordinat dan animasi karakter berdasarkan tombol aktif.
     */
    private void updateMovement() {
        if (character == null) return;

        // Aksi serangan
        if (keyAttack) {
            character.setAnimation(facingLeft ? Character.Animation.ATTACK_LEFT : Character.Animation.ATTACK);
            return;
        }

        // Perbarui arah hadap saat tombol horizontal ditekan
        if (keyLeft && !keyRight) {
            facingLeft = true;
        } else if (keyRight && !keyLeft) {
            facingLeft = false;
        }

        int dx = 0;
        int dy = 0;
        if (keyUp) dy -= MOVE_SPEED;
        if (keyDown) dy += MOVE_SPEED;
        if (keyLeft) dx -= MOVE_SPEED;
        if (keyRight) dx += MOVE_SPEED;

        if (dx != 0 || dy != 0) {
            int newX = character.getX() + dx;
            int newY = character.getY() + dy;

            // Batasi agar karakter tidak keluar dari batas layar
            int maxW = (model != null) ? model.getScreenWidth() - 96 : 1024 - 96;
            int maxH = (model != null) ? model.getScreenHeight() - 96 : 768 - 96;
            newX = Math.max(0, Math.min(maxW, newX));
            newY = Math.max(0, Math.min(maxH, newY));

            character.setX(newX);
            character.setY(newY);

            character.setAnimation(facingLeft ? Character.Animation.RUN_LEFT : Character.Animation.RUN);
        } else {
            // Kembali ke animasi idle sesuai arah hadap karakter
            Character.Animation targetIdle = facingLeft ? Character.Animation.IDLE_LEFT : Character.Animation.IDLE;
            if (character.getAnimation() != targetIdle) {
                character.setAnimation(targetIdle);
            }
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
     * Menangani input tombol ditekan dari view.
     *
     * @param keyCode kode tombol keyboard (KeyEvent.VK_*)
     */
    public void handleKeyPressed(int keyCode) {
        switch (keyCode) {
            case KeyEvent.VK_W:
            case KeyEvent.VK_UP:
                keyUp = true;
                break;
            case KeyEvent.VK_S:
            case KeyEvent.VK_DOWN:
                keyDown = true;
                break;
            case KeyEvent.VK_A:
            case KeyEvent.VK_LEFT:
                keyLeft = true;
                facingLeft = true;
                break;
            case KeyEvent.VK_D:
            case KeyEvent.VK_RIGHT:
                keyRight = true;
                facingLeft = false;
                break;
            case KeyEvent.VK_SPACE:
            case KeyEvent.VK_J:
                keyAttack = true;
                break;
            default:
                break;
        }
    }

    /**
     * Menangani input tombol dilepas dari view.
     *
     * @param keyCode kode tombol keyboard
     */
    public void handleKeyReleased(int keyCode) {
        switch (keyCode) {
            case KeyEvent.VK_W:
            case KeyEvent.VK_UP:
                keyUp = false;
                break;
            case KeyEvent.VK_S:
            case KeyEvent.VK_DOWN:
                keyDown = false;
                break;
            case KeyEvent.VK_A:
            case KeyEvent.VK_LEFT:
                keyLeft = false;
                break;
            case KeyEvent.VK_D:
            case KeyEvent.VK_RIGHT:
                keyRight = false;
                break;
            case KeyEvent.VK_SPACE:
            case KeyEvent.VK_J:
                keyAttack = false;
                break;
            default:
                break;
        }

        // Jika semua tombol dilepas, kembalikan animasi ke IDLE sesuai arah hadap
        if (!keyUp && !keyDown && !keyLeft && !keyRight && !keyAttack && character != null) {
            character.setAnimation(facingLeft ? Character.Animation.IDLE_LEFT : Character.Animation.IDLE);
            if (view != null) {
                view.refresh();
            }
        }
    }

    /**
     * Memindahkan posisi karakter sejauh pergeseran tertentu.
     *
     * @param dx pergeseran horizontal dalam piksel
     * @param dy pergeseran vertikal dalam piksel
     */
    public void moveCharacter(int dx, int dy) {
        if (character != null) {
            character.move(dx, dy);
            if (view != null) {
                view.refresh();
            }
        }
    }

    /**
     * Mengatur jenis animasi karakter aktif.
     *
     * @param animation jenis animasi baru
     */
    public void setCharacterAnimation(Character.Animation animation) {
        if (character != null) {
            character.setAnimation(animation);
            if (view != null) {
                view.refresh();
            }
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

    // Getter model karakter yang dikelola presenter
    public Character getCharacter() {
        return character;
    }

    // Setter model karakter
    public void setCharacter(Character character) {
        this.character = character;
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
