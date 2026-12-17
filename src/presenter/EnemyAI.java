/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Island
Filename   : EnemyAI.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Layanan presenter yang mengendalikan AI kubu Musuh (Archer & Warrior),
             auto-attack Warrior Player yang idle pada musuh bersebelahan,
             serta eksekusi state machine unit (Idle -> MoveToTarget -> Attack/Heal).
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import model.Faction;
import model.GameConfig;
import model.GameState;
import model.Sheep;
import model.TiledMap;
import model.Unit;
import model.UnitRole;
import model.UnitState;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Pengendali AI seluruh unit kubu Musuh (Archer & Warrior) serta respons otomatis
 * Warrior Player yang idle saat bersebelahan dengan musuh, menggunakan siklus
 * state machine ({@code IDLE -> MOVE_TO_TARGET -> ATTACK/HEAL}).
 */
public class EnemyAI {
    /** Pengelola pemutaran audio game (opsional). */
    private SoundManager soundManager;

    /**
     * Menghubungkan pengelola audio untuk memicu sound effect saat unit mengayunkan serangan.
     *
     * @param soundManager instance {@link SoundManager}
     */
    public void setSoundManager(SoundManager soundManager) {
        this.soundManager = soundManager;
    }

    /**
     * Mengevaluasi target dan menjalankan state machine seluruh unit hidup setiap tick.
     *
     * @param state          state permainan aktif
     * @param map            peta tile permainan
     * @param pathfinder     layanan pathfinding A*
     * @param combatResolver layanan penyelesaian combat & proyektil
     * @param effectManager  pengelola efek visual aktif
     * @param scoreService   layanan pembaruan skor
     * @param deltaMs        waktu berlalu sejak tick terakhir (ms)
     */
    public void updateUnits(GameState state, TiledMap map, PathfindingService pathfinder,
                            CombatResolver combatResolver, EffectManager effectManager,
                            ScoreService scoreService, int deltaMs) {
        if (state == null || map == null || !state.isRunning()) return;

        int tw = (map.getTileWidth() > 0) ? map.getTileWidth() : 32;
        int th = (map.getTileHeight() > 0) ? map.getTileHeight() : 32;
        int baseMoveSpeed = Math.max(1, GameConfig.getInt("rts.unit.moveSpeedPx", 6) / 2);
        int attackCooldown = GameConfig.getInt("rts.unit.attackCooldownMs", 1000);
        int healCooldown = GameConfig.getInt("rts.unit.healCooldownMs", 1200);
        int archerRange = GameConfig.getInt("rts.unit.archerRangeTiles", 3);
        int warriorRange = GameConfig.getInt("rts.unit.warriorRangeTiles", 1);
        int monkRange = GameConfig.getInt("rts.unit.monkRangeTiles", 1);
        int meleeReachPx = GameConfig.getInt("rts.unit.meleeReachPx", 40);

        List<Unit> allUnits = state.getUnits();

        for (Unit unit : allUnits) {
            if (unit == null || !unit.isAlive()) continue;

            // Kurangi cooldown unit
            if (unit.getCooldownTimerMs() > 0) {
                unit.setCooldownTimerMs(unit.getCooldownTimerMs() - deltaMs);
            }

            // Pastikan target masih valid (hidup/status sesuai), lalu tentukan aksi bila unit idle
            validateUnitTarget(unit);

            if (unit.isIdle()) {
                assignIdleDecision(unit, state, pathfinder, tw, th, meleeReachPx);
            }

            // Torch (Warrior musuh) selalu menargetkan unit Player terdekat (Warrior atau Monk)
            if (unit.getFaction() == Faction.ENEMY && unit.getRole() == UnitRole.WARRIOR
                    && unit.getUnitState() == UnitState.MOVE_TO_TARGET) {
                Unit nearestPlayer = findTargetForEnemyWarrior(unit, allUnits, tw, th);
                if (nearestPlayer != null && nearestPlayer != unit.getTargetUnit()) {
                    unit.setTargetUnit(nearestPlayer);
                    unit.clearNavigation();
                }
            }

            // Jalankan perilaku sesuai state unit saat ini
            UnitState unitState = unit.getUnitState();
            if (unitState == UnitState.MOVE_TO_TARGET) {
                int unitSpeed = (unit.getRole() == UnitRole.WARRIOR && unit.getFaction() == Faction.PLAYER)
                    ? baseMoveSpeed + 1
                    : baseMoveSpeed;
                if (unit.isHitSlowed()) {
                    unitSpeed = Math.max(1, unitSpeed / 2);
                }
                handleMoveState(unit, allUnits, pathfinder, tw, th, unitSpeed,
                    archerRange, warriorRange, monkRange, meleeReachPx);
            } else if (unitState == UnitState.ATTACK || unitState == UnitState.HEAL) {
                handleActionState(unit, state, map, combatResolver, effectManager, scoreService,
                    tw, th, attackCooldown, healCooldown, archerRange, warriorRange, monkRange);
            } else {
                unit.setAction("IDLE");
            }

            unit.update(deltaMs);
        }
    }

