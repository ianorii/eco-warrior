/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : Projectile.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Model state proyektil (misalnya panah Archer) yang mendukung gerak
             lurus maupun parabola (kecepatan awal vx/vy dan gravitasi),
             rotasi otomatis mengikuti arah gerak, serta depth sorting pohon.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package model;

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
    private Sheep targetSheep;            // Target domba opsional untuk panah Archer musuh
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
        if (getTotalFrames() > 1) {
            setRotationRad(getRotationRad() + (isFacingLeft() ? -0.45 : 0.45));
            return;
        }
        double angle = isFacingLeft() ? Math.atan2(-vy, -vx) : Math.atan2(vy, vx);
        setRotationRad(angle);
    }

    /**
     * Menggeser proyektil satu langkah sesuai kinematika parabola (vx, vy + gravity)
     * dan menandai selesai jika melewati jarak maksimum atau menyentuh tanah.
     */
    public void advanceStep() {
        if (isFinished()) return;

        vy += gravity;
        exactX += vx;
        exactY += vy;

        setX((int) Math.round(exactX));
        setY((int) Math.round(exactY));
        updateRotation();

        traveledDistancePx += (int) Math.round(Math.hypot(vx, vy));

        if (remainingFlightTicks > 0) {
            remainingFlightTicks--;
            if (remainingFlightTicks == 0) {
                setFinished(true);
                return;
            }
        }

        if ((maxDistancePx > 0 && traveledDistancePx >= maxDistancePx)
                || (remainingFlightTicks < 0 && gravity > 0 && vy > 0 && exactY >= groundY)) {
            setFinished(true);
        }
    }

    public Sheep getTargetSheep() { return targetSheep; }
    public void setTargetSheep(Sheep targetSheep) { this.targetSheep = targetSheep; }

    public int getRemainingFlightTicks() { return remainingFlightTicks; }
    public void setRemainingFlightTicks(int remainingFlightTicks) { this.remainingFlightTicks = remainingFlightTicks; }

    @Override
    public int getFootY() {
        return anchorFootY;
    }

    public int getSpeedX() {
        return (int) Math.round(vx);
    }

    public int getSpeedY() {
        return (int) Math.round(vy);
    }

    public double getVx() {
        return vx;
    }

    public double getVy() {
        return vy;
    }

    public double getGravity() {
        return gravity;
    }

    public int getGroundY() {
        return groundY;
    }

    public int getMaxDistancePx() {
        return maxDistancePx;
    }

    public int getTraveledDistancePx() {
        return traveledDistancePx;
    }

    public Character getOwner() {
        return owner;
    }
}
