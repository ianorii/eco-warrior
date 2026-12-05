/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : Sheep.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Model murni entitas Domba dengan siklus hidup Normal -> Burning -> Gone,
             timer terbakar, animasi sprite 64x64, dan state wander sederhana.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package model;

import java.awt.image.BufferedImage;
import java.util.Collections;
import java.util.List;

/**
 * Class model murni untuk entitas Domba yang dilindungi di pemukiman.
 * Menyimpan posisi piksel/tile, siklus hidup (NORMAL -> BURNING -> GONE),
 * timer terbakar, data navigasi wander, serta state animasi sprite 64x64.
 */
public class Sheep {
    /**
     * Enum status kondisi kesehatan domba.
     */
    public enum State {
        NORMAL,  // Kondisi sehat dan bebas berkeliaran
        BURNING, // Sedang terbakar oleh dinamit musuh dan perlu disembuhkan Monk
        GONE     // Sudah hangus/hilang permanen dari peta
    }

    /**
     * Enum jenis klip animasi domba beserta jumlah frame dan durasinya.
     */
    public enum Anim {
        IDLE(6, 120),   // Animasi diam (6 frame, 120 ms/frame)
        MOVE(4, 100),   // Animasi berjalan (4 frame, 100 ms/frame)
        GRASS(12, 120); // Animasi merumput (12 frame, 120 ms/frame)

        private final int totalFrames;     // Jumlah frame dalam satu siklus animasi
        private final int frameDurationMs; // Durasi tampil per frame (ms)

        /**
         * Constructor enum animasi domba.
         *
         * @param totalFrames     jumlah total frame
         * @param frameDurationMs durasi tiap frame dalam milidetik
         */
        Anim(int totalFrames, int frameDurationMs) {
            this.totalFrames = totalFrames;
            this.frameDurationMs = frameDurationMs;
        }

        // Getter jumlah total frame animasi
        public int getTotalFrames() {
            return totalFrames;
        }

        // Getter durasi tampil tiap frame (ms)
        public int getFrameDurationMs() {
            return frameDurationMs;
        }
    }

    // Identitas, posisi piksel/tile, dan region navigasi domba
    private final int id;
    private int x;
    private int y;
    private int tileCol;
    private int tileRow;
    private int activeRegion = TiledMap.REGION_NONE;

    // Status terbakar dan parameter wander acak domba
    private State state = State.NORMAL;
    private int burnTimerMs = 0;            // Sisa waktu sebelum domba hilang jika tidak disembuhkan
    private int maxBurnDurationMs = 10000;  // Durasi maksimal terbakar untuk perhitungan rasio bar
    private int wanderTimerMs = 0;          // Hitung mundur menuju aksi wander/merumput berikutnya
    private int moveTargetCol = -1;
    private int moveTargetRow = -1;

    // Jalur pathfinding A* domba saat berpindah tile
    private List<int[]> path = Collections.emptyList();
    private int waypointIdx = 0;
    private int goalCol = -1;
    private int goalRow = -1;

    // State arah hadap dan pemutaran frame animasi
    private boolean facingLeft = false;
    private Anim anim = Anim.IDLE;
    private int frameIdx = 0;
    private int frameTimerMs = 0;

    // Path dan cache gambar sprite sheet untuk masing-masing animasi
    private final String idleSpritePath;
    private final String moveSpritePath;
    private final String grassSpritePath;
    private BufferedImage idleSheet;
    private BufferedImage moveSheet;
    private BufferedImage grassSheet;

    // Efek visual api yang menempel ketika domba berada dalam status BURNING
    private VisualEffect fireEffect;

    /**
     * Constructor : membuat entitas domba baru dan menempatkannya pada tile awal.
     *
     * @param id         ID unik domba
     * @param col        indeks kolom tile awal
     * @param row        indeks baris tile awal
     * @param tileWidth  lebar satu tile dalam piksel
     * @param tileHeight tinggi satu tile dalam piksel
     */
    public Sheep(int id, int col, int row, int tileWidth, int tileHeight) {
        this.id = id;
        this.idleSpritePath = GameConfig.get("game.sheepIdle");
        this.moveSpritePath = GameConfig.get("game.sheepMove");
        this.grassSpritePath = GameConfig.get("game.sheepGrass");
        placeAtTile(col, row, tileWidth, tileHeight);
    }

    /**
     * Menempatkan domba tepat di tengah tile (col, row) untuk sprite 64x64.
     *
     * @param col        kolom tile tujuan
     * @param row        baris tile tujuan
     * @param tileWidth  lebar tile (piksel)
     * @param tileHeight tinggi tile (piksel)
     */
    public void placeAtTile(int col, int row, int tileWidth, int tileHeight) {
        this.tileCol = col;
        this.tileRow = row;
        int tw = (tileWidth > 0) ? tileWidth : 32;
        int th = (tileHeight > 0) ? tileHeight : 32;
        this.x = col * tw + (tw / 2) - 32;
        this.y = row * th + (th / 2) - 32;
    }

