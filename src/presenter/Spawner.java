/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : Spawner.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Layanan spawner berkala untuk domba, unit musuh (Castle), dan
             unit player (Pemukiman) sesuai interval, batas maksimal, dan
             persentase acak pada GameConfig.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import model.Faction;
import model.GameConfig;
import model.GameState;
import model.Sheep;
import model.TiledMap;
import model.Unit;
import model.UnitRole;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class Spawner {
    private final Random random;

    public Spawner() {
        this(new Random());
    }

    public Spawner(Random random) {
        this.random = (random != null) ? random : new Random();
    }

    /**
     * Memunculkan domba, unit awal player (Warrior & Monk), dan unit awal musuh saat game dimulai.
     */
    public void spawnInitialEntities(GameState state, TiledMap map) {
        if (state == null || map == null) return;

        int initialSheep = GameConfig.getInt("rts.sheep.initialCount", 5);
        for (int i = 0; i < initialSheep; i++) {
            spawnSheep(state, map);
        }

        int initialWarriors = GameConfig.getInt("rts.player.warriorCount", 2);
        int initialMonks = GameConfig.getInt("rts.player.monkCount", 2);
        for (int i = 0; i < initialWarriors; i++) {
            spawnUnit(state, map, Faction.PLAYER, UnitRole.WARRIOR);
        }
        for (int i = 0; i < initialMonks; i++) {
            spawnUnit(state, map, Faction.PLAYER, UnitRole.MONK);
        }

        int initialEnemies = GameConfig.getInt("rts.enemy.initialCount", 2);
        for (int i = 0; i < initialEnemies; i++) {
            UnitRole role = (i % 2 == 0) ? UnitRole.ARCHER : UnitRole.WARRIOR;
            spawnUnit(state, map, Faction.ENEMY, role);
        }
    }

    /**
     * Memperbarui seluruh timer spawn tiap tick dan melakukan spawn bila interval terpenuhi.
     */
    public void update(GameState state, TiledMap map, int deltaMs) {
        if (state == null || map == null || !state.isRunning() || deltaMs <= 0) {
            return;
        }

        // 1. Spawn Domba berkala
        int sheepInterval = GameConfig.getInt("rts.sheep.spawnIntervalMs", 8000);
        int maxSheep = GameConfig.getInt("rts.sheep.maxSheep", 8);
        state.setSheepSpawnTimerMs(state.getSheepSpawnTimerMs() + deltaMs);
        if (state.getSheepSpawnTimerMs() >= sheepInterval) {
            state.setSheepSpawnTimerMs(0);
            if (state.countActiveSheep() < maxSheep) {
                spawnSheep(state, map);
            }
        }

        // 2. Spawn Musuh (Castle) berkala dengan kurva kesulitan opsional
        int enemyInterval = computeEffectiveEnemyIntervalMs(state);
        int enemyMax = GameConfig.getInt("rts.enemy.maxCount", 8);
        state.setEnemySpawnTimerMs(state.getEnemySpawnTimerMs() + deltaMs);
        if (state.getEnemySpawnTimerMs() >= enemyInterval) {
            state.setEnemySpawnTimerMs(0);
            if (state.countUnitsByFaction(Faction.ENEMY) < enemyMax) {
                UnitRole role = rollEnemyRole();
                spawnUnit(state, map, Faction.ENEMY, role);
            }
        }

        // 3. Spawn Player (Pemukiman) berkala
        int playerInterval = GameConfig.getInt("rts.player.spawnIntervalMs", 6500);
        int playerMax = GameConfig.getInt("rts.player.maxCount", 8);
        state.setPlayerSpawnTimerMs(state.getPlayerSpawnTimerMs() + deltaMs);
        if (state.getPlayerSpawnTimerMs() >= playerInterval) {
            state.setPlayerSpawnTimerMs(0);
            if (state.countUnitsByFaction(Faction.PLAYER) < playerMax) {
                UnitRole role = rollPlayerRole();
                spawnUnit(state, map, Faction.PLAYER, role);
            }
        }
    }

    private int computeEffectiveEnemyIntervalMs(GameState state) {
        int baseInterval = GameConfig.getInt("rts.enemy.spawnIntervalMs", 10000);
        int minInterval = GameConfig.getInt("rts.difficulty.minEnemyIntervalMs", 5500);
        int stepMs = GameConfig.getInt("rts.difficulty.enemyIntervalStepMs", 250);
        int stepSec = Math.max(1, GameConfig.getInt("rts.difficulty.difficultyStepSeconds", 30));
        long steps = (state.getElapsedTimeMs() / 1000L) / stepSec;
        return Math.max(minInterval, baseInterval - (int) (steps * stepMs));
    }

    public UnitRole rollEnemyRole() {
        int archerChance = Math.max(0, GameConfig.getInt("rts.enemy.archerChance", 50));
        int warriorChance = Math.max(0, GameConfig.getInt("rts.enemy.warriorChance", 50));
        int total = archerChance + warriorChance;
        if (total <= 0) return UnitRole.ARCHER;
        return (random.nextInt(total) < archerChance) ? UnitRole.ARCHER : UnitRole.WARRIOR;
    }

    public UnitRole rollPlayerRole() {
        int warriorChance = Math.max(0, GameConfig.getInt("rts.player.warriorChance", 55));
        int monkChance = Math.max(0, GameConfig.getInt("rts.player.monkChance", 45));
        int total = warriorChance + monkChance;
        if (total <= 0) return UnitRole.WARRIOR;
        return (random.nextInt(total) < warriorChance) ? UnitRole.WARRIOR : UnitRole.MONK;
    }

    public Sheep spawnSheep(GameState state, TiledMap map) {
        List<int[]> candidates = collectSheepSpawnCandidates(state, map);
        if (candidates.isEmpty()) return null;

        int[] tile = candidates.get(random.nextInt(candidates.size()));
        int tw = (map.getTileWidth() > 0) ? map.getTileWidth() : 32;
        int th = (map.getTileHeight() > 0) ? map.getTileHeight() : 32;

        Sheep sheep = new Sheep(state.allocateSheepId(), tile[0], tile[1], tw, th);
        sheep.setActiveRegion(map.getTileRegion(tile[0], tile[1]));
        sheep.setFacingLeft(random.nextBoolean());
        state.addSheep(sheep);
        return sheep;
    }

    public Unit spawnUnit(GameState state, TiledMap map, Faction faction, UnitRole role) {
        List<int[]> zone = (faction == Faction.ENEMY)
            ? map.getCastleSpawnTiles()
            : map.getSettlementSpawnTiles();

        List<int[]> candidates = filterFreeTiles(zone, state, map);
        if (candidates.isEmpty()) {
            candidates = filterFreeTiles(map.getWalkableTiles(), state, map);
        }
        if (candidates.isEmpty()) return null;

        int[] tile = candidates.get(random.nextInt(candidates.size()));
        int tw = (map.getTileWidth() > 0) ? map.getTileWidth() : 32;
        int th = (map.getTileHeight() > 0) ? map.getTileHeight() : 32;
        int maxHp = GameConfig.getInt("rts.unit.maxHp", 3);

        Unit unit = new Unit(state.allocateUnitId(), faction, role, tile[0], tile[1], tw, th, maxHp);
        unit.setActiveRegion(map.getTileRegion(tile[0], tile[1]));
        unit.setFacingLeft(faction == Faction.PLAYER);
        state.addUnit(unit);
        return unit;
    }

    private List<int[]> collectSheepSpawnCandidates(GameState state, TiledMap map) {
        List<int[]> list = new ArrayList<>();
        List<int[]> walkable = map.getWalkableTiles();
        int castleRegion = map.getCastleRegion();
        for (int[] t : walkable) {
            int c = t[0];
            int r = t[1];
            int region = map.getTileRegion(c, r);
            if (region == TiledMap.REGION_CONNECT) continue;
            // Larang domba spawn di layer Castle (Walkable3)
            if (castleRegion != TiledMap.REGION_NONE && region == castleRegion) continue;
            if (!isOccupiedByEntity(c, r, state, map)) {
                list.add(t);
            }
        }
        return list;
    }

    private List<int[]> filterFreeTiles(List<int[]> source, GameState state, TiledMap map) {
        List<int[]> free = new ArrayList<>();
        if (source == null) return free;
        for (int[] t : source) {
            if (!isOccupiedByEntity(t[0], t[1], state, map)) {
                free.add(t);
            }
        }
        return free;
    }

    private boolean isOccupiedByEntity(int col, int row, GameState state, TiledMap map) {
        int tw = (map.getTileWidth() > 0) ? map.getTileWidth() : 32;
        int th = (map.getTileHeight() > 0) ? map.getTileHeight() : 32;
        for (Unit u : state.getUnits()) {
            if (u != null && u.isAlive() && u.getTileCol(tw) == col && u.getTileRow(th) == row) {
                return true;
            }
        }
        for (Sheep s : state.getSheepList()) {
            if (s != null && !s.isGone() && s.getTileCol() == col && s.getTileRow() == row) {
                return true;
            }
        }
        return false;
    }
}
