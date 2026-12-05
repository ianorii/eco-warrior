/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : GameState.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Model state lengkap satu sesi permainan Castle vs Pemukiman:
             daftar unit, daftar domba, skor, waktu bertahan, timer spawn,
             serta status permainan (RUNNING / GAME_OVER).
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package model;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Class model state lengkap satu sesi permainan Castle vs Pemukiman.
 * Menyimpan daftar unit, daftar domba, statistik skor dan waktu bertahan,
 * timer spawn, state tombol spawn player, serta status sesi saat ini.
 */
public class GameState {
    // Koleksi thread-safe untuk seluruh unit dan domba aktif di peta
    private final List<Unit> units = new CopyOnWriteArrayList<>();
    private final List<Sheep> sheepList = new CopyOnWriteArrayList<>();

    // Statistik skor dan capaian sesi berjalan
    private int score = 0;                   // Total skor pemain saat ini
    private long elapsedTimeMs = 0;          // Total waktu permainan berjalan (ms)
    private int survivalTickRemainderMs = 0; // Sisa waktu akumulasi untuk bonus skor bertahan hidup (ms)
    private int killsCount = 0;              // Jumlah unit musuh yang berhasil dikalahkan
    private int healsCount = 0;              // Jumlah penyembuhan domba yang berhasil dilakukan Monk

    // Status sesi dan alasan kekalahan jika game over
    private GameStatus status = GameStatus.RUNNING;
    private String gameOverReason = "";

    // Timer interval kemunculan musuh dan domba (ms)
    private int enemySpawnTimerMs = 0;       // Akumulator waktu menuju spawn musuh berikutnya
    private int sheepSpawnTimerMs = 0;       // Akumulator waktu menuju spawn domba berkala berikutnya
    private int sheepBurnSpawnDelayMs = 0;   // Waktu tunda spawn domba berkala saat/setelah ada domba terbakar
    private int pendingSheepReplacements = 0; // Jumlah antrean domba pengganti akibat domba mati
    private int sheepRespawnTimerMs = 0;     // Sisa waktu jeda menuju spawn domba pengganti (ms)

    // State sistem Wave musuh (wave naik berkala -> spawn musuh makin cepat)
    private int currentWave = 1;             // Nomor wave aktif saat ini (dimulai dari Wave 1)
    private int waveTimerMs = 0;             // Waktu yang telah berjalan di wave aktif (ms)
    private int waveBannerTimerMs = 0;       // Sisa waktu tampil banner notifikasi pergantian wave (ms)

    // State cooldown tombol spawn unit milik Player
    private final SpawnButtonState warriorSpawnState = new SpawnButtonState(UnitRole.WARRIOR, 7000);
    private final SpawnButtonState monkSpawnState = new SpawnButtonState(UnitRole.MONK, 9000);

    // Generator ID inkremental untuk unit dan domba
    private int nextUnitId = 1;
    private int nextSheepId = 1;

    /**
     * Mengatur ulang seluruh state sesi permainan ke kondisi awal permainan baru.
     */
    public void reset() {
        units.clear();
        sheepList.clear();
        score = 0;
        elapsedTimeMs = 0;
        survivalTickRemainderMs = 0;
        killsCount = 0;
        healsCount = 0;
        status = GameStatus.RUNNING;
        gameOverReason = "";
        enemySpawnTimerMs = 0;
        sheepSpawnTimerMs = 0;
        sheepBurnSpawnDelayMs = 0;
        pendingSheepReplacements = 0;
        sheepRespawnTimerMs = 0;
        currentWave = 1;
        waveTimerMs = 0;
        waveBannerTimerMs = 0;
        warriorSpawnState.reset(warriorSpawnState.getCooldownDurationMs(), 0, true);
        monkSpawnState.reset(monkSpawnState.getCooldownDurationMs(), 0, true);
        nextUnitId = 1;
        nextSheepId = 1;
    }

    /**
     * Menghasilkan ID unik berurutan untuk unit baru.
     *
     * @return ID integer unit berikutnya
     */
    public int allocateUnitId() {
        return nextUnitId++;
    }

    /**
     * Menghasilkan ID unik berurutan untuk domba baru.
     *
     * @return ID integer domba berikutnya
     */
    public int allocateSheepId() {
        return nextSheepId++;
    }

    /**
     * Menambahkan unit baru ke daftar aktif jika belum terdaftar.
     *
     * @param unit objek unit yang ditambahkan
     */
    public void addUnit(Unit unit) {
        if (unit != null && !units.contains(unit)) {
            units.add(unit);
        }
    }

