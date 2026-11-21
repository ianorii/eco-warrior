/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : Character.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Model state karakter (posisi koordinat di layar, jenis animasi,
             frame animasi aktif, dan pergerakan). Class ini murni model data
             tanpa logika rendering grafis.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package model;

public class Character {
    public enum Animation {
        IDLE(8, 100),
        RUN(6, 100),
        ATTACK(4, 100);

        private final int totalFrames;
        private final int frameDurationMs;

        Animation(int totalFrames, int frameDurationMs) {
            this.totalFrames = totalFrames;
            this.frameDurationMs = frameDurationMs;
        }

        // Getter jumlah total frame pada animasi ini
        public int getTotalFrames() {
            return totalFrames;
        }

        // Getter durasi tiap frame dalam milidetik
        public int getFrameDurationMs() {
            return frameDurationMs;
        }
    }

    // Posisi koordinat karakter di layar (dalam piksel)
    private int x, y;

    // Animasi aktif saat ini
    private Animation animation = Animation.IDLE;

    // Indeks frame animasi aktif saat ini
    private int frameIdx = 0;

    // Akumulasi waktu untuk pergantian frame (dalam milidetik)
    private int frameTimerMs = 0;

    /**
     * Constructor default : inisialisasi karakter pada koordinat (0, 0).
     */
    public Character() {
        this(0, 0);
    }

    /**
     * Constructor dengan posisi awal.
     *
     * @param x posisi X awal di layar
     * @param y posisi Y awal di layar
     */
    public Character(int x, int y) {
        this.x = x;
        this.y = y;
    }

    /**
     * Constructor dengan posisi dan animasi awal.
     *
     * @param x         posisi X awal di layar
     * @param y         posisi Y awal di layar
     * @param animation jenis animasi awal
     */
    public Character(int x, int y, Animation animation) {
        this(x, y);
        setAnimation(animation);
    }

    /**
     * Mengganti animasi aktif dan mengulang frame dari awal.
     *
     * @param animation animasi baru (null diabaikan)
     */
    public void setAnimation(Animation animation) {
        if (animation != null && this.animation != animation) {
            this.animation = animation;
            this.frameIdx = 0;
            this.frameTimerMs = 0;
        }
    }

    /**
     * Memperbarui frame animasi karakter untuk 1 siklus tick.
     */
    public void update() {
        update(animation.getFrameDurationMs());
    }

    /**
     * Memperbarui frame animasi berdasarkan waktu yang berlalu.
     *
     * @param deltaMs waktu berlalu sejak update terakhir (ms)
     */
    public void update(int deltaMs) {
        frameTimerMs += deltaMs;
        while (frameTimerMs >= animation.getFrameDurationMs()) {
            frameTimerMs -= animation.getFrameDurationMs();
            frameIdx = (frameIdx + 1) % animation.getTotalFrames();
        }
    }

    // Getter jenis animasi aktif saat ini
    public Animation getAnimation() {
        return animation;
    }

    // Getter indeks frame animasi aktif saat ini
    public int getFrameIdx() {
        return frameIdx;
    }

    // Setter indeks frame animasi aktif (di-modulo totalFrames agar selalu dalam rentang valid)
    public void setFrameIdx(int frameIdx) {
        this.frameIdx = Math.abs(frameIdx) % animation.getTotalFrames();
    }

    // Getter jumlah total frame pada animasi aktif saat ini
    public int getTotalFrames() {
        return animation.getTotalFrames();
    }

    // Getter posisi koordinat X karakter di layar
    public int getX() {
        return x;
    }

    // Setter posisi koordinat X karakter di layar
    public void setX(int x) {
        this.x = x;
    }

    // Getter posisi koordinat Y karakter di layar
    public int getY() {
        return y;
    }

    // Setter posisi koordinat Y karakter di layar
    public void setY(int y) {
        this.y = y;
    }

    /**
     * Memindahkan posisi karakter sejauh dx dan dy.
     *
     * @param dx pergeseran horizontal dalam piksel
     * @param dy pergeseran vertikal dalam piksel
     */
    public void move(int dx, int dy) {
        x += dx;
        y += dy;
    }
}