    /**
     * Memperbarui koordinat tile domba dari posisi piksel saat ini.
     *
     * @param tileWidth  lebar tile (piksel)
     * @param tileHeight tinggi tile (piksel)
     */
    public void syncTileFromPixels(int tileWidth, int tileHeight) {
        int tw = (tileWidth > 0) ? tileWidth : 32;
        int th = (tileHeight > 0) ? tileHeight : 32;
        this.tileCol = Math.floorDiv(x + 32, tw);
        this.tileRow = Math.floorDiv(y + 32, th);
    }

    /**
     * Mengubah status domba menjadi Burning dan mengatur timer terbakar.
     * Pergerakan wander dihentikan selama domba terbakar.
     *
     * @param burnDurationMs total durasi bertahan saat terbakar (ms)
     */
    public void ignite(int burnDurationMs) {
        if (state == State.GONE) return;
        this.state = State.BURNING;
        this.maxBurnDurationMs = Math.max(1, burnDurationMs);
        this.burnTimerMs = this.maxBurnDurationMs;
        this.moveTargetCol = -1;
        this.moveTargetRow = -1;
        clearPath();
        setAnim(Anim.IDLE);
    }

    /**
     * Menyembuhkan domba dari status Burning kembali ke Normal dan menghentikan efek api.
     */
    public void extinguishAndHeal() {
        if (state == State.GONE) return;
        this.state = State.NORMAL;
        this.burnTimerMs = 0;
        clearPath();
        if (this.fireEffect != null) {
            this.fireEffect.setFinished(true);
            this.fireEffect = null;
        }
    }

    /**
     * Menandai domba hilang permanen (Gone) dan membersihkan jalur serta efek apinya.
     */
    public void markGone() {
        this.state = State.GONE;
        this.burnTimerMs = 0;
        this.moveTargetCol = -1;
        this.moveTargetRow = -1;
        clearPath();
        if (this.fireEffect != null) {
            this.fireEffect.setFinished(true);
            this.fireEffect = null;
        }
    }

    /**
     * Menghapus seluruh waypoint pathfinding aktif dan mereset tujuan gerak domba.
     */
    public void clearPath() {
        this.path = Collections.emptyList();
        this.waypointIdx = 0;
        this.goalCol = -1;
        this.goalRow = -1;
    }

    // Getter daftar waypoint jalur gerak A*
    public List<int[]> getPath() { return path; }
    // Setter daftar waypoint jalur gerak A* (fallback ke list kosong jika null)
    public void setPath(List<int[]> path) { this.path = (path != null) ? path : Collections.emptyList(); }
    // Getter indeks waypoint saat ini
    public int getWaypointIdx() { return waypointIdx; }
    // Setter indeks waypoint saat ini
    public void setWaypointIdx(int waypointIdx) { this.waypointIdx = waypointIdx; }
    // Getter kolom tile tujuan akhir
    public int getGoalCol() { return goalCol; }
    // Setter kolom tile tujuan akhir
    public void setGoalCol(int goalCol) { this.goalCol = goalCol; }
    // Getter baris tile tujuan akhir
    public int getGoalRow() { return goalRow; }
    // Setter baris tile tujuan akhir
    public void setGoalRow(int goalRow) { this.goalRow = goalRow; }

    /**
     * Memperbarui frame animasi domba secara siklis berdasarkan selang waktu (ms).
     *
     * @param deltaMs selang waktu berlalu sejak pembaruan terakhir (ms)
     */
    public void updateAnimation(int deltaMs) {
        if (state == State.GONE || deltaMs <= 0) return;

        int duration = anim.getFrameDurationMs();
        int total = anim.getTotalFrames();
        frameTimerMs += deltaMs;
        while (duration > 0 && frameTimerMs >= duration) {
            frameTimerMs -= duration;
            frameIdx = (frameIdx + 1) % total;
        }
    }

    /**
     * Mengembalikan koordinat Y tumpuan kaki domba untuk keperluan depth sorting.
     *
     * @return posisi Y tumpuan kaki (piksel)
     */
    public int getFootY() {
        return y + 42;
    }

    // Getter ID unik domba
    public int getId() { return id; }
    // Getter posisi koordinat X layar (piksel)
    public int getX() { return x; }
    // Setter posisi koordinat X layar (piksel)
    public void setX(int x) { this.x = x; }
    // Getter posisi koordinat Y layar (piksel)
    public int getY() { return y; }
    // Setter posisi koordinat Y layar (piksel)
    public void setY(int y) { this.y = y; }
    // Getter indeks kolom tile posisi domba
    public int getTileCol() { return tileCol; }
    // Setter indeks kolom tile posisi domba
    public void setTileCol(int tileCol) { this.tileCol = tileCol; }
    // Getter indeks baris tile posisi domba
    public int getTileRow() { return tileRow; }
    // Setter indeks baris tile posisi domba
    public void setTileRow(int tileRow) { this.tileRow = tileRow; }
    // Getter ID region navigasi aktif yang sedang ditempati domba
    public int getActiveRegion() { return activeRegion; }
    // Setter ID region navigasi aktif
    public void setActiveRegion(int activeRegion) { this.activeRegion = activeRegion; }