    /**
     * Menghapus unit dari daftar aktif sekaligus memutus referensinya dari target unit lain.
     *
     * @param unit objek unit yang dihapus
     */
    public void removeUnit(Unit unit) {
        if (unit != null) {
            clearTargetReferences(unit);
            units.remove(unit);
        }
    }

    /**
     * Menambahkan domba baru ke daftar aktif jika belum terdaftar.
     *
     * @param sheep objek domba yang ditambahkan
     */
    public void addSheep(Sheep sheep) {
        if (sheep != null && !sheepList.contains(sheep)) {
            sheepList.add(sheep);
        }
    }

    /**
     * Menghapus domba dari daftar aktif sekaligus memutus referensinya dari unit penarget.
     *
     * @param sheep objek domba yang dihapus
     */
    public void removeSheep(Sheep sheep) {
        if (sheep != null) {
            clearSheepReferences(sheep);
            sheepList.remove(sheep);
        }
    }

    /**
     * Membersihkan seluruh referensi target unit yang sudah mati dari unit lain
     * agar tidak terjadi crash atau pengejaran target tidak valid.
     *
     * @param deadUnit unit yang sudah mati
     */
    public void clearTargetReferences(Unit deadUnit) {
        if (deadUnit == null) return;
        for (Unit u : units) {
            if (u != null && u.getTargetUnit() == deadUnit) {
                u.clearTargetsAndReturnIdle();
            }
        }
    }

    /**
     * Membersihkan seluruh referensi domba yang hilang/sembuh dari unit yang menargetkannya.
     *
     * @param sheep domba yang tidak lagi valid sebagai target
     */
    public void clearSheepReferences(Sheep sheep) {
        if (sheep == null) return;
        for (Unit u : units) {
            if (u != null && u.getTargetSheep() == sheep) {
                u.clearTargetsAndReturnIdle();
            }
        }
    }

    /**
     * Menghitung jumlah unit yang masih hidup berdasarkan kubu/faksinya.
     *
     * @param faction kubu yang dihitung (PLAYER atau ENEMY)
     * @return jumlah unit hidup pada kubu tersebut
     */
    public int countUnitsByFaction(Faction faction) {
        int count = 0;
        for (Unit u : units) {
            if (u != null && u.isAlive() && u.getFaction() == faction) {
                count++;
            }
        }
        return count;
    }

    /**
     * Menghitung jumlah domba yang masih aktif (status bukan GONE).
     *
     * @return total domba aktif di peta
     */
    public int countActiveSheep() {
        int count = 0;
        for (Sheep s : sheepList) {
            if (s != null && !s.isGone()) {
                count++;
            }
        }
        return count;
    }

    /**
     * Menghitung jumlah domba yang sedang berada dalam status terbakar (BURNING).
     *
     * @return jumlah domba yang sedang terbakar
     */
    public int countBurningSheep() {
        int count = 0;
        for (Sheep s : sheepList) {
            if (s != null && s.isBurning()) {
                count++;
            }
        }
        return count;
    }

    // Getter daftar seluruh unit di sesi ini
    public List<Unit> getUnits() { return units; }
    // Getter daftar seluruh domba di sesi ini
    public List<Sheep> getSheepList() { return sheepList; }

    // Getter skor pemain saat ini
    public int getScore() { return score; }
    // Setter skor pemain (dijaga agar tidak bernilai negatif)
    public void setScore(int score) { this.score = Math.max(0, score); }
    // Menambah atau mengurangi skor pemain (minimum 0)
    public void addScore(int delta) { this.score = Math.max(0, this.score + delta); }

    // Getter total waktu permainan yang telah berlalu (ms)
    public long getElapsedTimeMs() { return elapsedTimeMs; }
    // Menambahkan selang waktu berjalan ke total waktu permainan (ms)
    public void addElapsedTimeMs(int deltaMs) { this.elapsedTimeMs += Math.max(0, deltaMs); }

    // Getter sisa akumulasi waktu untuk tick skor bertahan hidup (ms)
    public int getSurvivalTickRemainderMs() { return survivalTickRemainderMs; }
    // Setter sisa akumulasi waktu untuk tick skor bertahan hidup (ms)
    public void setSurvivalTickRemainderMs(int survivalTickRemainderMs) { this.survivalTickRemainderMs = survivalTickRemainderMs; }

    // Getter jumlah musuh yang dikalahkan
    public int getKillsCount() { return killsCount; }
    // Menambah penghitung musuh yang dikalahkan sebanyak satu
    public void incrementKills() { this.killsCount++; }