    /**
     * Memvalidasi bahwa target yang sedang dikunci unit masih layak (domba Normal untuk Archer,
     * domba Burning untuk Monk, atau unit hidup untuk Warrior); jika tidak, kembalikan ke IDLE.
     *
     * @param unit unit yang diperiksa targetnya
     */
    private void validateUnitTarget(Unit unit) {
        if (unit.getUnitState() == UnitState.IDLE) return;

        if (unit.getRole() == UnitRole.TNT && unit.getFaction() == Faction.ENEMY) {
            Sheep s = unit.getTargetSheep();
            if (s == null || !s.isNormal()) {
                unit.clearTargetsAndReturnIdle();
            }
            return;
        }

        if (unit.getRole() == UnitRole.MONK && unit.getFaction() == Faction.PLAYER) {
            Sheep s = unit.getTargetSheep();
            if (s == null || !s.isBurning()) {
                unit.clearTargetsAndReturnIdle();
            }
            return;
        }

        Unit target = unit.getTargetUnit();
        if (target == null || !target.isAlive()) {
            unit.clearTargetsAndReturnIdle();
        }
    }

    /**
     * Menetapkan keputusan target otomatis untuk unit yang sedang IDLE:
     * Archer musuh membidik domba Normal (setelah masa tenggang awal),
     * Warrior musuh mengejar unit Player terdekat, dan Warrior Player menyerang musuh bersebelahan.
     *
     * @param unit         unit yang berstatus IDLE
     * @param state        state permainan aktif
     * @param pathfinder   layanan pathfinding A*
     * @param tw           lebar tile dalam piksel
     * @param th           tinggi tile dalam piksel
     * @param meleeReachPx jangkauan pukul melee dalam piksel
     */
    private void assignIdleDecision(Unit unit, GameState state, PathfindingService pathfinder, int tw, int th, int meleeReachPx) {
        if (unit.getFaction() == Faction.ENEMY) {
            if (unit.getRole() == UnitRole.TNT) {
                // Beri masa tenggang awal sebelum Archer musuh mulai membidik domba
                int initialGraceMs = GameConfig.getInt("rts.enemy.initialGraceMs", 4000);
                if (state.getElapsedTimeMs() < initialGraceMs) {
                    return;
                }
                Sheep target = findBestNormalSheepForArcher(unit, state, tw, th);
                if (target != null) {
                    unit.setTargetSheep(target);
                    unit.setUnitState(UnitState.MOVE_TO_TARGET);
                }
            } else if (unit.getRole() == UnitRole.WARRIOR) {
                Unit target = findTargetForEnemyWarrior(unit, state.getUnits(), tw, th);
                if (target != null) {
                    unit.setTargetUnit(target);
                    unit.setUnitState(UnitState.MOVE_TO_TARGET);
                }
            }
            return;
        }

        // Player Warrior yang idle otomatis menyerang musuh yang berdiri tepat di jarak tempur melee
        if (unit.getRole() == UnitRole.WARRIOR) {
            Unit adjacentEnemy = findAdjacentOpponent(unit, state.getUnits(), Faction.ENEMY, pathfinder, meleeReachPx);
            if (adjacentEnemy != null) {
                unit.setTargetUnit(adjacentEnemy);
                unit.setUnitState(UnitState.MOVE_TO_TARGET);
            }
        }
        // Player Monk yang idle tidak bergerak sendiri (menunggu perintah tap pemain)
    }

