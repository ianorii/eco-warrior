/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : Character.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Parent class (model dasar) untuk semua karakter permainan.
             Menyimpan posisi, arah hadap, registri aksi dinamis (Action),
             serta frame timer animasi.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package model;

import java.awt.image.BufferedImage;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Class induk (model dasar) untuk semua karakter dalam permainan.
 * Menyimpan koordinat posisi, arah hadap, registri aksi animasi ({@link Action}),
 * serta pengatur waktu frame animasi dan efek kedap-kedip saat terkena hit.
 */
public class Character {

    /**
     * Representasi satu aksi / klip animasi karakter beserta metadata sprite sheet-nya.
     */
    public static class Action {
        private final String name;           // Nama pengenal aksi (misal IDLE, RUN, ATTACK1)
        private final int totalFrames;       // Jumlah frame dalam satu klip aksi
        private final int frameDurationMs;   // Durasi tampil setiap frame (ms)
        private final boolean loop;          // True jika animasi berulang terus-menerus
        private final int sheetColumns;      // Jumlah kolom sprite pada sheet (0 berarti sama dengan totalFrames)
        private final int sheetRows;         // Jumlah baris sprite pada sheet
        private final int rowIndex;          // Indeks baris sprite untuk aksi ini pada sheet multi-baris
        private final int renderSize;        // Ukuran render tujuan persegi (0 berarti ikuti ukuran frame asli)
        private String spritePath;           // Path file gambar sprite sheet
        private BufferedImage spriteSheet;   // Cache gambar sprite sheet yang sudah dimuat

        /**
         * Constructor aksi tanpa sprite sheet awal.
         *
         * @param name            nama aksi
         * @param totalFrames     total frame animasi
         * @param frameDurationMs durasi per frame (ms)
         * @param loop            apakah animasi berulang
         */
        public Action(String name, int totalFrames, int frameDurationMs, boolean loop) {
            this(name, totalFrames, frameDurationMs, loop, (String) null);
        }

        /**
         * Constructor aksi dengan path sprite sheet satu baris.
         *
         * @param name            nama aksi
         * @param totalFrames     total frame animasi
         * @param frameDurationMs durasi per frame (ms)
         * @param loop            apakah animasi berulang
         * @param spritePath      path file gambar sprite sheet
         */
        public Action(String name, int totalFrames, int frameDurationMs, boolean loop, String spritePath) {
            this(name, totalFrames, frameDurationMs, loop, spritePath, 0, 1, 0, 0);
        }

        /**
         * Constructor lengkap aksi untuk sprite sheet grid multi-baris dan skala render khusus.
         *
         * @param name            nama aksi
         * @param totalFrames     total frame animasi pada baris terkait
         * @param frameDurationMs durasi per frame (ms)
         * @param loop            apakah animasi berulang
         * @param spritePath      path file gambar sprite sheet
         * @param sheetColumns    jumlah kolom total pada grid sheet
         * @param sheetRows       jumlah baris total pada grid sheet
         * @param rowIndex        indeks baris klip animasi ini
         * @param renderSize      ukuran render tujuan (piksel), 0 untuk ukuran frame asli
         */
        public Action(String name, int totalFrames, int frameDurationMs, boolean loop, String spritePath,
                      int sheetColumns, int sheetRows, int rowIndex, int renderSize) {
            this.name = name;
            this.totalFrames = totalFrames;
            this.frameDurationMs = frameDurationMs;
            this.loop = loop;
            this.spritePath = spritePath;
            this.sheetColumns = sheetColumns;
            this.sheetRows = Math.max(1, sheetRows);
            this.rowIndex = Math.max(0, rowIndex);
            this.renderSize = Math.max(0, renderSize);
        }

        /**
         * Constructor aksi dengan objek BufferedImage sprite sheet langsung.
         *
         * @param name            nama aksi
         * @param totalFrames     total frame animasi
         * @param frameDurationMs durasi per frame (ms)
         * @param loop            apakah animasi berulang
         * @param spriteSheet     objek gambar sprite sheet
         */
        public Action(String name, int totalFrames, int frameDurationMs, boolean loop, BufferedImage spriteSheet) {
            this.name = name;
            this.totalFrames = totalFrames;
            this.frameDurationMs = frameDurationMs;
            this.loop = loop;
            this.spriteSheet = spriteSheet;
            this.sheetColumns = 0;
            this.sheetRows = 1;
            this.rowIndex = 0;
            this.renderSize = 0;
        }

