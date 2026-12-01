/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : CombatManager.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Modul presenter untuk menangani logika deteksi serangan melee
             di depan arah hadap penyerang dan memicu efek terkena serangan
             (hit blink) pada target.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import model.Archer;
import model.Character;
import model.GameConfig;
import model.Projectile;
import model.TiledMap;
import model.VisualEffect;

import java.util.List;

public class CombatManager {
    public static final int DEFAULT_HIT_BLINK_MS = 600; // Durasi total kedap-kedip saat target terkena pukulan/panah (ms)
    private static final int ARROW_SIZE = 32;           // Ukuran sprite panah (Arrow.png = 32x32)
    private static final double ARROW_VX = 13.0;        // Kecepatan horizontal panah per tick (jarak tembak sedang ~5-6 tile)
    private static final double ARROW_INITIAL_VY = -9.5; // Kecepatan vertikal awal ke atas untuk lengkungan parabola
    private static final double ARROW_GRAVITY = 1.7;    // Gravitasi panah per tick (piksel/tick^2)
    private static final int ARROW_MAX_RANGE_PX = 260;  // Batas jarak tempuh maksimum panah (~8 tile)
    private static final int ARROW_LANDING_HIT_WINDOW_PX = 20; // Jendela ketinggian akhir menjelang tanah agar panah hanya kena pas mau jatuh

    // Offset hitbox tumpuan kaki target (konsisten dengan CollisionManager & TiledMap)
    private static final int FOOT_LEFT_OFFSET = 40;
    private static final int FOOT_RIGHT_OFFSET = 56;
    private static final int FOOT_TOP_OFFSET = 60;
    private static final int FOOT_BOTTOM_OFFSET = 66;

    // Offset hitbox badan target (dari kepala hingga kaki untuk tumbukan panah parabola)
    private static final int BODY_LEFT_OFFSET = 34;
    private static final int BODY_RIGHT_OFFSET = 62;
    private static final int BODY_TOP_OFFSET = 22;
    private static final int BODY_BOTTOM_OFFSET = 68;

    // Offset bounding box bagian panah di dalam Arrow.png (32x32)
    private static final int ARROW_BBOX_LEFT = 5;
    private static final int ARROW_BBOX_RIGHT = 26;
    private static final int ARROW_BBOX_TOP = 13;
    private static final int ARROW_BBOX_BOTTOM = 19;

    /**
     * Menentukan indeks tick saat aksi utama karakter memicu dampak (melee hit atau lepas panah).
     *
     * @param attacker karakter penyerang
     * @return nomor tick pemicu aksi utama
     */
    public int getActionTriggerTick(Character attacker) {
        if (attacker == null) return 0;
        int totalFrames = attacker.getTotalFrames();
        if (attacker instanceof Archer) {
            return Math.min(Archer.SHOOT_RELEASE_TICK, Math.max(0, totalFrames - 2));
        }
        return (totalFrames >= 2) ? 1 : 0;
    }

    /**
     * Menjalankan dampak aksi utama karakter secara polimorfis:
     * - Archer menembakkan proyektil panah (Arrow)
     * - Unit melee (seperti Warrior) mengecek tebasan jarak dekat
     *
     * @param attacker      karakter penyerang
     * @param targets       daftar kandidat target (misalnya NPC)
     * @param effectManager pengelola efek visual & proyektil aktif
     * @return jumlah target yang langsung terkena hit (untuk melee) atau 1 jika proyektil ditembakkan
     */
    public int resolvePrimaryAttack(Character attacker, List<Character> targets, EffectManager effectManager) {
        if (attacker == null) return 0;

        if (attacker instanceof Archer) {
            Projectile arrow = spawnArrowProjectile(attacker, effectManager);
            return (arrow != null) ? 1 : 0;
        }
        return resolveMeleeAttack(attacker, targets);
    }

    /**
     * Membuat dan mendaftarkan proyektil panah dari posisi busur {@code shooter}.
     *
     * @param shooter       karakter penembak
     * @param effectManager pengelola efek visual aktif
     * @return objek Projectile yang dibuat, atau null jika effectManager null
     */
    public Projectile spawnArrowProjectile(Character shooter, EffectManager effectManager) {
        if (shooter == null || effectManager == null) {
            return null;
        }

        boolean facingLeft = shooter.isFacingLeft();
        int spawnX = facingLeft ? shooter.getX() + 12 : shooter.getX() + 52;
        int spawnY = shooter.getY() + 28;
        double vx = facingLeft ? -ARROW_VX : ARROW_VX;
        int groundY = shooter.getY() + 58;
        int anchorFootY = shooter.getY() + 64;

        Projectile arrow = new Projectile(
            spawnX, spawnY,
            ARROW_SIZE, ARROW_SIZE,
            6,
            vx, ARROW_INITIAL_VY, ARROW_GRAVITY,
            ARROW_MAX_RANGE_PX,
            groundY,
            anchorFootY,
            facingLeft,
            GameConfig.get("game.dynamite", GameConfig.get("game.arrow")),
            shooter
        );
        effectManager.addEffect(arrow);
        return arrow;
    }