    /**
     * Memilih domba berstatus NORMAL terdekat untuk Archer musuh dengan memprioritaskan
     * domba yang belum dibidik oleh Archer lain agar serangan tersebar merata.
     *
     * @param archer unit Archer musuh pencari target
     * @param state  state permainan aktif
     * @param tw     lebar tile dalam piksel
     * @param th     tinggi tile dalam piksel
     * @return domba target terbaik, atau {@code null} jika tidak ada domba Normal
     */
    private Sheep findBestNormalSheepForArcher(Unit archer, GameState state, int tw, int th) {
        // Kumpulkan domba yang sudah menjadi target Archer lain agar tidak menumpuk di satu domba
        Set<Sheep> targetedByOtherArchers = new HashSet<>();
        for (Unit u : state.getUnits()) {
            if (u != null && u != archer && u.isAlive()
                    && u.getFaction() == Faction.ENEMY && u.getRole() == UnitRole.TNT
                    && u.getTargetSheep() != null) {
                targetedByOtherArchers.add(u.getTargetSheep());
            }
        }

        int ac = archer.getTileCol(tw);
        int ar = archer.getTileRow(th);

        Sheep bestUntargeted = null;
        int bestUntargetedDist = Integer.MAX_VALUE;
        Sheep bestFallback = null;
        int bestFallbackDist = Integer.MAX_VALUE;

        for (Sheep s : state.getSheepList()) {
            if (s == null || !s.isNormal()) continue;
            int dist = Math.abs(s.getTileCol() - ac) + Math.abs(s.getTileRow() - ar);
            if (!targetedByOtherArchers.contains(s) && dist < bestUntargetedDist) {
                bestUntargetedDist = dist;
                bestUntargeted = s;
            }
            if (dist < bestFallbackDist) {
                bestFallbackDist = dist;
                bestFallback = s;
            }
        }
        return (bestUntargeted != null) ? bestUntargeted : bestFallback;
    }

    /**
     * Mencari unit Player hidup terdekat (Warrior atau Monk) untuk diserang oleh Torch (Warrior musuh).
     *
     * @param self  unit Torch musuh pencari target
     * @param units daftar seluruh unit di arena
     * @param tw    lebar tile dalam piksel
     * @param th    tinggi tile dalam piksel
     * @return unit Player terdekat, atau {@code null} jika tidak ada unit Player hidup
     */
    private Unit findTargetForEnemyWarrior(Unit self, List<Unit> units, int tw, int th) {
        int sc = self.getTileCol(tw);
        int sr = self.getTileRow(th);
        Unit nearestPlayer = null;
        int bestDist = Integer.MAX_VALUE;

        for (Unit other : units) {
            if (other == null || !other.isAlive() || other.getFaction() != Faction.PLAYER) continue;
            int dist = Math.abs(other.getTileCol(tw) - sc) + Math.abs(other.getTileRow(th) - sr);
            if (dist < bestDist) {
                bestDist = dist;
                nearestPlayer = other;
            }
        }
        return nearestPlayer;
    }

    /**
     * Mencari unit lawan yang sudah berada dalam jarak pukul melee untuk auto-attack.
     *
     * @param self          unit pencari target
     * @param units         daftar seluruh unit di arena
     * @param targetFaction faksi lawan yang dicari
     * @param pathfinder    layanan pathfinding untuk pengecekan jarak melee
     * @param meleeReachPx  jangkauan pukul melee dalam piksel
     * @return unit lawan yang berada dalam jangkauan melee, atau {@code null}
     */
    private Unit findAdjacentOpponent(Unit self, List<Unit> units, Faction targetFaction,
                                        PathfindingService pathfinder, int meleeReachPx) {
        for (Unit other : units) {
            if (other == null || !other.isAlive() || other.getFaction() != targetFaction) continue;
            if (pathfinder.isWithinMeleeReach(self, other, meleeReachPx)) {
                return other;
            }
        }
        return null;
    }