    // Getter status kesehatan domba
    public State getState() { return state; }
    // Setter status kesehatan domba
    public void setState(State state) { this.state = state; }
    // Mengecek apakah domba dalam kondisi sehat (NORMAL)
    public boolean isNormal() { return state == State.NORMAL; }
    // Mengecek apakah domba sedang terbakar (BURNING)
    public boolean isBurning() { return state == State.BURNING; }
    // Mengecek apakah domba sudah hilang permanen (GONE)
    public boolean isGone() { return state == State.GONE; }

    // Getter sisa waktu terbakar (ms)
    public int getBurnTimerMs() { return burnTimerMs; }
    // Setter sisa waktu terbakar (ms)
    public void setBurnTimerMs(int burnTimerMs) { this.burnTimerMs = burnTimerMs; }
    // Getter durasi maksimal terbakar (ms)
    public int getMaxBurnDurationMs() { return maxBurnDurationMs; }

    // Getter sisa timer jeda sebelum domba bergerak wander lagi (ms)
    public int getWanderTimerMs() { return wanderTimerMs; }
    // Setter timer jeda wander (ms)
    public void setWanderTimerMs(int wanderTimerMs) { this.wanderTimerMs = wanderTimerMs; }
    // Getter kolom target wander
    public int getMoveTargetCol() { return moveTargetCol; }
    // Getter baris target wander
    public int getMoveTargetRow() { return moveTargetRow; }
    // Menetapkan koordinat tile target wander
    public void setMoveTarget(int col, int row) {
        this.moveTargetCol = col;
        this.moveTargetRow = row;
    }
    // Menghapus target wander saat ini
    public void clearMoveTarget() {
        this.moveTargetCol = -1;
        this.moveTargetRow = -1;
    }
    // Mengecek apakah domba sedang memiliki tile tujuan wander yang valid
    public boolean hasMoveTarget() {
        return moveTargetCol >= 0 && moveTargetRow >= 0;
    }

    // Mengecek apakah sprite domba menghadap ke kiri
    public boolean isFacingLeft() { return facingLeft; }
    // Mengatur arah hadap sprite domba
    public void setFacingLeft(boolean facingLeft) { this.facingLeft = facingLeft; }

    // Getter enum animasi aktif domba
    public Anim getAnim() { return anim; }
    // Mengganti animasi aktif dan mereset frame jika animasi berubah
    public void setAnim(Anim anim) {
        if (anim != null && this.anim != anim) {
            this.anim = anim;
            this.frameIdx = 0;
            this.frameTimerMs = 0;
        }
    }

    // Getter indeks frame animasi saat ini
    public int getFrameIdx() { return frameIdx; }
    // Getter jumlah total frame untuk animasi yang sedang aktif
    public int getTotalFrames() { return anim.getTotalFrames(); }

    /**
     * Mengembalikan path sprite sheet sesuai jenis animasi yang sedang berjalan.
     *
     * @return path file gambar sprite sheet aktif
     */
    public String getActiveSpritePath() {
        switch (anim) {
            case MOVE: return moveSpritePath;
            case GRASS: return grassSpritePath;
            case IDLE:
            default: return idleSpritePath;
        }
    }

    /**
     * Mengembalikan cache BufferedImage sprite sheet sesuai animasi yang sedang berjalan.
     *
     * @return objek BufferedImage aktif (bisa null jika belum dimuat oleh renderer)
     */
    public BufferedImage getActiveSpriteSheet() {
        switch (anim) {
            case MOVE: return moveSheet;
            case GRASS: return grassSheet;
            case IDLE:
            default: return idleSheet;
        }
    }

    // Getter path sprite sheet animasi diam
    public String getIdleSpritePath() { return idleSpritePath; }
    // Getter path sprite sheet animasi jalan
    public String getMoveSpritePath() { return moveSpritePath; }
    // Getter path sprite sheet animasi merumput
    public String getGrassSpritePath() { return grassSpritePath; }

    // Getter cache sprite sheet diam
    public BufferedImage getIdleSheet() { return idleSheet; }
    // Setter cache sprite sheet diam
    public void setIdleSheet(BufferedImage idleSheet) { this.idleSheet = idleSheet; }
    // Getter cache sprite sheet jalan
    public BufferedImage getMoveSheet() { return moveSheet; }
    // Setter cache sprite sheet jalan
    public void setMoveSheet(BufferedImage moveSheet) { this.moveSheet = moveSheet; }
    // Getter cache sprite sheet merumput
    public BufferedImage getGrassSheet() { return grassSheet; }
    // Setter cache sprite sheet merumput
    public void setGrassSheet(BufferedImage grassSheet) { this.grassSheet = grassSheet; }

    // Getter efek visual api yang menempel pada domba
    public VisualEffect getFireEffect() { return fireEffect; }
    // Setter efek visual api yang menempel pada domba
    public void setFireEffect(VisualEffect fireEffect) { this.fireEffect = fireEffect; }
}
