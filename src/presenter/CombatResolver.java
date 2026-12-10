/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : CombatResolver.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Layanan presenter untuk menyelesaikan aksi combat (3 hit kill),
             tembakan panah parabola Archer -> Domba Burning + efek api Fire_02,
             heal Monk -> Domba Normal + efek Heal, serta pembaruan siklus terbakar.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import model.Faction;
import model.GameConfig;
import model.GameState;
import model.Projectile;
import model.Sheep;
import model.TiledMap;
import model.Unit;
import model.UnitRole;
import model.UnitState;
import model.VisualEffect;

import java.util.List;

/**
 * Layanan penyelesaian aksi combat dan status efek di arena, mencakup penentuan tick
 * pemicu aksi, serangan melee Warrior (3 hit kill), lemparan dinamit parabola Archer
 * yang membakar domba, penyembuhan domba oleh Monk, serta hitung mundur durasi terbakar.
 */
public class CombatResolver {
    /** Ukuran piksel sprite proyektil dinamit. */
    private static final int DYNAMITE_SIZE = 38;
    /** Jumlah frame animasi proyektil dinamit. */
    private static final int DYNAMITE_FRAME_COUNT = 6;
    /** Jumlah frame animasi efek api Fire_02 pada domba terbakar. */
    private static final int FIRE_FRAME_COUNT = 10;
    /** Ukuran piksel efek api Fire_02. */
    private static final int FIRE_SIZE = 40;
    /** Jumlah frame animasi efek penyembuhan Monk. */
    private static final int HEAL_EFFECT_FRAMES = 11;
    /** Jumlah frame animasi efek kematian unit. */
    private static final int DEATH_FX_FRAMES = 4;
    /** Durasi kedipan putih default saat unit terkena serangan (ms). */
    private static final int DEFAULT_HIT_BLINK_MS = 600;
    /** Tick animasi saat Archer melepaskan lemparan dinamit. */
    private static final int THROW_RELEASE_TICK = 2;
    /** Tick animasi saat Warrior musuh memukul dengan obor. */
    private static final int TORCH_STRIKE_TICK = 3;
    /** Tick animasi saat Monk memicu penyembuhan domba. */
    private static final int MONK_HEAL_TRIGGER_TICK = 5;

    /** Pengelola pemutaran audio game (opsional). */
    private SoundManager soundManager;

    /**
     * Menghubungkan pengelola audio untuk memicu sound effect combat.
     *
     * @param soundManager instance {@link SoundManager}
     */
    public void setSoundManager(SoundManager soundManager) {
        this.soundManager = soundManager;
    }

    /**
     * Menentukan tick keberapa aksi utama unit memicu dampak (serangan, lemparan, atau heal).
     *
     * @param unit unit pelaku aksi
     * @return indeks tick pemicu efek aksi
     */
    public int getActionTriggerTick(Unit unit) {
        if (unit == null) return 0;
        if (unit.getRole() == UnitRole.ARCHER) {
            return Math.min(THROW_RELEASE_TICK, Math.max(0, unit.getTotalFrames() - 2));
        }
        if (unit.getRole() == UnitRole.MONK) {
            return Math.min(MONK_HEAL_TRIGGER_TICK, Math.max(0, unit.getTotalFrames() - 2));
        }
        if (unit.getRole() == UnitRole.WARRIOR && unit.getFaction() == Faction.ENEMY) {
            return Math.min(TORCH_STRIKE_TICK, Math.max(0, unit.getTotalFrames() - 2));
        }
        return (unit.getTotalFrames() >= 2) ? 1 : 0;
    }