    /**
     * Mengelola state {@link UnitState#MOVE_TO_TARGET}: mengecek apakah target sudah masuk jangkauan
     * aksi (atau jarak melee piksel untuk Warrior), memulai aksi jika cooldown siap, atau
     * menghitung/mengikuti rute A* menuju area jangkauan target.
     *
     * @param unit         unit yang sedang bergerak
     * @param allUnits     daftar seluruh unit di arena
     * @param pathfinder   layanan pathfinding A*
     * @param tw           lebar tile dalam piksel
     * @param th           tinggi tile dalam piksel
     * @param moveSpeed    kecepatan gerak per tick (piksel)
     * @param archerRange  jarak aksi Archer (tile)
     * @param warriorRange jarak aksi Warrior (tile)
     * @param monkRange    jarak aksi Monk (tile)
     * @param meleeReachPx jangkauan pukul melee Warrior (piksel)
     */
    private void handleMoveState(Unit unit, List<Unit> allUnits, PathfindingService pathfinder,
                                 int tw, int th, int moveSpeed,
                                 int archerRange, int warriorRange, int monkRange, int meleeReachPx) {
        int[] targetTile = resolveTargetTile(unit, tw, th);
        if (targetTile == null) {
            unit.clearTargetsAndReturnIdle();
            return;
        }

        int range = getRangeForUnit(unit, archerRange, warriorRange, monkRange);
        int curCol = unit.getTileCol(tw);
        int curRow = unit.getTileRow(th);

        if (unit.getRole() == UnitRole.WARRIOR && unit.getTargetUnit() != null) {
            if (pathfinder.isWithinMeleeReach(unit, unit.getTargetUnit(), meleeReachPx)) {
                unit.clearNavigation();
                faceTargetTile(unit, targetTile[0], tw);
                if (unit.getCooldownTimerMs() <= 0) {
                    startUnitAction(unit);
                } else {
                    unit.setAction("IDLE");
                }
                return;
            }

            // Jika sudah bertetangga secara tile namun jarak piksel masih di luar jangkauan pukul,
            // kejar tile ortogonal atau rapatkan posisi piksel sebelum menyerang.
            if (pathfinder.isWithinActionRange(curCol, curRow, targetTile[0], targetTile[1], range)) {
                if (!pathfinder.isCardinalAdjacent(curCol, curRow, targetTile[0], targetTile[1])) {
                    if (unit.getPath().isEmpty()
                            || unit.getWaypointIdx() >= unit.getPath().size()
                            || unit.getGoalCol() != targetTile[0]
                            || unit.getGoalRow() != targetTile[1]) {
                        List<int[]> cardPath = pathfinder.findPathToRange(unit, curCol, curRow, targetTile[0], targetTile[1], range, allUnits);
                        if (!cardPath.isEmpty()) {
                            int[] end = cardPath.get(cardPath.size() - 1);
                            if (pathfinder.isCardinalAdjacent(end[0], end[1], targetTile[0], targetTile[1])) {
                                unit.setPath(cardPath);
                                unit.setWaypointIdx(0);
                                unit.setGoalCol(targetTile[0]);
                                unit.setGoalRow(targetTile[1]);
                                pathfinder.stepAlongPath(unit, moveSpeed, allUnits);
                                return;
                            }
                        }
                    } else {
                        pathfinder.stepAlongPath(unit, moveSpeed, allUnits);
                        return;
                    }
                }
                pathfinder.stepCloserToUnitPixels(unit, unit.getTargetUnit(), moveSpeed, allUnits);
                return;
            }
        } else if (pathfinder.isWithinActionRange(curCol, curRow, targetTile[0], targetTile[1], range)) {
            unit.clearNavigation();
            faceTargetTile(unit, targetTile[0], tw);
            if (unit.getCooldownTimerMs() <= 0) {
                startUnitAction(unit);
            } else {
                unit.setAction("IDLE");
            }
            return;
        }

        // Hitung ulang path A* bila belum punya path atau target berpindah tile
        if (unit.getPath().isEmpty()
                || unit.getWaypointIdx() >= unit.getPath().size()
                || unit.getGoalCol() != targetTile[0]
                || unit.getGoalRow() != targetTile[1]) {
            List<int[]> newPath = pathfinder.findPathToRange(unit, curCol, curRow, targetTile[0], targetTile[1], range, allUnits);
            unit.setPath(newPath);
            unit.setWaypointIdx(0);
            unit.setGoalCol(targetTile[0]);
            unit.setGoalRow(targetTile[1]);
        }

        pathfinder.stepAlongPath(unit, moveSpeed, allUnits);
    }

