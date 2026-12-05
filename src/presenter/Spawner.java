/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : Spawner.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Layanan spawner berkala untuk domba dan unit musuh (Castle), serta
             pengelolaan spawn manual unit Player (Warrior / Monk) beserta
             validasi batas kapasitas dan cooldown tombol spawn.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import model.Faction;
import model.GameConfig;
import model.GameState;
import model.Sheep;
import model.SpawnButtonState;
import model.TiledMap;
import model.Unit;
import model.UnitRole;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Layanan spawner entitas arena permainan yang menangani pemunculan entitas awal,
 * spawn berkala domba dan unit musuh (dengan eskalasi kesulitan bertahap), serta
 * validasi spawn manual/drag-and-drop unit Player beserta manajemen cooldown-nya.
 */
public class Spawner {
    /** Generator acak untuk memilih posisi spawn dan variasi peran musuh. */
    private final Random random;

    /**
     * Membuat instance Spawner dengan generator acak bawaan.
     */
    public Spawner() {
        this(new Random());
    }

    /**
     * Membuat instance Spawner dengan objek {@link Random} tertentu (memudahkan pengujian deterministik).
     *
     * @param random generator acak yang digunakan (fallback ke {@code new Random()} jika null)
     */
    public Spawner(Random random) {
        this.random = (random != null) ? random : new Random();
    }

    /**
     * Memunculkan domba, unit awal player (Warrior & Monk), dan unit awal musuh saat game dimulai.
     *
     * @param state state permainan aktif
     * @param map   peta tile permainan
     */
    public void spawnInitialEntities(GameState state, TiledMap map) {
        if (state == null || map == null) return;

        int initialSheep = GameConfig.getInt("rts.sheep.initialCount", 5);
        for (int i = 0; i < initialSheep; i++) {
            spawnSheep(state, map);
        }

        int initialWarriors = GameConfig.getInt("rts.player.warriorCount", 1);
        int initialMonks = GameConfig.getInt("rts.player.monkCount", 1);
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

        initSpawnButtonStates(state);
    }

    /**
     * Menginisialisasi cooldown awal tombol Spawn Warrior & Monk sesuai config.
     *
     * @param state state permainan aktif
     */
    public void initSpawnButtonStates(GameState state) {
        if (state == null) return;
        int warriorCd = Math.max(0, GameConfig.getInt("rts.player.warriorCooldownMs", 7000));
        int monkCd = Math.max(0, GameConfig.getInt("rts.player.monkCooldownMs", 9000));
        int initialPct = Math.max(0, Math.min(100, GameConfig.getInt("rts.player.initialCooldownPercent", 50)));
        boolean canSpawnMore = canSpawnPlayerUnit(state);

        int warriorInitRem = Math.round(warriorCd * (initialPct / 100f));
        int monkInitRem = Math.round(monkCd * (initialPct / 100f));
        state.getWarriorSpawnState().reset(warriorCd, warriorInitRem, canSpawnMore);
        state.getMonkSpawnState().reset(monkCd, monkInitRem, canSpawnMore);
    }

    /**
     * Memperbarui timer spawn domba & musuh serta cooldown tombol spawn player tiap tick.
     *
     * @param state   state permainan aktif
     * @param map     peta tile permainan
     * @param deltaMs waktu berlalu sejak tick terakhir (ms)
     */
    public void update(GameState state, TiledMap map, int deltaMs) {
        if (state == null || map == null || !state.isRunning() || deltaMs <= 0) {
            return;
        }

        // 1. Spawn Domba berkala (tertahan saat ada domba terbakar + jeda beberapa detik setelahnya)
        int sheepInterval = GameConfig.getInt("rts.sheep.spawnIntervalMs", 15000);
        int burnSpawnDelay = Math.max(0, GameConfig.getInt("rts.sheep.burnSpawnDelayMs", 5000));
        int maxSheep = GameConfig.getInt("rts.sheep.maxSheep", 8);
        if (state.countBurningSheep() > 0) {
            state.setSheepBurnSpawnDelayMs(burnSpawnDelay);
        } else if (state.getSheepBurnSpawnDelayMs() > 0) {
            state.setSheepBurnSpawnDelayMs(Math.max(0, state.getSheepBurnSpawnDelayMs() - deltaMs));
        } else {
            state.setSheepSpawnTimerMs(state.getSheepSpawnTimerMs() + deltaMs);
            if (state.getSheepSpawnTimerMs() >= sheepInterval) {
                state.setSheepSpawnTimerMs(0);
                if (state.countActiveSheep() < maxSheep) {
                    spawnSheep(state, map);
                }
            }
        }

        // 2. Spawn Musuh berkala dengan interval yang makin cepat seiring waktu bertahan
        int enemyInterval = computeEffectiveEnemyIntervalMs(state);
        int enemyMax = GameConfig.getInt("rts.enemy.maxCount", 8);
        state.setEnemySpawnTimerMs(state.getEnemySpawnTimerMs() + deltaMs);
        if (state.getEnemySpawnTimerMs() >= enemyInterval) {
            state.setEnemySpawnTimerMs(0);
            if (state.countUnitsByFaction(Faction.ENEMY) < enemyMax) {
                spawnUnit(state, map, Faction.ENEMY, rollEnemyRole());
            }
        }

        updateSpawnButtons(state, deltaMs);
    }