    /**
     * Mengeksekusi efek aksi unit pada tick puncak animasi (ATTACK atau HEAL).
     *
     * @param actor         unit pelaku aksi
     * @param state         state permainan aktif
     * @param map           peta tile permainan
     * @param effectManager pengelola efek visual aktif
     * @param scoreService  layanan pembaruan skor
     */
    public void executeActionEffect(Unit actor, GameState state, TiledMap map,
                                    EffectManager effectManager, ScoreService scoreService) {
        if (actor == null || !actor.isAlive() || state == null || map == null) return;

        int tw = (map.getTileWidth() > 0) ? map.getTileWidth() : 32;
        int th = (map.getTileHeight() > 0) ? map.getTileHeight() : 32;

        // Archer Musuh: meluncurkan proyektil parabola ke domba NORMAL dalam jangkauan & layer yang sama
        if (actor.getRole() == UnitRole.ARCHER) {
            Sheep target = actor.getTargetSheep();
            int archerRange = GameConfig.getInt("rts.unit.archerRangeTiles", 3);
            if (target != null && target.isNormal()
                    && isSameLayer(map, actor.getTileCol(tw), actor.getTileRow(th), target.getTileCol(), target.getTileRow())
                    && isWithinRange(actor.getTileCol(tw), actor.getTileRow(th), target.getTileCol(), target.getTileRow(), archerRange)) {
                spawnTargetedArrow(actor, target, effectManager);
            }
            return;
        }

        // Monk Player: memadamkan dan menyembuhkan domba BURNING pada jarak jangkauan heal
        if (actor.getRole() == UnitRole.MONK) {
            Sheep target = actor.getTargetSheep();
            if (target != null && target.isBurning()
                    && isSameLayer(map, actor.getTileCol(tw), actor.getTileRow(th), target.getTileCol(), target.getTileRow())) {
                int dist = chebyshev(actor.getTileCol(tw), actor.getTileRow(th), target.getTileCol(), target.getTileRow());
                int range = GameConfig.getInt("rts.unit.monkRangeTiles", 1);
                if (dist <= range) {
                    healSheep(target, state, effectManager, scoreService);
                }
            }
            return;
        }

        // Unit Warrior (Player maupun Enemy): 3 hit untuk membunuh target pada layer & jarak piksel melee yang valid
        Unit target = actor.getTargetUnit();
        if (target != null && target.isAlive() && target.getFaction() != actor.getFaction()
                && isSameLayer(map, actor.getTileCol(tw), actor.getTileRow(th), target.getTileCol(tw), target.getTileRow(th))) {
            int dist = chebyshev(actor.getTileCol(tw), actor.getTileRow(th),
                target.getTileCol(tw), target.getTileRow(th));
            int range = GameConfig.getInt("rts.unit.warriorRangeTiles", 1);
            int meleeReachPx = GameConfig.getInt("rts.unit.meleeReachPx", 40);
            double footDistPx = Math.hypot(actor.getX() - target.getX(), actor.getY() - target.getY());
            if (dist <= range && footDistPx <= meleeReachPx) {
                int damage = GameConfig.getInt("rts.unit.damagePerHit", 1);
                int blinkMs = GameConfig.getInt("rts.combat.hitBlinkMs", DEFAULT_HIT_BLINK_MS);
                target.takeDamage(damage);
                target.triggerHitBlink(blinkMs);

                if (!target.isAlive()) {
                    handleUnitDeath(target, state, effectManager, scoreService);
                } else {
                    redirectEnemyAggroOnHit(actor, target);
                }
            }
        }
    }

