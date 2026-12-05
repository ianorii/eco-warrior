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

/**
 * Layanan presenter yang menerjemahkan klik/tap tile dari pemain menjadi perintah
 * aksi ke unit Player terdekat yang tersedia (Monk untuk menyembuhkan domba terbakar,
 * atau Warrior untuk menyerang unit musuh).
 */
public class InputResolver {

    /**
     * Menyelesaikan tap pemain pada koordinat tile (tileCol, tileRow).
     * 1. Tile berisi domba Burning -> perintahkan Monk player idle terdekat untuk heal.
     * 2. Tile berisi unit Musuh hidup -> perintahkan Warrior player idle terdekat untuk menyerang.
     * 3. Tile lain -> diabaikan (return false).
     *
     * @param tileCol    indeks kolom tile yang diklik pemain
     * @param tileRow    indeks baris tile yang diklik pemain
     * @param state      state permainan aktif
     * @param map        peta tile permainan
     * @param pathfinder layanan pencari jalur A*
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

        // Prioritas 1: Tap mengenai tile berisi domba yang sedang terbakar -> tugaskan Monk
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

        // Prioritas 2: Tap mengenai tile unit musuh yang masih hidup -> tugaskan Warrior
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

    /**
     * Mengecek secara read-only apakah tile (tileCol, tileRow) memiliki target tap valid
     * (domba Burning atau unit Musuh hidup) untuk sorotan kursor di View.
     */
    public boolean hasTappableTargetAtTile(int tileCol, int tileRow, GameState state, TiledMap map) {
        if (state == null || map == null || !state.isRunning()) {
            return false;
        }
        if (tileCol < 0 || tileRow < 0 || tileCol >= map.getMapWidth() || tileRow >= map.getMapHeight()) {
            return false;
        }
        int tw = (map.getTileWidth() > 0) ? map.getTileWidth() : 32;
        int th = (map.getTileHeight() > 0) ? map.getTileHeight() : 32;
        return findBurningSheepAtTile(tileCol, tileRow, state.getSheepList()) != null
            || findEnemyUnitAtTile(tileCol, tileRow, state.getUnits(), tw, th) != null;
    }

    /**
     * Mencari domba berstatus BURNING yang menempati tile (col, row).
     *
     * @param col       indeks kolom target
     * @param row       indeks baris target
     * @param sheepList daftar domba aktif di arena
     * @return objek {@link Sheep} yang terbakar jika ditemukan, atau {@code null}
     */
    private Sheep findBurningSheepAtTile(int col, int row, List<Sheep> sheepList) {
        for (Sheep s : sheepList) {
            if (s != null && s.isBurning() && s.getTileCol() == col && s.getTileRow() == row) {
                return s;
            }
        }
        return null;
    }

    /**
     * Mencari unit musuh yang hidup pada tile klik (mencakup tile kaki maupun tile badan di atasnya).
     *
     * @param col   indeks kolom target
     * @param row   indeks baris target
     * @param units daftar seluruh unit di arena
     * @param tw    lebar tile dalam piksel
     * @param th    tinggi tile dalam piksel
     * @return objek {@link Unit} musuh jika ditemukan, atau {@code null}
     */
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

    /**
     * Memilih unit Player terbaik sesuai role dengan memprioritaskan unit yang sedang idle,
     * dan hanya menugaskan ulang unit sibuk jika konfigurasi {@code allowReassignBusy} aktif.
     *
     * @param units             daftar seluruh unit di arena
     * @param role              peran unit yang dicari (MONK atau WARRIOR)
     * @param targetCol         kolom tile target
     * @param targetRow         baris tile target
     * @param range             jarak aksi unit dalam satuan tile
     * @param allowReassignBusy izin mengambil alih unit yang sedang bergerak/bekerja
     * @param pathfinder        layanan pathfinding A*
     * @param tw                lebar tile dalam piksel
     * @param th                tinggi tile dalam piksel
     * @return unit Player terpilih, atau {@code null} jika tidak ada yang tersedia
     */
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

    /**
     * Memilih unit Player terdekat berdasarkan panjang jalur A* menuju jangkauan target
     * (dengan tie-breaker jarak Manhattan).
     *
     * @param units      daftar seluruh unit di arena
     * @param role       peran unit yang dicari
     * @param idleOnly   jika true hanya mempertimbangkan unit berstatus IDLE
     * @param targetCol  kolom tile target
     * @param targetRow  baris tile target
     * @param range      jarak aksi unit dalam satuan tile
     * @param pathfinder layanan pathfinding A*
     * @param tw         lebar tile dalam piksel
     * @param th         tinggi tile dalam piksel
     * @return unit Player dengan rute terpendek, atau {@code null}
     */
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

    /**
     * Menetapkan target, jalur A*, dan mengubah state unit menjadi {@link UnitState#MOVE_TO_TARGET}.
     *
     * @param unit        unit Player yang diberi perintah
     * @param targetUnit  target unit musuh (null jika targetnya domba)
     * @param targetSheep target domba terbakar (null jika targetnya unit musuh)
     * @param goalCol     kolom tile tujuan
     * @param goalRow     baris tile tujuan
     * @param range       jarak aksi unit dalam satuan tile
     * @param units       daftar unit untuk deteksi okupansi jalur
     * @param pathfinder  layanan pathfinding A*
     * @param tw          lebar tile dalam piksel
     * @param th          tinggi tile dalam piksel
     */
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