    /**
     * Memperbarui timer cooldown tombol Spawn Warrior & Monk serta status kapasitas unit.
     *
     * @param state   state permainan aktif
     * @param deltaMs waktu berlalu sejak tick terakhir (ms)
     */
    public void updateSpawnButtons(GameState state, int deltaMs) {
        if (state == null) return;
        boolean canSpawnMore = canSpawnPlayerUnit(state);
        state.getWarriorSpawnState().update(deltaMs, canSpawnMore);
        state.getMonkSpawnState().update(deltaMs, canSpawnMore);
    }

    /**
     * Memproses klik manual tombol Spawn Warrior / Monk di Pemukiman.
     * Cooldown hanya dimulai bila spawn berhasil; gagal bila cooldown aktif,
     * kapasitas penuh, game tidak berjalan, atau tidak ada tile kosong di Pemukiman.
     *
     * @param state state permainan aktif
     * @param map   peta tile permainan
     * @param role  peran unit yang akan di-spawn (WARRIOR atau MONK)
     * @return true jika unit berhasil di-spawn
     */
    public boolean requestManualPlayerSpawn(GameState state, TiledMap map, UnitRole role) {
        if (state == null || map == null || !state.isRunning()) {
            return false;
        }
        if (role != UnitRole.WARRIOR && role != UnitRole.MONK) {
            return false;
        }

        boolean canSpawnMore = canSpawnPlayerUnit(state);
        SpawnButtonState btnState = state.getSpawnButtonState(role);
        if (btnState == null || btnState.isCoolingDown() || !canSpawnMore) {
            refreshSpawnButtonStates(state);
            return false;
        }

        Unit spawned = spawnPlayerUnitInSettlement(state, map, role);
        if (spawned == null) {
            refreshSpawnButtonStates(state);
            return false;
        }

        btnState.startCooldown();
        refreshSpawnButtonStates(state);
        return true;
    }

    /**
     * Memeriksa apakah unit Player dapat di-drop pada koordinat tile (col, row).
     *
     * @param state state permainan aktif
     * @param map   peta tile permainan
     * @param role  peran unit yang akan ditempatkan
     * @param col   indeks kolom target
     * @param row   indeks baris target
     * @return true jika status game berjalan, cooldown siap, kapasitas cukup, dan tile kosong/walkable
     */
    public boolean canDropPlayerUnitAt(GameState state, TiledMap map, UnitRole role, int col, int row) {
        if (state == null || map == null || !state.isRunning()) {
            return false;
        }
        if (role != UnitRole.WARRIOR && role != UnitRole.MONK) {
            return false;
        }
        if (col < 0 || row < 0 || col >= map.getMapWidth() || row >= map.getMapHeight()) {
            return false;
        }
        SpawnButtonState btnState = state.getSpawnButtonState(role);
        if (btnState == null || btnState.isCoolingDown() || !canSpawnPlayerUnit(state)) {
            return false;
        }
        return map.isTileWalkable(col, row) && !isOccupiedByEntity(col, row, state, map);
    }

