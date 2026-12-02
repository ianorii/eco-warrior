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

public class GameState {
    private final List<Unit> units = new CopyOnWriteArrayList<>();
    private final List<Sheep> sheepList = new CopyOnWriteArrayList<>();

    private int score = 0;
    private long elapsedTimeMs = 0;
    private int survivalTickRemainderMs = 0;
    private int killsCount = 0;
    private int healsCount = 0;

    private GameStatus status = GameStatus.RUNNING;
    private String gameOverReason = "";

    private int enemySpawnTimerMs = 0;
    private int sheepSpawnTimerMs = 0;
    private int sheepBurnSpawnDelayMs = 0;

    private final SpawnButtonState warriorSpawnState = new SpawnButtonState(UnitRole.WARRIOR, 7000);
    private final SpawnButtonState monkSpawnState = new SpawnButtonState(UnitRole.MONK, 9000);

    private int nextUnitId = 1;
    private int nextSheepId = 1;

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
        warriorSpawnState.reset(warriorSpawnState.getCooldownDurationMs(), 0, true);
        monkSpawnState.reset(monkSpawnState.getCooldownDurationMs(), 0, true);
        nextUnitId = 1;
        nextSheepId = 1;
    }

    public int allocateUnitId() {
        return nextUnitId++;
    }

    public int allocateSheepId() {
        return nextSheepId++;
    }

    public void addUnit(Unit unit) {
        if (unit != null && !units.contains(unit)) {
            units.add(unit);
        }
    }

    public void removeUnit(Unit unit) {
        if (unit != null) {
            clearTargetReferences(unit);
            units.remove(unit);
        }
    }

    public void addSheep(Sheep sheep) {
        if (sheep != null && !sheepList.contains(sheep)) {
            sheepList.add(sheep);
        }
    }

    public void removeSheep(Sheep sheep) {
        if (sheep != null) {
            clearSheepReferences(sheep);
            sheepList.remove(sheep);
        }
    }

    /**
     * Membersihkan seluruh referensi target unit yang sudah mati dari unit lain
     * agar tidak terjadi crash atau pengejaran target tidak valid.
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
     */
    public void clearSheepReferences(Sheep sheep) {
        if (sheep == null) return;
        for (Unit u : units) {
            if (u != null && u.getTargetSheep() == sheep) {
                u.clearTargetsAndReturnIdle();
            }
        }
    }

    public int countUnitsByFaction(Faction faction) {
        int count = 0;
        for (Unit u : units) {
            if (u != null && u.isAlive() && u.getFaction() == faction) {
                count++;
            }
        }
        return count;
    }

    public int countActiveSheep() {
        int count = 0;
        for (Sheep s : sheepList) {
            if (s != null && !s.isGone()) {
                count++;
            }
        }
        return count;
    }

    public int countBurningSheep() {
        int count = 0;
        for (Sheep s : sheepList) {
            if (s != null && s.isBurning()) {
                count++;
            }
        }
        return count;
    }

    public List<Unit> getUnits() { return units; }
    public List<Sheep> getSheepList() { return sheepList; }

    public int getScore() { return score; }
    public void setScore(int score) { this.score = Math.max(0, score); }
    public void addScore(int delta) { this.score = Math.max(0, this.score + delta); }

    public long getElapsedTimeMs() { return elapsedTimeMs; }
    public void addElapsedTimeMs(int deltaMs) { this.elapsedTimeMs += Math.max(0, deltaMs); }

    public int getSurvivalTickRemainderMs() { return survivalTickRemainderMs; }
    public void setSurvivalTickRemainderMs(int survivalTickRemainderMs) { this.survivalTickRemainderMs = survivalTickRemainderMs; }

    public int getKillsCount() { return killsCount; }
    public void incrementKills() { this.killsCount++; }

    public int getHealsCount() { return healsCount; }
    public void incrementHeals() { this.healsCount++; }

    public GameStatus getStatus() { return status; }
    public void setStatus(GameStatus status) { this.status = status; }
    public boolean isRunning() { return status == GameStatus.RUNNING; }
    public boolean isPaused() { return status == GameStatus.PAUSED; }
    public boolean isGameOver() { return status == GameStatus.GAME_OVER; }

    public String getGameOverReason() { return gameOverReason; }
    public void setGameOverReason(String gameOverReason) {
        this.gameOverReason = (gameOverReason != null) ? gameOverReason : "";
    }

    public int getEnemySpawnTimerMs() { return enemySpawnTimerMs; }
    public void setEnemySpawnTimerMs(int enemySpawnTimerMs) { this.enemySpawnTimerMs = enemySpawnTimerMs; }

    public int getSheepSpawnTimerMs() { return sheepSpawnTimerMs; }
    public void setSheepSpawnTimerMs(int sheepSpawnTimerMs) { this.sheepSpawnTimerMs = sheepSpawnTimerMs; }

    public int getSheepBurnSpawnDelayMs() { return sheepBurnSpawnDelayMs; }
    public void setSheepBurnSpawnDelayMs(int sheepBurnSpawnDelayMs) { this.sheepBurnSpawnDelayMs = Math.max(0, sheepBurnSpawnDelayMs); }

    public SpawnButtonState getWarriorSpawnState() { return warriorSpawnState; }
    public SpawnButtonState getMonkSpawnState() { return monkSpawnState; }

    public SpawnButtonState getSpawnButtonState(UnitRole role) {
        if (role == UnitRole.MONK) return monkSpawnState;
        if (role == UnitRole.WARRIOR) return warriorSpawnState;
        return null;
    }
}