    /**
     * Mengalihkan fokus attacker musuh (Torch/Warrior) ke unit Player yang menyerangnya.
     * Selama penyerang tersebut masih hidup, musuh akan melawannya terlebih dahulu;
     * setelah selesai, AI akan mengarahkannya kembali ke Monk terdekat.
     */
    private void redirectEnemyAggroOnHit(Unit attacker, Unit victim) {
        if (attacker == null || victim == null || !attacker.isAlive() || !victim.isAlive()) {
            return;
        }
        if (victim.getFaction() != Faction.ENEMY || victim.getRole() != UnitRole.WARRIOR) {
            return;
        }
        if (attacker.getFaction() != Faction.PLAYER) {
            return;
        }

        Unit currentTarget = victim.getTargetUnit();
        // Alihkan fokus jika musuh belum mengunci penyerang Player Warrior lain yang masih hidup
        if (currentTarget != attacker
                && (currentTarget == null || currentTarget.getRole() != UnitRole.WARRIOR || !currentTarget.isAlive())) {
            victim.setTargetUnit(attacker);
            victim.setTargetSheep(null);
            victim.clearNavigation();
            victim.setActionTicks(0);
            victim.setHitAppliedThisAction(false);
            victim.setUnitState(UnitState.MOVE_TO_TARGET);
            victim.setAction("IDLE");
        }
    }

    /**
     * Memunculkan proyektil panah dengan lintasan parabola jarak pendek dari busur {@code shooter}
     * tepat menuju domba {@code target}.
     *
     * @param shooter       unit Archer penembak
     * @param target        domba target tembakan
     * @param effectManager pengelola efek visual aktif
     * @return objek {@link Projectile} yang di-spawn, atau {@code null} jika parameter tidak valid
     */
    public Projectile spawnTargetedArrow(Unit shooter, Sheep target, EffectManager effectManager) {
        if (shooter == null || target == null || effectManager == null) return null;

        boolean facingLeft = target.getX() + 32 < shooter.getX() + 48;
        shooter.setFacingLeft(facingLeft);

        int spawnX = facingLeft ? shooter.getX() + 12 : shooter.getX() + 52;
        int spawnY = shooter.getY() + 28;
        int targetAimX = target.getX() + 16;
        int targetAimY = target.getY() + 16;

        // Hitung komponen kecepatan horizontal dan vertikal awal agar lintasan parabola tepat mendarat di target
        double dx = targetAimX - spawnX;
        double dy = targetAimY - spawnY;
        double dist = Math.hypot(dx, dy);
        int maxArrowDistPx = GameConfig.getInt("rts.unit.archerArrowMaxDistancePx", 128);
        int flightTicks = (int) Math.max(4, Math.min(8, Math.round(dist / 16.0)));
        double gravity = 1.25;
        double vx = dx / flightTicks;
        double vy0 = (dy - 0.5 * gravity * flightTicks * (flightTicks + 1)) / flightTicks;

        int groundY = Math.max(spawnY, targetAimY) + 12;
        String projectileSprite = GameConfig.get("game.dynamite");
        Projectile dynamite = new Projectile(
            spawnX, spawnY,
            DYNAMITE_SIZE, DYNAMITE_SIZE,
            DYNAMITE_FRAME_COUNT,
            vx, vy0, gravity,
            maxArrowDistPx,
            groundY,
            Math.max(shooter.getY() + 64, target.getFootY()),
            facingLeft,
            projectileSprite,
            shooter
        );
        dynamite.setTargetSheep(target);
        dynamite.setRemainingFlightTicks(flightTicks);
        effectManager.addEffect(dynamite);
        return dynamite;
    }

    /**
     * Memperbarui pergerakan panah; saat tiba di target domba normal -> domba menjadi Burning + efek Fire_02.
     *
     * @param state         state permainan aktif
     * @param effectManager pengelola efek visual aktif
     */
    public void updateProjectiles(GameState state, EffectManager effectManager) {
        if (state == null || effectManager == null) return;

        int burnDurationMs = GameConfig.getInt("rts.sheep.burnDurationMs", 10000);
        for (VisualEffect ef : effectManager.getEffects()) {
            if (!(ef instanceof Projectile)) continue;
            Projectile p = (Projectile) ef;
            if (p.isFinished()) continue;

            p.advanceStep();
            Sheep target = p.getTargetSheep();
            if (target == null) continue;

            if (target.isGone()) {
                p.setFinished(true);
                continue;
            }

            // Saat waktu terbang habis atau panah turun menyentuh area badan domba target
            boolean reachedTicks = p.isFinished() || p.getRemainingFlightTicks() == 0;
            int arrowCx = p.getX() + (p.getWidth() / 2);
            int arrowCy = p.getY() + (p.getHeight() / 2);
            int sheepCx = target.getX() + 32;
            int sheepCy = target.getY() + 32;
            boolean closeOnDescent = (p.getVy() > 0) && Math.hypot(arrowCx - sheepCx, arrowCy - sheepCy) <= 22.0;

            if (reachedTicks || closeOnDescent) {
                p.setFinished(true);
                if (soundManager != null) {
                    soundManager.playSfx(SoundType.BOMB);
                }
                if (target.isNormal()) {
                    igniteSheep(target, burnDurationMs, effectManager);
                }
            }
        }
    }