    /**
     * Memproses drag-and-drop spawn unit Player tepat ke tile (col, row) di map.
     * Cooldown hanya dimulai jika penempatan valid dan berhasil.
     *
     * @param state state permainan aktif
     * @param map   peta tile permainan
     * @param role  peran unit yang ditempatkan
     * @param col   indeks kolom target
     * @param row   indeks baris target
     * @return true jika unit berhasil di-spawn pada tile target
     */
    public boolean requestDropPlayerSpawn(GameState state, TiledMap map, UnitRole role, int col, int row) {
        if (!canDropPlayerUnitAt(state, map, role, col, row)) {
            refreshSpawnButtonStates(state);
            return false;
        }
        createUnitAtTile(state, map, Faction.PLAYER, role, col, row);
        SpawnButtonState btnState = state.getSpawnButtonState(role);
        if (btnState != null) {
            btnState.startCooldown();
        }
        refreshSpawnButtonStates(state);
        return true;
    }

    /**
     * Mengambil batas maksimum unit Player yang dapat aktif bersamaan di arena.
     *
     * @return jumlah maksimal unit Player (minimal 1)
     */
    public int getPlayerMaxCount() {
        return Math.max(1, GameConfig.getInt("rts.player.maxCount", 8));
    }

    /**
     * Memeriksa apakah jumlah unit Player aktif masih di bawah batas maksimum.
     *
     * @param state state permainan aktif
     * @return true jika masih dapat menambah unit Player
     */
    public boolean canSpawnPlayerUnit(GameState state) {
        return state != null && state.countUnitsByFaction(Faction.PLAYER) < getPlayerMaxCount();
    }

    /**
     * Menyegarkan status enable/disable kedua tombol spawn sesuai kapasitas unit Player saat ini.
     *
     * @param state state permainan aktif
     */
    private void refreshSpawnButtonStates(GameState state) {
        if (state == null) return;
        boolean canSpawnMore = canSpawnPlayerUnit(state);
        state.getWarriorSpawnState().refreshEnabled(canSpawnMore);
        state.getMonkSpawnState().refreshEnabled(canSpawnMore);
    }

    /**
     * Men-spawn unit Player khusus pada tile walkable kosong di zona Pemukiman.
     *
     * @param state state permainan aktif
     * @param map   peta tile permainan
     * @param role  peran unit Player yang akan dibuat
     * @return unit baru jika berhasil ditempatkan, atau {@code null} jika zona Pemukiman penuh
     */
    public Unit spawnPlayerUnitInSettlement(GameState state, TiledMap map, UnitRole role) {
        if (state == null || map == null) return null;
        List<int[]> candidates = filterFreeTiles(map.getSettlementSpawnTiles(), state, map);
        if (candidates.isEmpty()) {
            return null;
        }
        return createAndPlaceUnit(state, map, Faction.PLAYER, role, candidates);
    }

    /**
     * Menghitung interval spawn musuh efektif berdasarkan lamanya waktu bertahan hidup pemain
     * hingga mencapai batas minimum interval.
     *
     * @param state state permainan aktif
     * @return interval spawn musuh efektif dalam milidetik
     */
    private int computeEffectiveEnemyIntervalMs(GameState state) {
        int baseInterval = GameConfig.getInt("rts.enemy.spawnIntervalMs", 10000);
        int minInterval = GameConfig.getInt("rts.difficulty.minEnemyIntervalMs", 5500);
        int stepMs = GameConfig.getInt("rts.difficulty.enemyIntervalStepMs", 250);
        int stepSec = Math.max(1, GameConfig.getInt("rts.difficulty.difficultyStepSeconds", 30));
        long steps = (state.getElapsedTimeMs() / 1000L) / stepSec;
        return Math.max(minInterval, baseInterval - (int) (steps * stepMs));
    }

    /**
     * Mengundi peran unit musuh berikutnya (ARCHER atau WARRIOR) sesuai bobot peluang di konfigurasi.
     *
     * @return {@link UnitRole} terpilih untuk unit musuh
     */
    public UnitRole rollEnemyRole() {
        int archerChance = Math.max(0, GameConfig.getInt("rts.enemy.archerChance", 50));
        int warriorChance = Math.max(0, GameConfig.getInt("rts.enemy.warriorChance", 50));
        int total = archerChance + warriorChance;
        if (total <= 0) return UnitRole.ARCHER;
        return (random.nextInt(total) < archerChance) ? UnitRole.ARCHER : UnitRole.WARRIOR;
    }

