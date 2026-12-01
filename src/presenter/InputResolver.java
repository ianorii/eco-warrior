/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : InputResolver.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Layanan presenter untuk menerjemahkan input tap tile pemain menjadi
             perintah ke unit Player terdekat (heal domba Burning oleh Monk atau
             serang musuh oleh Warrior), atau mengabaikan tap pada tile lain.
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

import java.util.List;

public class InputResolver {

    /**
     * Menyelesaikan tap pemain pada koordinat tile (tileCol, tileRow).
     * 1. Tile berisi domba Burning -> perintahkan Monk player idle terdekat untuk heal.
     * 2. Tile berisi unit Musuh hidup -> perintahkan Warrior player idle terdekat untuk menyerang.
     * 3. Tile lain -> diabaikan (return false).
     *
     * @return true jika perintah valid berhasil diberikan ke sebuah unit Player
     */
    public boolean resolveTileTap(int tileCol, int tileRow, GameState state, TiledMap map, PathfindingService pathfinder) {
        if (state == null || map == null || !state.isRunning() || pathfinder == null) {
            return false;
        }
        if (tileCol < 0 || tileRow < 0 || tileCol >= map.getMapWidth() || tileRow >= map.getMapHeight()) {
            return false;
        }

        int tw = (map.getTileWidth() > 0) ? map.getTileWidth() : 32;
        int th = (map.getTileHeight() > 0) ? map.getTileHeight() : 32;
        boolean allowReassignBusy = GameConfig.getBoolean("rts.input.reassignBusyUnit", false);

        Sheep burningSheep = findBurningSheepAtTile(tileCol, tileRow, state.getSheepList());
        if (burningSheep != null) {
            int healRange = GameConfig.getInt("rts.unit.monkRangeTiles", 1);
            Unit monk = findBestPlayerUnit(
                state.getUnits(), UnitRole.MONK,
                burningSheep.getTileCol(), burningSheep.getTileRow(),
                healRange, allowReassignBusy, pathfinder, tw, th
            );
            if (monk == null) {
                return false;
            }
            assignMoveOrder(monk, null, burningSheep, burningSheep.getTileCol(), burningSheep.getTileRow(),
                healRange, state.getUnits(), pathfinder, tw, th);
            return true;
        }

        Unit enemy = findEnemyUnitAtTile(tileCol, tileRow, state.getUnits(), tw, th);
        if (enemy != null) {
            int warriorRange = GameConfig.getInt("rts.unit.warriorRangeTiles", 1);
            int ec = enemy.getTileCol(tw);
            int er = enemy.getTileRow(th);
            Unit warrior = findBestPlayerUnit(
                state.getUnits(), UnitRole.WARRIOR, ec, er,
                warriorRange, allowReassignBusy, pathfinder, tw, th
            );
            if (warrior == null) {
                return false;
            }
            assignMoveOrder(warrior, enemy, null, ec, er, warriorRange, state.getUnits(), pathfinder, tw, th);
            return true;
        }

        return false;
    }

    private Sheep findBurningSheepAtTile(int col, int row, List<Sheep> sheepList) {
        for (Sheep s : sheepList) {
            if (s != null && s.isBurning() && s.getTileCol() == col && s.getTileRow() == row) {
                return s;
            }
        }
        return null;
    }

    private Unit findEnemyUnitAtTile(int col, int row, List<Unit> units, int tw, int th) {
        // Prioritas 1: tepat pada tile kaki unit musuh
        for (Unit u : units) {
            if (u != null && u.isAlive() && u.getFaction() == Faction.ENEMY
                    && u.getTileCol(tw) == col && u.getTileRow(th) == row) {
                return u;
            }
        }
        // Prioritas 2: tap tepat di tile badan/kepala sprite musuh (1 tile di atas kaki)
        for (Unit u : units) {
            if (u != null && u.isAlive() && u.getFaction() == Faction.ENEMY
                    && u.getTileCol(tw) == col && u.getTileRow(th) == row + 1) {
                return u;
            }
        }
        return null;
    }

    private Unit findBestPlayerUnit(List<Unit> units, UnitRole role,
                                    int targetCol, int targetRow, int range,
                                    boolean allowReassignBusy, PathfindingService pathfinder,
                                    int tw, int th) {
        Unit bestIdle = pickNearestByPath(units, role, true, targetCol, targetRow, range, pathfinder, tw, th);
        if (bestIdle != null || !allowReassignBusy) {
            return bestIdle;
        }
        return pickNearestByPath(units, role, false, targetCol, targetRow, range, pathfinder, tw, th);
    }

    private Unit pickNearestByPath(List<Unit> units, UnitRole role, boolean idleOnly,
                                   int targetCol, int targetRow, int range,
                                   PathfindingService pathfinder, int tw, int th) {
        Unit best = null;
        int bestPathLen = Integer.MAX_VALUE;
        int bestManhattan = Integer.MAX_VALUE;

        for (Unit u : units) {
            if (u == null || !u.isAlive() || u.getFaction() != Faction.PLAYER || u.getRole() != role) {
                continue;
            }
            if (idleOnly && !u.isIdle()) {
                continue;
            }
            int pathLen = pathfinder.getPathDistanceToRange(u, targetCol, targetRow, range, units);
            int manhattan = Math.abs(u.getTileCol(tw) - targetCol) + Math.abs(u.getTileRow(th) - targetRow);
            if (pathLen < bestPathLen || (pathLen == bestPathLen && manhattan < bestManhattan)) {
                bestPathLen = pathLen;
                bestManhattan = manhattan;
                best = u;
            }
        }
        return best;
    }

    private void assignMoveOrder(Unit unit, Unit targetUnit, Sheep targetSheep,
                                 int goalCol, int goalRow, int range,
                                 List<Unit> units, PathfindingService pathfinder, int tw, int th) {
        unit.clearNavigation();
        unit.setTargetUnit(targetUnit);
        unit.setTargetSheep(targetSheep);
        unit.setGoalCol(goalCol);
        unit.setGoalRow(goalRow);
        unit.setPath(pathfinder.findPathToRange(unit, unit.getTileCol(tw), unit.getTileRow(th),
            goalCol, goalRow, range, units));
        unit.setUnitState(UnitState.MOVE_TO_TARGET);
    }
}
