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

import model.Character;

import java.util.List;

public class CombatManager {
    public static final int DEFAULT_HIT_BLINK_MS = 600; // Durasi total kedap-kedip saat target terkena pukulan (ms)

    // Offset hitbox tumpuan kaki target (konsisten dengan CollisionManager & TiledMap)
    private static final int FOOT_LEFT_OFFSET = 40;
    private static final int FOOT_RIGHT_OFFSET = 56;
    private static final int FOOT_TOP_OFFSET = 60;
    private static final int FOOT_BOTTOM_OFFSET = 66;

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