    /**
     * Membakar domba menjadi state BURNING dan menampilkan efek api Fire_02.
     *
     * @param sheep          domba target yang terbakar
     * @param burnDurationMs durasi status terbakar sebelum domba hilang (ms)
     * @param effectManager  pengelola efek visual aktif
     */
    public void igniteSheep(Sheep sheep, int burnDurationMs, EffectManager effectManager) {
        if (sheep == null || !sheep.isNormal()) return;
        sheep.ignite(burnDurationMs);
        if (soundManager != null) {
            soundManager.playSfx(SoundType.FIRE);
        }

        if (effectManager != null && sheep.getFireEffect() == null) {
            String firePath = GameConfig.get("game.fire2");
            VisualEffect fire = new VisualEffect(
                sheep.getX() + 12,
                sheep.getY() + 2,
                FIRE_SIZE, FIRE_SIZE,
                FIRE_FRAME_COUNT, 100, true, firePath
            );
            sheep.setFireEffect(fire);
            effectManager.addEffect(fire);
        }
    }

    /**
     * Menyembuhkan domba yang sedang terbakar kembali menjadi NORMAL + memunculkan Heal_Effect.
     *
     * @param sheep         domba yang disembuhkan
     * @param state         state permainan aktif
     * @param effectManager pengelola efek visual aktif
     * @param scoreService  layanan penambahan skor penyembuhan
     */
    public void healSheep(Sheep sheep, GameState state, EffectManager effectManager, ScoreService scoreService) {
        if (sheep == null || !sheep.isBurning()) return;
        sheep.extinguishAndHeal();
        if (soundManager != null) {
            soundManager.playSfx(SoundType.HEAL);
        }
        if (state != null) {
            state.clearSheepReferences(sheep);
        }
        if (effectManager != null) {
            String healPath = GameConfig.get("game.monkHealEffect");
            VisualEffect healFx = new VisualEffect(
                sheep.getX() - 16,
                sheep.getY() - 16,
                96, 96,
                HEAL_EFFECT_FRAMES, 80, false, healPath
            );
            effectManager.addEffect(healFx);
        }
        if (scoreService != null && state != null) {
            scoreService.onSheepHealed(state);
        }
    }

    /**
     * Memperbarui seluruh domba: hitung mundur burnTimer pada domba Burning,
     * hapus efek api dan keluarkan dari map jika durasi habis (Gone).
     *
     * @param state   state permainan aktif
     * @param deltaMs waktu berlalu sejak tick terakhir (ms)
     */
    public void updateBurningSheep(GameState state, int deltaMs) {
        if (state == null || deltaMs <= 0) return;

        for (Sheep sheep : state.getSheepList()) {
            if (sheep == null) continue;
            if (sheep.isBurning()) {
                int remaining = sheep.getBurnTimerMs() - deltaMs;
                sheep.setBurnTimerMs(remaining);
                if (sheep.getFireEffect() != null) {
                    sheep.getFireEffect().setX(sheep.getX() + 12);
                    sheep.getFireEffect().setY(sheep.getY() + 2);
                }
                if (remaining <= 0) {
                    sheep.markGone();
                    state.removeSheep(sheep);
                    int respawnDelayMs = Spawner.computeEffectiveSheepDeathRespawnDelayMs(state);
                    state.queueSheepReplacement(respawnDelayMs);
                }
            }
        }
    }

