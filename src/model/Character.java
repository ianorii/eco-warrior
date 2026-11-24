/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : Character.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Model data state karakter (posisi koordinat di layar, jenis animasi,
             frame animasi aktif, dan pergerakan)
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package model;

public class Character {
    public enum Animation {
        IDLE(8, 100, false),
        IDLE_LEFT(8, 100, true),
        RUN(6, 100, false),
        RUN_LEFT(6, 100, true),
        ATTACK(4, 100, false),
        ATTACK_LEFT(4, 100, true),
        ATTACK1(4, 100, false),
        ATTACK1_LEFT(4, 100, true),
        ATTACK2(4, 100, false),
        ATTACK2_LEFT(4, 100, true);

        private final int totalFrames;      // Jumlah frame dalam satu siklus animasi
        private final int frameDurationMs;  // Durasi tiap frame (milidetik)
        private final boolean facingLeft;   // Status arah hadap kiri (di-mirror saat render)

        Animation(int totalFrames, int frameDurationMs) {
            this(totalFrames, frameDurationMs, false);
        }

        Animation(int totalFrames, int frameDurationMs, boolean facingLeft) {
            this.totalFrames = totalFrames;
            this.frameDurationMs = frameDurationMs;
            this.facingLeft = facingLeft;
        }

        // Getter total frame animasi
        public int getTotalFrames() {
            return totalFrames;
        }

        // Getter durasi tiap frame (ms)
        public int getFrameDurationMs() {
            return frameDurationMs;
        }

        // Getter status arah hadap kiri
        public boolean isFacingLeft() {
            return facingLeft;
        }

        // Getter status pembacaan frame terbalik (deprecated, selalu false karena mirror ditangani renderer)
        @Deprecated
        public boolean isReversed() {
            return false;
        }
    }

    private int x, y;                           // Posisi koordinat karakter di layar
    private Animation animation = Animation.IDLE; // Animasi karakter yang sedang aktif
    private int frameIdx = 0;                   // Indeks frame animasi yang sedang berjalan
    private int frameTimerMs = 0;               // Akumulasi waktu transisi frame (ms)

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
     * Mengganti animasi aktif dan mereset frame ke awal.
     *
     * @param animation jenis animasi baru
     */
    public void setAnimation(Animation animation) {
        if (animation != null && this.animation != animation) {
            this.animation = animation;
            this.frameIdx = 0;
            this.frameTimerMs = 0;
        }
    }

    /**
     * Memperbarui frame animasi karakter untuk satu siklus tick.
     */
    public void update() {
        update(animation.getFrameDurationMs());
    }

    /**
     * Memperbarui frame animasi berdasarkan selang waktu yang berlalu.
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

    // Setter indeks frame animasi aktif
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

    // Getter status apakah karakter sedang menghadap ke kiri
    public boolean isFacingLeft() {
        return animation == Animation.IDLE_LEFT ||
               animation == Animation.RUN_LEFT ||
               animation == Animation.ATTACK_LEFT ||
               animation == Animation.ATTACK1_LEFT ||
               animation == Animation.ATTACK2_LEFT;
    }

    // Getter status apakah karakter sedang dalam animasi menyerang
    public boolean isAttacking() {
        return animation == Animation.ATTACK ||
               animation == Animation.ATTACK_LEFT ||
               animation == Animation.ATTACK1 ||
               animation == Animation.ATTACK1_LEFT ||
               animation == Animation.ATTACK2 ||
               animation == Animation.ATTACK2_LEFT;
    }

    /**
     * Memindahkan posisi karakter sebesar dx dan dy.
     *
     * @param dx pergeseran horizontal (pixel)
     * @param dy pergeseran vertikal (pixel)
     */
    public void move(int dx, int dy) {
        x += dx;
        y += dy;
    }
}