        // Getter nama aksi
        public String getName() {
            return name;
        }

        // Getter jumlah total frame animasi
        public int getTotalFrames() {
            return totalFrames;
        }

        // Getter durasi per frame (ms)
        public int getFrameDurationMs() {
            return frameDurationMs;
        }

        // Mengecek apakah animasi aksi diputar berulang
        public boolean isLoop() {
            return loop;
        }

        // Getter path file sprite sheet
        public String getSpritePath() {
            return spritePath;
        }

        // Setter path file sprite sheet
        public void setSpritePath(String spritePath) {
            this.spritePath = spritePath;
        }

        // Getter cache BufferedImage sprite sheet
        public BufferedImage getSpriteSheet() {
            return spriteSheet;
        }

        // Setter cache BufferedImage sprite sheet
        public void setSpriteSheet(BufferedImage spriteSheet) {
            this.spriteSheet = spriteSheet;
        }

        // Getter indeks baris pada sprite sheet grid
        public int getRowIndex() {
            return rowIndex;
        }

        /**
         * Menghitung lebar satu frame sumber pada gambar sprite sheet.
         *
         * @param sheet gambar sprite sheet sumber
         * @return lebar frame (piksel), default 96 jika sheet belum dimuat
         */
        public int getFrameWidth(BufferedImage sheet) {
            int cols = (sheetColumns > 0) ? sheetColumns : totalFrames;
            if (sheet == null || cols <= 0) return 96;
            return sheet.getWidth() / cols;
        }

        /**
         * Menghitung tinggi satu frame sumber pada gambar sprite sheet.
         *
         * @param sheet gambar sprite sheet sumber
         * @return tinggi frame (piksel), default 96 jika sheet belum dimuat
         */
        public int getFrameHeight(BufferedImage sheet) {
            if (sheet == null) return 96;
            return sheet.getHeight() / sheetRows;
        }

        /**
         * Menghitung lebar render tujuan di layar.
         *
         * @param sheet gambar sprite sheet sumber
         * @return lebar render tujuan (piksel)
         */
        public int getDestWidth(BufferedImage sheet) {
            return (renderSize > 0) ? renderSize : getFrameWidth(sheet);
        }

        /**
         * Menghitung tinggi render tujuan di layar.
         *
         * @param sheet gambar sprite sheet sumber
         * @return tinggi render tujuan (piksel)
         */
        public int getDestHeight(BufferedImage sheet) {
            return (renderSize > 0) ? renderSize : getFrameHeight(sheet);
        }
    }

    /**
     * Enum aksi dasar universal (disediakan untuk kompatibilitas ke belakang).
     */
    public enum Animation {
        IDLE(8, 100), // Animasi diam default
        RUN(6, 100);  // Animasi berlari default

        private final int totalFrames;     // Jumlah frame dalam siklus animasi
        private final int frameDurationMs; // Durasi tampil per frame (ms)

        /**
         * Constructor enum Animation.
         *
         * @param totalFrames     total frame
         * @param frameDurationMs durasi per frame (ms)
         */
        Animation(int totalFrames, int frameDurationMs) {
            this.totalFrames = totalFrames;
            this.frameDurationMs = frameDurationMs;
        }

        // Getter jumlah total frame animasi
        public int getTotalFrames() {
            return totalFrames;
        }

        // Getter durasi per frame (ms)
        public int getFrameDurationMs() {
            return frameDurationMs;
        }
    }

    /** Interval pergantian fase tampak/transparan saat efek kedip hit aktif (ms). */
    private static final int DEFAULT_BLINK_INTERVAL_MS = 100;

    protected int x, y;                             // Posisi koordinat karakter di layar
    protected boolean facingLeft = false;           // Status arah hadap kiri (di-mirror saat render)
    protected int frameIdx = 0;                     // Indeks frame animasi yang sedang berjalan
    protected int frameTimerMs = 0;                 // Akumulasi waktu transisi frame (ms)
    protected int hitBlinkTimerMs = 0;              // Sisa durasi efek kedap-kedip saat terkena hit (ms)

