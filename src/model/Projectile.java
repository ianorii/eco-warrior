/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : Projectile.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Model state proyektil (Dynamite TNT) yang mendukung gerak lurus maupun
             parabola, putaran lempar, batas jarak tempuh, dan depth sorting pohon.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package model;

/**
 * Class model proyektil yang mewarisi {@link VisualEffect} untuk merepresentasikan
 * proyektil lempar (seperti Dynamite TNT) dengan kinematika lurus/parabola,
 * rotasi otomatis, batas jarak tempuh, dan tumpuan depth sorting.
 */
public class Projectile extends VisualEffect {
    private double exactX;                // Posisi presisi sumbu X (piksel)
    private double exactY;                // Posisi presisi sumbu Y (piksel)
    private final double vx;              // Kecepatan horizontal tiap tick (piksel/tick)
    private double vy;                    // Kecepatan vertikal tiap tick (piksel/tick)
    private final double gravity;         // Percepatan gravitasi vertikal per tick (piksel/tick^2)
    private final int maxDistancePx;      // Jarak tempuh maksimum sebelum proyektil hilang (piksel)
    private final int groundY;            // Batas Y permukaan tanah tempat panah jatuh
    private final int anchorFootY;        // Tumpuan Y untuk depth sorting terhadap pohon
    private final Character owner;        // Karakter penembak agar tidak mengenai diri sendiri
    private Sheep targetSheep;            // Target domba proyektil musuh
    private int remainingFlightTicks = -1; // Hitung mundur tick untuk lintasan parabola tepat sasaran
    private int traveledDistancePx = 0;   // Akumulasi jarak yang sudah ditempuh (piksel)

    /**
     * Membuat proyektil gerak lurus (tanpa gravitasi).
     */
    public Projectile(int x, int y, int width, int height,
                      int speedX, int speedY, int maxDistancePx,
                      int anchorFootY, boolean facingLeft,
                      String spritePath, Character owner) {
        this(x, y, width, height, speedX, speedY, 0.0, maxDistancePx, Integer.MAX_VALUE,
             anchorFootY, facingLeft, spritePath, owner);
    }

    /**
     * Membuat proyektil dengan dukungan lintasan parabola (vx, vy awal, dan gravitasi).
     */
    public Projectile(int x, int y, int width, int height,
                      double vx, double vy, double gravity,
                      int maxDistancePx, int groundY,
                      int anchorFootY, boolean facingLeft,
                      String spritePath, Character owner) {
        this(x, y, width, height, 1, vx, vy, gravity, maxDistancePx, groundY, anchorFootY, facingLeft, spritePath, owner);
    }

    /**
     * Membuat proyektil animasi multi-frame (misal Dynamite 6 frame) pada lintasan parabola.
     */
    public Projectile(int x, int y, int width, int height,
                      int totalFrames,
                      double vx, double vy, double gravity,
                      int maxDistancePx, int groundY,
                      int anchorFootY, boolean facingLeft,
                      String spritePath, Character owner) {
        super(x, y, width, height, Math.max(1, totalFrames), 100, true, spritePath);
        this.exactX = x;
        this.exactY = y;
        this.vx = vx;
        this.vy = vy;
        this.gravity = gravity;
        this.maxDistancePx = maxDistancePx;
        this.groundY = groundY;
        this.anchorFootY = anchorFootY;
        this.owner = owner;
        setFacingLeft(facingLeft);
        if (Math.max(1, totalFrames) == 1) {
            updateRotation();
        }
    }

    /**
     * Memperbarui sudut rotasi proyektil mengikuti vektor tangen (vx, vy) atau putaran lempar.
     */
    private void updateRotation() {
        // Proyektil multi-frame (mis. dinamit) berputar konstan mengikuti arah lempar
        if (getTotalFrames() > 1) {
            setRotationRad(getRotationRad() + (isFacingLeft() ? -0.45 : 0.45));
            return;
        }
        // Proyektil satu frame diarahkan mengikuti sudut vektor kecepatan (vx, vy)
        double angle = isFacingLeft() ? Math.atan2(-vy, -vx) : Math.atan2(vy, vx);
        setRotationRad(angle);
    }

    /**
     * Menggeser proyektil satu langkah sesuai kinematika parabola (vx, vy + gravity)
     * dan menandai selesai jika melewati jarak maksimum atau menyentuh tanah.
     */
    public void advanceStep() {
        if (isFinished()) return;

        // Perbarui kecepatan vertikal akibat gravitasi lalu geser posisi presisi
        vy += gravity;
        exactX += vx;
        exactY += vy;

        setX((int) Math.round(exactX));
        setY((int) Math.round(exactY));
        updateRotation();

        // Akumulasikan total jarak tempuh untuk batas maxDistancePx
        traveledDistancePx += (int) Math.round(Math.hypot(vx, vy));

        // Jika memakai durasi terbang pasti, hentikan proyektil tepat saat timer habis
        if (remainingFlightTicks > 0) {
            remainingFlightTicks--;
            if (remainingFlightTicks == 0) {
                setFinished(true);
                return;
            }
        }

        // Tandai selesai bila melebihi jarak maksimum atau menyentuh groundY saat turun
        if ((maxDistancePx > 0 && traveledDistancePx >= maxDistancePx)
                || (remainingFlightTicks < 0 && gravity > 0 && vy > 0 && exactY >= groundY)) {
            setFinished(true);
        }
    }

    // Getter domba yang menjadi target lemparan proyektil
    public Sheep getTargetSheep() { return targetSheep; }
    // Setter domba target proyektil
    public void setTargetSheep(Sheep targetSheep) { this.targetSheep = targetSheep; }

    // Getter sisa tick penerbangan menuju target parabola
    public int getRemainingFlightTicks() { return remainingFlightTicks; }
    // Setter sisa tick penerbangan menuju target parabola
    public void setRemainingFlightTicks(int remainingFlightTicks) { this.remainingFlightTicks = remainingFlightTicks; }

    /**
     * Mengembalikan koordinat Y tumpuan untuk depth sorting agar konsisten dengan pelempar/pohon.
     */
    @Override
    public int getFootY() {
        return anchorFootY;
    }

    // Getter kecepatan horizontal yang dibulatkan ke piksel terdekat
    public int getSpeedX() {
        return (int) Math.round(vx);
    }

    // Getter kecepatan vertikal yang dibulatkan ke piksel terdekat
    public int getSpeedY() {
        return (int) Math.round(vy);
    }

    // Getter komponen kecepatan horizontal presisi (piksel/tick)
    public double getVx() {
        return vx;
    }

    // Getter komponen kecepatan vertikal presisi (piksel/tick)
    public double getVy() {
        return vy;
    }

    // Getter percepatan gravitasi proyektil (piksel/tick^2)
    public double getGravity() {
        return gravity;
    }

    // Getter koordinat Y permukaan tanah tempat proyektil berhenti
    public int getGroundY() {
        return groundY;
    }

    // Getter batas jarak tempuh maksimum proyektil (piksel)
    public int getMaxDistancePx() {
        return maxDistancePx;
    }

    // Getter akumulasi jarak yang sudah ditempuh proyektil (piksel)
    public int getTraveledDistancePx() {
        return traveledDistancePx;
    }

    // Getter karakter pemilik/penembak proyektil
    public Character getOwner() {
        return owner;
    }
}