    /**
     * Menangani kematian unit: menandai status mati, membersihkan referensi target dari unit lain,
     * menghapus dari daftar unit aktif, memunculkan efek kematian, dan memberi skor bila musuh terbunuh.
     *
     * @param deadUnit      unit yang baru mati
     * @param state         state permainan aktif
     * @param effectManager pengelola efek visual aktif
     * @param scoreService  layanan pembaruan skor
     */
    private void handleUnitDeath(Unit deadUnit, GameState state, EffectManager effectManager, ScoreService scoreService) {
        if (deadUnit == null || state == null) return;
        deadUnit.markDead();
        state.clearTargetReferences(deadUnit);
        state.removeUnit(deadUnit);

        if (effectManager != null) {
            // Placeholder efek kematian dari asset yang tersedia jika belum ada sprite death khusus unit
            String healPath = GameConfig.get("game.fire2");
            VisualEffect deathFx = new VisualEffect(
                deadUnit.getX() + 32,
                deadUnit.getY() + 32,
                36, 36,
                DEATH_FX_FRAMES, 80, false, healPath
            );
            effectManager.addEffect(deathFx);
        }

        if (deadUnit.getFaction() == model.Faction.ENEMY && scoreService != null) {
            scoreService.onEnemyKilled(state);
        }
    }

    /**
     * Memeriksa apakah dua koordinat tile berada pada layer elevasi yang sama
     * atau salah satunya merupakan tile penghubung {@link TiledMap#REGION_CONNECT}.
     *
     * @param map peta tile permainan
     * @param c1  kolom tile pertama
     * @param r1  baris tile pertama
     * @param c2  kolom tile kedua
     * @param r2  baris tile kedua
     * @return true jika kedua tile kompatibel dalam layer/region yang sama
     */
    private boolean isSameLayer(TiledMap map, int c1, int r1, int c2, int r2) {
        if (map == null || !map.hasWalkableLayer()) {
            return true;
        }
        int reg1 = map.getTileRegion(c1, r1);
        int reg2 = map.getTileRegion(c2, r2);
        if (reg1 == TiledMap.REGION_NONE || reg2 == TiledMap.REGION_NONE) {
            return false;
        }
        return reg1 == reg2 || reg1 == TiledMap.REGION_CONNECT || reg2 == TiledMap.REGION_CONNECT;
    }

    /**
     * Memeriksa apakah dua tile berada dalam jarak serang {@code rangeTiles}
     * (Chebyshev untuk jarak <= 1, radius Euclidean untuk jarak > 1).
     *
     * @param c1         kolom tile pertama
     * @param r1         baris tile pertama
     * @param c2         kolom tile kedua
     * @param r2         baris tile kedua
     * @param rangeTiles batas jarak maksimum dalam satuan tile
     * @return true jika masih berada dalam jangkauan
     */
    private boolean isWithinRange(int c1, int r1, int c2, int r2, int rangeTiles) {
        int dc = Math.abs(c1 - c2);
        int dr = Math.abs(r1 - r2);
        if (rangeTiles <= 1) {
            return Math.max(dc, dr) <= rangeTiles;
        }
        return (dc * dc + dr * dr) <= (rangeTiles * rangeTiles);
    }

    /**
     * Menghitung jarak Chebyshev (maksimum selisih kolom dan baris) antara dua tile.
     *
     * @param c1 kolom tile pertama
     * @param r1 baris tile pertama
     * @param c2 kolom tile kedua
     * @param r2 baris tile kedua
     * @return jarak Chebyshev dalam satuan tile
     */
    private int chebyshev(int c1, int r1, int c2, int r2) {
        return Math.max(Math.abs(c1 - c2), Math.abs(r1 - r2));
    }
}