    /**
     * Memperbarui seluruh proyektil aktif: menggeser posisi mengikuti lintasan parabola,
     * mendeteksi tumbukan dengan target NPC (memicu hit blink), dan menghentikan panah
     * yang menyentuh tanah atau keluar layar.
     *
     * @param effectManager pengelola efek & proyektil aktif
     * @param map           peta permainan untuk batas layar
     * @param targets       daftar kandidat target (NPC)
     */
    public void updateProjectiles(EffectManager effectManager, TiledMap map, List<Character> targets) {
        if (effectManager == null) return;

        int screenW = (map != null && map.getScreenWidth() > 0) ? map.getScreenWidth() : 1024;
        int screenH = (map != null && map.getScreenHeight() > 0) ? map.getScreenHeight() : 768;

        for (VisualEffect effect : effectManager.getEffects()) {
            if (!(effect instanceof Projectile)) continue;
            Projectile projectile = (Projectile) effect;
            if (projectile.isFinished()) continue;

            int prevX = projectile.getX();
            int prevY = projectile.getY();
            projectile.advanceStep();
            int nextX = projectile.getX();
            int nextY = projectile.getY();

            // Panah hanya bisa mengenai karakter lain saat sedang fase turun DAN sudah mendekati titik jatuh (groundY)
            if (targets != null && projectile.getVy() > 0) {
                boolean hitDetected = false;
                int hitActivationY = projectile.getGroundY() - ARROW_LANDING_HIT_WINDOW_PX;
                for (int step = 1; step <= 3 && !hitDetected; step++) {
                    double t = step / 3.0;
                    int sampleX = (int) Math.round(prevX + (nextX - prevX) * t);
                    int sampleY = (int) Math.round(prevY + (nextY - prevY) * t);
                    if (sampleY < hitActivationY) {
                        continue;
                    }

                    int pLeft = sampleX + ARROW_BBOX_LEFT;
                    int pRight = sampleX + ARROW_BBOX_RIGHT;
                    int pTop = sampleY + ARROW_BBOX_TOP;
                    int pBottom = sampleY + ARROW_BBOX_BOTTOM;

                    for (Character target : targets) {
                        if (target == null || target == projectile.getOwner()) continue;

                        int tLeft = target.getX() + BODY_LEFT_OFFSET;
                        int tRight = target.getX() + BODY_RIGHT_OFFSET;
                        int tTop = target.getY() + BODY_TOP_OFFSET;
                        int tBottom = target.getY() + BODY_BOTTOM_OFFSET;

                        if (pLeft <= tRight && pRight >= tLeft && pTop <= tBottom && pBottom >= tTop) {
                            target.triggerHitBlink(DEFAULT_HIT_BLINK_MS);
                            projectile.setFinished(true);
                            hitDetected = true;
                            break;
                        }
                    }
                }
            }

            if (!projectile.isFinished()) {
                if (projectile.getX() + projectile.getWidth() < 0
                        || projectile.getX() > screenW
                        || projectile.getY() + projectile.getHeight() < 0
                        || projectile.getY() > screenH) {
                    projectile.setFinished(true);
                }
            }
        }
    }

    /**
     * Mengecek dan menerapkan efek terkena serangan melee dari {@code attacker}
     * ke target yang berada di dalam jangkauan 1-1.5 tile di depan arah hadapnya.
     *
     * @param attacker karakter penyerang
     * @param targets  daftar kandidat target (misalnya NPC)
     * @return jumlah target yang terkena serangan
     */
    public int resolveMeleeAttack(Character attacker, List<Character> targets) {
        if (attacker == null || targets == null || targets.isEmpty()) {
            return 0;
        }

        // Hitung kotak jangkauan tebasan di depan arah hadap penyerang
        int hitLeft = attacker.isFacingLeft() ? attacker.getX() : attacker.getX() + FOOT_LEFT_OFFSET;
        int hitRight = attacker.isFacingLeft() ? attacker.getX() + FOOT_RIGHT_OFFSET : attacker.getX() + 96;
        int hitTop = attacker.getY() + 32;
        int hitBottom = attacker.getY() + 94;

        int hits = 0;
        for (Character target : targets) {
            if (target == null || target == attacker) {
                continue;
            }

            // Ambil kotak tumpuan kaki target untuk pengecekan irisan serangan
            int tLeft = target.getX() + FOOT_LEFT_OFFSET;
            int tRight = target.getX() + FOOT_RIGHT_OFFSET;
            int tTop = target.getY() + FOOT_TOP_OFFSET;
            int tBottom = target.getY() + FOOT_BOTTOM_OFFSET;

            if (hitLeft <= tRight && hitRight >= tLeft && hitTop <= tBottom && hitBottom >= tTop) {
                target.triggerHitBlink(DEFAULT_HIT_BLINK_MS);
                hits++;
            }
        }
        return hits;
    }
}