    /**
     * Memunculkan seekor domba pada tile kandidat acak yang valid dan belum terisi entitas lain.
     *
     * @param state state permainan aktif
     * @param map   peta tile permainan
     * @return objek {@link Sheep} baru, atau {@code null} jika tidak ada tile tersedia
     */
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

    /**
     * Memunculkan unit baru di zona spawn faksi masing-masing (Castle untuk musuh, Settlement untuk player),
     * dengan fallback ke tile walkable bebas lainnya jika zona utama penuh.
     *
     * @param state   state permainan aktif
     * @param map     peta tile permainan
     * @param faction faksi unit
     * @param role    peran unit
     * @return objek {@link Unit} baru, atau {@code null} jika tidak ada tile kosong
     */
    public Unit spawnUnit(GameState state, TiledMap map, Faction faction, UnitRole role) {
        List<int[]> zone = (faction == Faction.ENEMY)
            ? map.getCastleSpawnTiles()
            : map.getSettlementSpawnTiles();

        List<int[]> candidates = filterFreeTiles(zone, state, map);
        if (candidates.isEmpty()) {
            candidates = filterFreeTiles(map.getWalkableTiles(), state, map);
        }
        if (candidates.isEmpty()) return null;

        return createAndPlaceUnit(state, map, faction, role, candidates);
    }

    /**
     * Memilih satu tile kandidat secara acak dan membuat unit di tile tersebut.
     *
     * @param state      state permainan aktif
     * @param map        peta tile permainan
     * @param faction    faksi unit
     * @param role       peran unit
     * @param candidates daftar koordinat tile kosong yang valid
     * @return unit yang baru dibuat dan didaftarkan ke state
     */
    private Unit createAndPlaceUnit(GameState state, TiledMap map, Faction faction, UnitRole role, List<int[]> candidates) {
        int[] tile = candidates.get(random.nextInt(candidates.size()));
        return createUnitAtTile(state, map, faction, role, tile[0], tile[1]);
    }

    /**
     * Membuat instance {@link Unit} baru pada tile (col, row), menginisialisasi region aktif
     * serta arah hadap awal, lalu menambahkannya ke {@link GameState}.
     *
     * @param state   state permainan aktif
     * @param map     peta tile permainan
     * @param faction faksi unit
     * @param role    peran unit
     * @param col     indeks kolom spawn
     * @param row     indeks baris spawn
     * @return objek unit yang baru dibuat
     */
    private Unit createUnitAtTile(GameState state, TiledMap map, Faction faction, UnitRole role, int col, int row) {
        int tw = (map.getTileWidth() > 0) ? map.getTileWidth() : 32;
        int th = (map.getTileHeight() > 0) ? map.getTileHeight() : 32;
        int maxHp = GameConfig.getInt("rts.unit.maxHp", 3);

        Unit unit = new Unit(state.allocateUnitId(), faction, role, col, row, tw, th, maxHp);
        unit.setActiveRegion(map.getTileRegion(col, row));
        unit.setFacingLeft(faction == Faction.PLAYER);
        state.addUnit(unit);
        return unit;
    }

    /**
     * Mengumpulkan tile walkable yang valid untuk spawn domba (mengecualikan tile Connect,
     * region Castle, dan tile yang sudah ditempati unit/domba lain).
     *
     * @param state state permainan aktif
     * @param map   peta tile permainan
     * @return daftar pasangan koordinat {@code [col, row]} yang layak untuk domba
     */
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

    /**
     * Menyaring daftar tile sumber agar hanya menyisakan tile yang belum ditempati unit maupun domba aktif.
     *
     * @param source daftar koordinat tile kandidat
     * @param state  state permainan aktif
     * @param map    peta tile permainan
     * @return daftar tile yang bebas dari entitas
     */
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

    /**
     * Memeriksa apakah tile (col, row) sedang ditempati oleh unit hidup atau domba aktif.
     *
     * @param col   indeks kolom tile
     * @param row   indeks baris tile
     * @param state state permainan aktif
     * @param map   peta tile permainan
     * @return true jika tile sudah terisi entitas
     */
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
