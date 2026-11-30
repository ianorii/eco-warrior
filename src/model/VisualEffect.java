/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : VisualEffect.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Model state satu efek visual animasi (misalnya efek heal atau
             partikel aksi) dengan posisi, ukuran, frame timer, dan target opsional.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package model;

import java.awt.image.BufferedImage;

public class VisualEffect {
    private int x, y;                     // Posisi koordinat layar efek
    private int width = 96;               // Lebar gambar tujuan efek (piksel)
    private int height = 96;              // Tinggi gambar tujuan efek (piksel)
    private final int totalFrames;        // Total frame pada sprite sheet efek
    private final int frameDurationMs;    // Durasi tiap frame (milidetik)
    private final boolean loop;           // True jika efek diputar terus-menerus
    private boolean facingLeft = false;   // True jika sprite efek di-mirror menghadap kiri
    private boolean finished = false;     // Penanda animasi efek non-looping telah selesai
    private double rotationRad = 0.0;     // Sudut rotasi render efek (radian)

    private int frameIdx = 0;             // Indeks frame aktif saat ini
    private int frameTimerMs = 0;         // Akumulasi timer pergantian frame (ms)

    private String spritePath;            // Path gambar sprite sheet efek
    private BufferedImage spriteSheet;    // Cache sprite sheet efek
    private Character followTarget;       // Target opsional yang posisinya diikuti efek

    /**
     * Membuat efek visual pada koordinat layar tetap (x, y).
     */
    public VisualEffect(int x, int y, int totalFrames, int frameDurationMs, boolean loop, String spritePath) {
        this(x, y, 96, 96, totalFrames, frameDurationMs, loop, spritePath);
    }

    /**
     * Membuat efek visual dengan koordinat dan ukuran khusus.
     */
    public VisualEffect(int x, int y, int width, int height, int totalFrames, int frameDurationMs, boolean loop, String spritePath) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.totalFrames = totalFrames;
        this.frameDurationMs = frameDurationMs;
        this.loop = loop;
        this.spritePath = spritePath;
    }

    /**
     * Membuat efek visual yang otomatis mengikuti posisi karakter target.
     */
    public VisualEffect(Character followTarget, int totalFrames, int frameDurationMs, boolean loop, String spritePath) {
        this(
            followTarget != null ? followTarget.getX() : 0,
            followTarget != null ? followTarget.getY() : 0,
            96, 96, totalFrames, frameDurationMs, loop, spritePath
        );
        this.followTarget = followTarget;
    }

    /**
     * Menyelaraskan posisi efek dengan followTarget bila tersedia.
     */
    public void syncToTarget() {
        if (followTarget != null) {
            this.x = followTarget.getX();
            this.y = followTarget.getY();
        }
    }

    /**
     * Memperbarui frame animasi efek berdasarkan selang waktu (ms).
     * Untuk efek non-looping, menandai finished = true setelah siklus frame selesai.
     *
     * @param deltaMs waktu berlalu sejak update terakhir (ms)
     */
    public void update(int deltaMs) {
        syncToTarget();
        if (finished || totalFrames <= 0 || frameDurationMs <= 0) return;

        frameTimerMs += deltaMs;
        while (frameTimerMs >= frameDurationMs) {
            frameTimerMs -= frameDurationMs;
            if (loop) {
                frameIdx = (frameIdx + 1) % totalFrames;
            } else {
                if (frameIdx + 1 < totalFrames) {
                    frameIdx++;
                } else {
                    finished = true;
                    break;
                }
            }
        }
    }

    /**
     * Mengembalikan koordinat Y tumpuan kedalaman untuk depth sorting terhadap pohon.
     */
    public int getFootY() {
        int baseY = (followTarget != null) ? followTarget.getY() : y;
        return baseY + 64;
    }

    public int getX() { return x; }
    public void setX(int x) { this.x = x; }

    public int getY() { return y; }
    public void setY(int y) { this.y = y; }

    public int getWidth() { return width; }
    public void setWidth(int width) { this.width = width; }

    public int getHeight() { return height; }
    public void setHeight(int height) { this.height = height; }

    public int getTotalFrames() { return totalFrames; }
    public int getFrameDurationMs() { return frameDurationMs; }

    public int getFrameIdx() { return frameIdx; }
    public void setFrameIdx(int frameIdx) {
        this.frameIdx = (totalFrames > 0) ? Math.abs(frameIdx) % totalFrames : 0;
    }

    public boolean isLoop() { return loop; }

    public boolean isFacingLeft() { return facingLeft; }
    public void setFacingLeft(boolean facingLeft) { this.facingLeft = facingLeft; }

    public boolean isFinished() { return finished; }
    public void setFinished(boolean finished) { this.finished = finished; }

    public double getRotationRad() { return rotationRad; }
    public void setRotationRad(double rotationRad) { this.rotationRad = rotationRad; }

    public String getSpritePath() { return spritePath; }
    public void setSpritePath(String spritePath) { this.spritePath = spritePath; }

    public BufferedImage getSpriteSheet() { return spriteSheet; }
    public void setSpriteSheet(BufferedImage spriteSheet) { this.spriteSheet = spriteSheet; }

    public Character getFollowTarget() { return followTarget; }
    public void setFollowTarget(Character followTarget) { this.followTarget = followTarget; }
}