    /**
     * Mengelola state {@link UnitState#ATTACK} atau {@link UnitState#HEAL}: memutar hadap ke target,
     * memicu efek aksi tepat pada tick pemicu, dan mengatur cooldown serta evaluasi target setelah animasi selesai.
     *
     * @param unit           unit yang sedang beraksi
     * @param state          state permainan aktif
     * @param map            peta tile permainan
     * @param combatResolver layanan penyelesaian efek aksi
     * @param effectManager  pengelola efek visual aktif
     * @param scoreService   layanan pembaruan skor
     * @param tw             lebar tile dalam piksel
     * @param th             tinggi tile dalam piksel
     * @param attackCooldown durasi cooldown serangan (ms)
     * @param healCooldown   durasi cooldown penyembuhan (ms)
     * @param archerRange    jarak aksi Archer (tile)
     * @param warriorRange   jarak aksi Warrior (tile)
     * @param monkRange      jarak aksi Monk (tile)
     */
    private void handleActionState(Unit unit, GameState state, TiledMap map,
                                   CombatResolver combatResolver, EffectManager effectManager,
                                   ScoreService scoreService, int tw, int th,
                                   int attackCooldown, int healCooldown,
                                   int archerRange, int warriorRange, int monkRange) {
        int[] targetTile = resolveTargetTile(unit, tw, th);
        if (targetTile == null) {
            unit.clearTargetsAndReturnIdle();
            return;
        }

        faceTargetTile(unit, targetTile[0], tw);
        unit.setActionTicks(unit.getActionTicks() + 1);
        int triggerTick = combatResolver.getActionTriggerTick(unit);

        // Terapkan dampak aksi (damage/proyektil/heal) tepat sekali saat mencapai tick puncak animasi
        if (!unit.isHitAppliedThisAction() && unit.getActionTicks() >= triggerTick) {
            combatResolver.executeActionEffect(unit, state, map, effectManager, scoreService);
            unit.setHitAppliedThisAction(true);
        }

        // Akhiri siklus animasi aksi saat seluruh frame selesai diputar
        if (unit.getActionTicks() >= unit.getTotalFrames()) {
            int cd = (unit.getRole() == UnitRole.MONK) ? healCooldown : attackCooldown;
            unit.setCooldownTimerMs(cd);
            unit.setActionTicks(0);
            unit.setHitAppliedThisAction(false);

            // Re-evaluasi target pasca aksi
            validateUnitTarget(unit);
            if (unit.getUnitState() == UnitState.IDLE) {
                return;
            }
            // Warrior tetap mengejar/menyerang target yang sama sampai mati; Archer/Monk kembali evaluasi
            if (unit.getRole() == UnitRole.WARRIOR) {
                unit.setUnitState(UnitState.MOVE_TO_TARGET);
                unit.setAction("IDLE");
            } else {
                unit.clearTargetsAndReturnIdle();
            }
        }
    }

    /**
     * Memulai animasi aksi utama unit (ATTACK atau HEAL) dan mereset penghitung tick aksi.
     *
     * @param unit unit yang memulai aksi
     */
    private void startUnitAction(Unit unit) {
        unit.performPrimaryAction();
        if (soundManager != null && unit.getRole() == UnitRole.WARRIOR) {
            if (unit.getFaction() == Faction.PLAYER) {
                if ("ATTACK1".equals(unit.getActionName())) {
                    soundManager.playSfx(SoundType.SWORD_SLICE_1);
                } else if ("ATTACK2".equals(unit.getActionName())) {
                    soundManager.playSfx(SoundType.SWORD_SLICE_2);
                }
            } else if (unit.getFaction() == Faction.ENEMY) {
                soundManager.playSfx(SoundType.FIRE_SLICE);
            }
        }
        unit.setActionTicks(0);
        unit.setHitAppliedThisAction(false);
        unit.setUnitState(unit.getRole() == UnitRole.MONK ? UnitState.HEAL : UnitState.ATTACK);
    }

    /**
     * Mengambil koordinat tile [col, row] dari target aktif unit (domba atau unit lawan).
     *
     * @param unit unit pemilik target
     * @param tw   lebar tile dalam piksel
     * @param th   tinggi tile dalam piksel
     * @return array {@code [col, row]} target, atau {@code null} jika tidak memiliki target
     */
    private int[] resolveTargetTile(Unit unit, int tw, int th) {
        if (unit.getTargetSheep() != null) {
            return new int[]{unit.getTargetSheep().getTileCol(), unit.getTargetSheep().getTileRow()};
        }
        if (unit.getTargetUnit() != null) {
            return new int[]{unit.getTargetUnit().getTileCol(tw), unit.getTargetUnit().getTileRow(th)};
        }
        return null;
    }

    /**
     * Mengembalikan jarak aksi (dalam tile) sesuai peran unit.
     *
     * @param unit         unit yang diperiksa
     * @param archerRange  jangkauan Archer
     * @param warriorRange jangkauan Warrior
     * @param monkRange    jangkauan Monk
     * @return jarak aksi unit dalam satuan tile
     */
    private int getRangeForUnit(Unit unit, int archerRange, int warriorRange, int monkRange) {
        if (unit.getRole() == UnitRole.TNT) return archerRange;
        if (unit.getRole() == UnitRole.MONK) return monkRange;
        return warriorRange;
    }

    /**
     * Mengatur arah hadap sprite unit (kiri/kanan) menghadap kolom tile target.
     *
     * @param unit      unit yang diatur arahnya
     * @param targetCol kolom tile target
     * @param tw        lebar tile dalam piksel
     */
    private void faceTargetTile(Unit unit, int targetCol, int tw) {
        int unitCenterX = unit.getX() + 48;
        int targetCenterX = targetCol * tw + (tw / 2);
        if (targetCenterX < unitCenterX) {
            unit.setFacingLeft(true);
        } else if (targetCenterX > unitCenterX) {
            unit.setFacingLeft(false);
        }
    }
}
