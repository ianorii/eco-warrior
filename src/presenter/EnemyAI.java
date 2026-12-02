/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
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

public class EnemyAI {

    /**
     * Mengevaluasi target & menjalankan state machine seluruh unit hidup setiap tick.
     */
    public void updateUnits(GameState state, TiledMap map, PathfindingService pathfinder,
                            CombatResolver combatResolver, EffectManager effectManager,
                            ScoreService scoreService, int deltaMs) {
        if (state == null || map == null || !state.isRunning()) return;

        int tw = (map.getTileWidth() > 0) ? map.getTileWidth() : 32;
        int th = (map.getTileHeight() > 0) ? map.getTileHeight() : 32;
        int moveSpeed = GameConfig.getInt("rts.unit.moveSpeedPx", 6);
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

            validateUnitTarget(unit);

            if (unit.isIdle()) {
                assignIdleDecision(unit, state, pathfinder, tw, th, meleeReachPx);
            }

            UnitState unitState = unit.getUnitState();
            if (unitState == UnitState.MOVE_TO_TARGET) {
                handleMoveState(unit, allUnits, pathfinder, tw, th, moveSpeed,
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

    private void validateUnitTarget(Unit unit) {
        if (unit.getUnitState() == UnitState.IDLE) return;

        if (unit.getRole() == UnitRole.ARCHER && unit.getFaction() == Faction.ENEMY) {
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

    private void assignIdleDecision(Unit unit, GameState state, PathfindingService pathfinder, int tw, int th, int meleeReachPx) {
        if (unit.getFaction() == Faction.ENEMY) {
            if (unit.getRole() == UnitRole.ARCHER) {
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
                Unit target = findNearestEnemyFactionUnit(unit, state.getUnits(), Faction.PLAYER, tw, th);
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

    private Sheep findBestNormalSheepForArcher(Unit archer, GameState state, int tw, int th) {
        Set<Sheep> targetedByOtherArchers = new HashSet<>();
        for (Unit u : state.getUnits()) {
            if (u != null && u != archer && u.isAlive()
                    && u.getFaction() == Faction.ENEMY && u.getRole() == UnitRole.ARCHER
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

    private Unit findNearestEnemyFactionUnit(Unit self, List<Unit> units, Faction targetFaction, int tw, int th) {
        int sc = self.getTileCol(tw);
        int sr = self.getTileRow(th);
        Unit best = null;
        int bestDist = Integer.MAX_VALUE;
        for (Unit other : units) {
            if (other == null || !other.isAlive() || other.getFaction() != targetFaction) continue;
            int dist = Math.abs(other.getTileCol(tw) - sc) + Math.abs(other.getTileRow(th) - sr);
            if (dist < bestDist) {
                bestDist = dist;
                best = other;
            }
        }
        return best;
    }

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

        if (!unit.isHitAppliedThisAction() && unit.getActionTicks() >= triggerTick) {
            combatResolver.executeActionEffect(unit, state, map, effectManager, scoreService);
            unit.setHitAppliedThisAction(true);
        }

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

    private void startUnitAction(Unit unit) {
        unit.performPrimaryAction();
        unit.setActionTicks(0);
        unit.setHitAppliedThisAction(false);
        unit.setUnitState(unit.getRole() == UnitRole.MONK ? UnitState.HEAL : UnitState.ATTACK);
    }

    private int[] resolveTargetTile(Unit unit, int tw, int th) {
        if (unit.getTargetSheep() != null) {
            return new int[]{unit.getTargetSheep().getTileCol(), unit.getTargetSheep().getTileRow()};
        }
        if (unit.getTargetUnit() != null) {
            return new int[]{unit.getTargetUnit().getTileCol(tw), unit.getTargetUnit().getTileRow(th)};
        }
        return null;
    }

    private int getRangeForUnit(Unit unit, int archerRange, int warriorRange, int monkRange) {
        if (unit.getRole() == UnitRole.ARCHER) return archerRange;
        if (unit.getRole() == UnitRole.MONK) return monkRange;
        return warriorRange;
    }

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