    protected final Map<String, Action> actions = new LinkedHashMap<>(); // Registri aksi karakter
    protected Action currentAction;                 // Aksi aktif saat ini
    protected Animation animation = Animation.IDLE; // Enum animasi (kompatibilitas)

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
        initDefaultActions();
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
     * Constructor dengan posisi, animasi, dan arah hadap awal.
     *
     * @param x          posisi X awal di layar
     * @param y          posisi Y awal di layar
     * @param animation  jenis animasi awal
     * @param facingLeft arah hadap awal
     */
    public Character(int x, int y, Animation animation, boolean facingLeft) {
        this(x, y, animation);
        this.facingLeft = facingLeft;
    }

    /**
     * Menginisialisasi aksi dasar universal untuk semua karakter.
     * Hanya mendaftarkan IDLE dan RUN karena setiap karakter pasti memiliki aksi ini.
     * Aksi spesifik (seperti serang, tembak, sihir) didefinisikan di subclass masing-masing.
     */
    protected void initDefaultActions() {
        addAction(new Action("IDLE", 8, 100, true));
        addAction(new Action("RUN", 6, 100, true));
        setAction("IDLE");
    }

    /**
     * Mendaftarkan aksi baru ke karakter.
     *
     * @param action objek aksi
     */
    public void addAction(Action action) {
        if (action != null && action.getName() != null) {
            actions.put(action.getName().toUpperCase(), action);
            if (currentAction == null) {
                currentAction = action;
            }
        }
    }

    /**
     * Memeriksa apakah karakter memiliki aksi dengan nama tertentu.
     *
     * @param name nama aksi
     * @return true jika aksi terdaftar
     */
    public boolean hasAction(String name) {
        return name != null && actions.containsKey(name.toUpperCase());
    }

    /**
     * Mengambil objek aksi berdasarkan nama.
     *
     * @param name nama aksi
     * @return objek Action atau null jika tidak ditemukan
     */
    public Action getAction(String name) {
        return (name != null) ? actions.get(name.toUpperCase()) : null;
    }

    /**
     * Menjalankan aksi berdasarkan nama aksi (hanya mereset jika berpindah ke aksi lain).
     *
     * @param name nama aksi (case-insensitive)
     */
    public void setAction(String name) {
        if (name == null) return;
        Action target = actions.get(name.toUpperCase());
        if (target != null && target != currentAction) {
            applyAction(target);
        }
    }

    /**
     * Memulai atau mengulang aksi berdasarkan nama aksi dari frame awal.
     *
     * @param name nama aksi (case-insensitive)
     */
    public void restartAction(String name) {
        if (name == null) return;
        Action target = actions.get(name.toUpperCase());
        if (target != null) {
            applyAction(target);
        }
    }

    /**
     * Menerapkan aksi baru sebagai aksi aktif dan mengatur ulang indeks serta timer frame.
     *
     * @param target objek Action yang diaktifkan
     */
    private void applyAction(Action target) {
        currentAction = target;
        frameIdx = 0;
        frameTimerMs = 0;
        try {
            this.animation = Animation.valueOf(target.getName().toUpperCase());
        } catch (IllegalArgumentException ignored) {
            // Aksi kustom di luar enum Animation
        }
    }

    /**
     * Mengganti animasi aktif (kompatibilitas enum).
     *
     * @param animation jenis animasi baru
     */
    public void setAnimation(Animation animation) {
        if (animation != null) {
            this.animation = animation;
            setAction(animation.name());
        }
    }

    /**
     * Menjalankan aksi utama karakter (misalnya menyerang / menembak / menyembuhkan).
     * Di kelas induk (Character) dibiarkan kosong (no-op) karena tidak semua karakter memiliki
     * aksi serang. Subclass (seperti Warrior, Archer, Monk) meng-override metode ini.
     */
    public void performPrimaryAction() {
        // No-op secara default untuk karakter dasar tanpa aksi khusus
    }

    /**
     * Memperbarui frame animasi karakter untuk satu siklus tick default.
     */
    public void update() {
        int duration = (currentAction != null) ? currentAction.getFrameDurationMs() : animation.getFrameDurationMs();
        update(duration);
    }

    /**
     * Hook opsional untuk logika perilaku otonom karakter (misalnya AI/algoritma NPC).
     * Secara default kosong; dapat di-override oleh subclass NPC seperti Monk.
     *
     * @param deltaMs waktu berlalu sejak tick terakhir (ms)
     */
    public void updateBehavior(int deltaMs) {
        // Default kosong; di-override jika karakter memiliki algoritma perilaku mandiri
    }