    // Getter jumlah penyembuhan yang berhasil dilakukan
    public int getHealsCount() { return healsCount; }
    // Menambah penghitung penyembuhan sebanyak satu
    public void incrementHeals() { this.healsCount++; }

    // Getter status sesi permainan saat ini
    public GameStatus getStatus() { return status; }
    // Setter status sesi permainan
    public void setStatus(GameStatus status) { this.status = status; }
    // Mengecek apakah permainan sedang berjalan aktif
    public boolean isRunning() { return status == GameStatus.RUNNING; }
    // Mengecek apakah permainan sedang dijeda
    public boolean isPaused() { return status == GameStatus.PAUSED; }
    // Mengecek apakah permainan sudah berakhir
    public boolean isGameOver() { return status == GameStatus.GAME_OVER; }

    // Getter pesan alasan berakhirnya permainan
    public String getGameOverReason() { return gameOverReason; }
    // Setter pesan alasan berakhirnya permainan (null diubah menjadi string kosong)
    public void setGameOverReason(String gameOverReason) {
        this.gameOverReason = (gameOverReason != null) ? gameOverReason : "";
    }

    // Getter timer spawn musuh (ms)
    public int getEnemySpawnTimerMs() { return enemySpawnTimerMs; }
    // Setter timer spawn musuh (ms)
    public void setEnemySpawnTimerMs(int enemySpawnTimerMs) { this.enemySpawnTimerMs = enemySpawnTimerMs; }

    // Getter timer spawn domba (ms)
    public int getSheepSpawnTimerMs() { return sheepSpawnTimerMs; }
    // Setter timer spawn domba (ms)
    public void setSheepSpawnTimerMs(int sheepSpawnTimerMs) { this.sheepSpawnTimerMs = sheepSpawnTimerMs; }

    // Getter waktu tunda spawn domba baru akibat domba terbakar (ms)
    public int getSheepBurnSpawnDelayMs() { return sheepBurnSpawnDelayMs; }
    // Setter waktu tunda spawn domba baru (minimum 0 ms)
    public void setSheepBurnSpawnDelayMs(int sheepBurnSpawnDelayMs) { this.sheepBurnSpawnDelayMs = Math.max(0, sheepBurnSpawnDelayMs); }

    /**
     * Menjadwalkan satu domba pengganti setelah jeda {@code delayMs} ketika ada domba yang mati (Gone).
     */
    public void queueSheepReplacement(int delayMs) {
        pendingSheepReplacements++;
        if (pendingSheepReplacements == 1 || sheepRespawnTimerMs <= 0) {
            sheepRespawnTimerMs = Math.max(0, delayMs);
        }
    }

    /**
     * Mengambil satu antrean domba pengganti dan menyiapkan timer untuk antrean berikutnya bila masih ada.
     */
    public void consumeSheepReplacement(int nextDelayMs) {
        if (pendingSheepReplacements > 0) {
            pendingSheepReplacements--;
        }
        sheepRespawnTimerMs = (pendingSheepReplacements > 0) ? Math.max(0, nextDelayMs) : 0;
    }

    public int getPendingSheepReplacements() { return pendingSheepReplacements; }
    public int getSheepRespawnTimerMs() { return sheepRespawnTimerMs; }
    public void setSheepRespawnTimerMs(int sheepRespawnTimerMs) { this.sheepRespawnTimerMs = Math.max(0, sheepRespawnTimerMs); }

    public int getCurrentWave() { return currentWave; }
    public void setCurrentWave(int currentWave) { this.currentWave = Math.max(1, currentWave); }

    public int getWaveTimerMs() { return waveTimerMs; }
    public void setWaveTimerMs(int waveTimerMs) { this.waveTimerMs = Math.max(0, waveTimerMs); }

    public int getWaveBannerTimerMs() { return waveBannerTimerMs; }
    public void setWaveBannerTimerMs(int waveBannerTimerMs) { this.waveBannerTimerMs = Math.max(0, waveBannerTimerMs); }

    // Getter state tombol spawn Warrior
    public SpawnButtonState getWarriorSpawnState() { return warriorSpawnState; }
    // Getter state tombol spawn Monk
    public SpawnButtonState getMonkSpawnState() { return monkSpawnState; }

    /**
     * Mengambil state tombol spawn sesuai peran unit yang diminta.
     *
     * @param role peran unit (MONK atau WARRIOR)
     * @return objek SpawnButtonState terkait, atau null jika peran tidak punya tombol spawn
     */
    public SpawnButtonState getSpawnButtonState(UnitRole role) {
        if (role == UnitRole.MONK) return monkSpawnState;
        if (role == UnitRole.WARRIOR) return warriorSpawnState;
        return null;
    }
}