    /**
     * Memperbarui frame animasi berdasarkan selang waktu yang berlalu.
     *
     * @param deltaMs waktu berlalu sejak update terakhir (ms)
     */
    public void update(int deltaMs) {
        updateHitBlink(deltaMs);

        int duration = (currentAction != null) ? currentAction.getFrameDurationMs() : animation.getFrameDurationMs();
        int total = (currentAction != null) ? currentAction.getTotalFrames() : animation.getTotalFrames();
        boolean loop = (currentAction == null || currentAction.isLoop());

        frameTimerMs += deltaMs;
        while (duration > 0 && frameTimerMs >= duration) {
            frameTimerMs -= duration;
            if (loop) {
                frameIdx = (frameIdx + 1) % total;
            } else {
                if (frameIdx + 1 < total) {
                    frameIdx++;
                }
            }
        }
    }

    // Getter jenis animasi aktif saat ini
    public Animation getAnimation() {
        return animation;
    }

    // Getter aksi aktif saat ini
    public Action getCurrentAction() {
        return currentAction;
    }

    // Getter nama aksi aktif saat ini
    public String getActionName() {
        return (currentAction != null) ? currentAction.getName() : animation.name();
    }

    // Getter seluruh registri aksi yang dimiliki karakter ini
    public Map<String, Action> getActions() {
        return Collections.unmodifiableMap(actions);
    }

    // Getter path sprite sheet dari aksi yang sedang aktif
    public String getActiveSpritePath() {
        return (currentAction != null) ? currentAction.getSpritePath() : null;
    }

    // Getter sprite sheet dari aksi yang sedang aktif
    public BufferedImage getActiveSpriteSheet() {
        return (currentAction != null) ? currentAction.getSpriteSheet() : null;
    }

    // Menghubungkan sprite sheet ke aksi tertentu
    public void setActionSpriteSheet(String actionName, BufferedImage sheet) {
        if (actionName == null) return;
        Action a = actions.get(actionName.toUpperCase());
        if (a != null) {
            a.setSpriteSheet(sheet);
        }
    }

    // Getter indeks frame animasi aktif saat ini
    public int getFrameIdx() {
        return frameIdx;
    }

    // Setter indeks frame animasi aktif
    public void setFrameIdx(int frameIdx) {
        int total = getTotalFrames();
        this.frameIdx = (total > 0) ? Math.abs(frameIdx) % total : 0;
    }

    // Getter jumlah total frame pada animasi aktif saat ini
    public int getTotalFrames() {
        return (currentAction != null) ? currentAction.getTotalFrames() : animation.getTotalFrames();
    }

    // Getter durasi tiap frame (ms)
    public int getFrameDurationMs() {
        return (currentAction != null) ? currentAction.getFrameDurationMs() : animation.getFrameDurationMs();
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
        return facingLeft;
    }

    // Setter status arah hadap karakter
    public void setFacingLeft(boolean facingLeft) {
        this.facingLeft = facingLeft;
    }

    /**
     * Mengaktifkan efek kedap-kedip sementara saat karakter terkena serangan.
     *
     * @param durationMs durasi efek kedip dalam milidetik
     */
    public void triggerHitBlink(int durationMs) {
        if (durationMs > 0) {
            this.hitBlinkTimerMs = durationMs;
        }
    }

    /**
     * Memperbarui sisa timer kedap-kedip.
     *
     * @param deltaMs waktu berlalu sejak update terakhir (ms)
     */
    public void updateHitBlink(int deltaMs) {
        if (hitBlinkTimerMs > 0 && deltaMs > 0) {
            hitBlinkTimerMs = Math.max(0, hitBlinkTimerMs - deltaMs);
        }
    }

    // Getter status apakah karakter sedang dalam durasi kedap-kedip terkena hit
    public boolean isHitBlinking() {
        return hitBlinkTimerMs > 0;
    }

    // Getter fase kedip transparan saat ini (bergantian setiap 100 ms)
    public boolean isBlinkPhase() {
        return hitBlinkTimerMs > 0 && ((hitBlinkTimerMs / DEFAULT_BLINK_INTERVAL_MS) % 2 == 1);
    }

    // Getter status apakah karakter sedang dalam animasi aksi aktif (non-looping seperti menyerang/skill)
    public boolean isAttacking() {
        return currentAction != null && !currentAction.isLoop()
            && !currentAction.getName().equals("IDLE")
            && !currentAction.getName().equals("RUN");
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
