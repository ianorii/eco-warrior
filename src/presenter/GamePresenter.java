/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : GamePresenter.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Presenter utama yang menjalankan game loop 10 FPS serta mengorkestrasi
             AI musuh, input tap pemain, spawner, combat, skor, dan status jeda.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import model.Faction;
import model.GameConfig;
import model.GameState;
import model.GameStatus;
import model.Sheep;
import model.SpawnButtonState;
import model.TiledMap;
import model.Unit;
import model.UnitRole;
import model.VisualEffect;

import java.awt.event.KeyEvent;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

public class GamePresenter implements GameContract.Presenter {
    private static final int ANIM_FPS = 10;
    private static final long ANIM_PERIOD_MS = 1000 / ANIM_FPS;

    private static final int[][] WANDER_DIRS = {
        { 0, -1}, { 0, 1}, {-1, 0}, { 1, 0},
        {-1, -1}, { 1, -1}, {-1, 1}, { 1, 1}
    };

    private GameContract.View view;
    private final TiledMap model;

    private final GameState gameState = new GameState();
    private final EffectManager effectManager = new EffectManager();
    private final PathfindingService pathfindingService;
    private final ScoreService scoreService = new ScoreService();
    private final Spawner spawner = new Spawner();
    private final CombatResolver combatResolver = new CombatResolver();
    private final EnemyAI enemyAI = new EnemyAI();
    private final InputResolver inputResolver = new InputResolver();
    private final Random wanderRandom = new Random();

    private boolean sessionStarted = false;
    private ScheduledExecutorService animScheduler;
    private ScheduledFuture<?> animTask;

    /**
     * Menyiapkan seluruh service RTS, entitas awal arena, dan loop permainan.
     */
    public GamePresenter(GameContract.View view, TiledMap model) {
        this.view = view;
        this.model = model;
        this.pathfindingService = new PathfindingService(model);
        this.spawner.spawnInitialEntities(this.gameState, model);

        if (view != null) {
            view.setPresenter(this);
        }
        initAnimation();
    }

    private void initAnimation() {
        animScheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "game-animation");
            thread.setDaemon(true);
            return thread;
        });
        startAnimation();
    }

    private void tick() {
        if (gameState.isPaused()) {
            return;
        }

        int deltaMs = (int) ANIM_PERIOD_MS;
        if (model != null) {
            model.updateAnimation();
        }

        if (sessionStarted && gameState.isRunning()) {
            scoreService.updateSurvivalScore(gameState, deltaMs);
            combatResolver.updateProjectiles(gameState, effectManager);
            combatResolver.updateBurningSheep(gameState, deltaMs);

            if (!evaluateGameOver()) {
                updateSheepBehaviorAndAnimations(deltaMs);
                enemyAI.updateUnits(gameState, model, pathfindingService, combatResolver, effectManager, scoreService, deltaMs);
                if (!evaluateGameOver()) {
                    spawner.update(gameState, model, deltaMs);
                    effectManager.update(deltaMs);
                }
            }
        }

        if (view != null) {
            view.refresh();
        }
    }

    /**
     * Memeriksa dua kondisi kekalahan: seluruh domba habis atau seluruh unit player habis
     * (tetap Game Over meskipun cooldown spawn tombol Warrior/Monk sudah siap).
     */
    public boolean evaluateGameOver() {
        if (!gameState.isRunning()) {
            return gameState.isGameOver();
        }
        if (gameState.countActiveSheep() == 0) {
            gameState.setGameOverReason("Semua domba telah habis!");
            gameState.setStatus(GameStatus.GAME_OVER);
            return true;
        }
        if (gameState.countUnitsByFaction(Faction.PLAYER) == 0) {
            gameState.setGameOverReason("Semua karakter player telah habis!");
            gameState.setStatus(GameStatus.GAME_OVER);
            return true;
        }
        return false;
    }

    private void updateSheepBehaviorAndAnimations(int deltaMs) {
        if (model == null) return;

        int tw = (model.getTileWidth() > 0) ? model.getTileWidth() : 32;
        int th = (model.getTileHeight() > 0) ? model.getTileHeight() : 32;
        int wanderIntervalMs = GameConfig.getInt("rts.sheep.wanderIntervalMs", 2500);
        int moveSpeedPx = GameConfig.getInt("rts.sheep.moveSpeedPx", 3);
        int burningSpeedPx = GameConfig.getInt("rts.sheep.burningSpeedPx", 4);

        for (Sheep sheep : gameState.getSheepList()) {
            if (sheep == null || sheep.isGone()) continue;

            if (sheep.isNormal()) {
                if (sheep.hasMoveTarget()) {
                    stepSheepTowardTarget(sheep, tw, th, moveSpeedPx);
                } else {
                    sheep.setWanderTimerMs(sheep.getWanderTimerMs() + deltaMs);
                    if (sheep.getWanderTimerMs() >= wanderIntervalMs) {
                        sheep.setWanderTimerMs(0);
                        if (wanderRandom.nextBoolean()) {
                            pickRandomWanderTileForSheep(sheep, tw, th);
                        } else {
                            sheep.setAnim(wanderRandom.nextBoolean() ? Sheep.Anim.GRASS : Sheep.Anim.IDLE);
                        }
                    }
                }
            } else if (sheep.isBurning()) {
                moveBurningSheepTowardNearestMonk(sheep, tw, th, burningSpeedPx);
            }
            sheep.updateAnimation(deltaMs);
        }
    }

    private void moveBurningSheepTowardNearestMonk(Sheep sheep, int tw, int th, int speedPx) {
        Unit nearestMonk = findNearestPlayerMonk(sheep, tw, th);
        if (nearestMonk == null) {
            sheep.clearPath();
            sheep.setAnim(Sheep.Anim.IDLE);
            return;
        }

        int monkCol = nearestMonk.getTileCol(tw);
        int monkRow = nearestMonk.getTileRow(th);
        if (pathfindingService.isWithinActionRange(sheep.getTileCol(), sheep.getTileRow(), monkCol, monkRow, 1)) {
            sheep.clearPath();
            sheep.setAnim(Sheep.Anim.IDLE);
            return;
        }

        if (sheep.getPath().isEmpty()
                || sheep.getWaypointIdx() >= sheep.getPath().size()
                || sheep.getGoalCol() != monkCol
                || sheep.getGoalRow() != monkRow) {
            sheep.setPath(pathfindingService.findPathToRangeForSheep(sheep, monkCol, monkRow, 1));
            sheep.setWaypointIdx(0);
            sheep.setGoalCol(monkCol);
            sheep.setGoalRow(monkRow);
        }

        pathfindingService.stepSheepAlongPath(sheep, speedPx);
    }

    private Unit findNearestPlayerMonk(Sheep sheep, int tw, int th) {
        Unit best = null;
        int bestDist = Integer.MAX_VALUE;
        for (Unit u : gameState.getUnits()) {
            if (u == null || !u.isAlive() || u.getFaction() != Faction.PLAYER || u.getRole() != UnitRole.MONK) {
                continue;
            }
            int dist = Math.abs(u.getTileCol(tw) - sheep.getTileCol())
                     + Math.abs(u.getTileRow(th) - sheep.getTileRow());
            if (dist < bestDist) {
                bestDist = dist;
                best = u;
            }
        }
        return best;
    }

    private void pickRandomWanderTileForSheep(Sheep sheep, int tw, int th) {
        int curCol = sheep.getTileCol();
        int curRow = sheep.getTileRow();
        int curReg = model.getTileRegion(curCol, curRow);
        int startIdx = wanderRandom.nextInt(WANDER_DIRS.length);

        for (int i = 0; i < WANDER_DIRS.length; i++) {
            int[] d = WANDER_DIRS[(startIdx + i) % WANDER_DIRS.length];
            int nc = curCol + d[0];
            int nr = curRow + d[1];
            int nReg = model.getTileRegion(nc, nr);
            if (nReg == TiledMap.REGION_NONE || nReg == TiledMap.REGION_CONNECT || nReg != curReg) {
                continue;
            }
            if (!isTileOccupiedByAnySheepOrUnit(nc, nr, sheep, tw, th)) {
                sheep.setMoveTarget(nc, nr);
                sheep.setFacingLeft(d[0] < 0);
                sheep.setAnim(Sheep.Anim.MOVE);
                return;
            }
        }
    }

    private boolean isTileOccupiedByAnySheepOrUnit(int col, int row, Sheep self, int tw, int th) {
        for (Sheep s : gameState.getSheepList()) {
            if (s != null && s != self && !s.isGone() && s.getTileCol() == col && s.getTileRow() == row) {
                return true;
            }
        }
        for (Unit u : gameState.getUnits()) {
            if (u != null && u.isAlive() && u.getTileCol(tw) == col && u.getTileRow(th) == row) {
                return true;
            }
        }
        return false;
    }

    private void stepSheepTowardTarget(Sheep sheep, int tw, int th, int speedPx) {
        int targetX = sheep.getMoveTargetCol() * tw + (tw / 2) - 32;
        int targetY = sheep.getMoveTargetRow() * th + (th / 2) - 32;
        int dx = targetX - sheep.getX();
        int dy = targetY - sheep.getY();

        if (dx == 0 && dy == 0) {
            sheep.placeAtTile(sheep.getMoveTargetCol(), sheep.getMoveTargetRow(), tw, th);
            sheep.clearMoveTarget();
            sheep.setAnim(Sheep.Anim.IDLE);
            return;
        }

        int stepX = (dx == 0) ? 0 : Integer.signum(dx) * Math.min(Math.abs(dx), speedPx);
        int stepY = (dy == 0) ? 0 : Integer.signum(dy) * Math.min(Math.abs(dy), speedPx);
        if (stepX < 0) sheep.setFacingLeft(true);
        else if (stepX > 0) sheep.setFacingLeft(false);

        sheep.setX(sheep.getX() + stepX);
        sheep.setY(sheep.getY() + stepY);
        sheep.syncTileFromPixels(tw, th);
        sheep.setAnim(Sheep.Anim.MOVE);

        if (sheep.getX() == targetX && sheep.getY() == targetY) {
            sheep.clearMoveTarget();
            sheep.setAnim(Sheep.Anim.IDLE);
        }
    }

    public void startAnimation() {
        if (animScheduler == null || (animTask != null && !animTask.isDone())) {
            return;
        }
        animTask = animScheduler.scheduleAtFixedRate(this::tick, 0, ANIM_PERIOD_MS, TimeUnit.MILLISECONDS);
    }

    public void stopAnimation() {
        if (animTask != null) {
            animTask.cancel(false);
            animTask = null;
        }
    }

    @Override
    public void handleKeyPressed(int keyCode) {
        if (keyCode == KeyEvent.VK_ESCAPE || keyCode == KeyEvent.VK_P) {
            togglePause();
            return;
        }
        if (gameState.isPaused()) {
            return;
        }
        if (keyCode == KeyEvent.VK_1 || keyCode == KeyEvent.VK_NUMPAD1) {
            onSpawnWarriorClicked();
        } else if (keyCode == KeyEvent.VK_2 || keyCode == KeyEvent.VK_NUMPAD2) {
            onSpawnMonkClicked();
        }
    }

    @Override
    public void handleTileTap(int tileCol, int tileRow) {
        if (!sessionStarted || !gameState.isRunning()) {
            return;
        }
        if (inputResolver.resolveTileTap(tileCol, tileRow, gameState, model, pathfindingService) && view != null) {
            view.refresh();
        }
    }

    @Override
    public void onViewShown() {
        if (!sessionStarted) {
            sessionStarted = true;
            if (view != null) {
                view.refresh();
            }
        }
    }

    @Override
    public void restartGame() {
        effectManager.clear();
        gameState.reset();
        spawner.spawnInitialEntities(gameState, model);
        sessionStarted = true;
        if (view != null) {
            view.refresh();
        }
    }

    @Override
    public boolean onSpawnWarriorClicked() {
        return handleManualSpawn(UnitRole.WARRIOR);
    }

    @Override
    public boolean onSpawnMonkClicked() {
        return handleManualSpawn(UnitRole.MONK);
    }

    @Override
    public boolean canDropPlayerAt(UnitRole role, int tileCol, int tileRow) {
        if (!sessionStarted || !gameState.isRunning()) {
            return false;
        }
        return spawner.canDropPlayerUnitAt(gameState, model, role, tileCol, tileRow);
    }

    @Override
    public boolean onSpawnPlayerAtTile(UnitRole role, int tileCol, int tileRow) {
        if (!sessionStarted || !gameState.isRunning()) {
            return false;
        }
        boolean spawned = spawner.requestDropPlayerSpawn(gameState, model, role, tileCol, tileRow);
        if (spawned && view != null) {
            view.refresh();
        }
        return spawned;
    }

    private boolean handleManualSpawn(UnitRole role) {
        if (!sessionStarted || !gameState.isRunning()) {
            return false;
        }
        boolean spawned = spawner.requestManualPlayerSpawn(gameState, model, role);
        if (spawned && view != null) {
            view.refresh();
        }
        return spawned;
    }

    @Override
    public void togglePause() {
        if (isGameOver()) return;
        gameState.setStatus(gameState.isPaused() ? GameStatus.RUNNING : GameStatus.PAUSED);
        if (view != null) {
            view.refresh();
        }
    }

    @Override
    public void resumeGame() {
        if (gameState.isPaused()) {
            gameState.setStatus(GameStatus.RUNNING);
            if (view != null) {
                view.refresh();
            }
        }
    }

    public GameContract.View getView() { return view; }
    public void setView(GameContract.View view) { this.view = view; }

    @Override
    public TiledMap getModel() { return model; }

    @Override
    public List<VisualEffect> getEffects() { return effectManager.getEffects(); }

    @Override
    public List<Unit> getUnits() { return Collections.unmodifiableList(gameState.getUnits()); }

    @Override
    public List<Sheep> getSheep() { return Collections.unmodifiableList(gameState.getSheepList()); }

    @Override
    public int getScore() { return gameState.getScore(); }

    @Override
    public int getActiveSheepCount() { return gameState.countActiveSheep(); }

    @Override
    public int getBurningSheepCount() { return gameState.countBurningSheep(); }

    @Override
    public int getEnemyCount() { return gameState.countUnitsByFaction(Faction.ENEMY); }

    @Override
    public int getPlayerUnitCount() { return gameState.countUnitsByFaction(Faction.PLAYER); }

    @Override
    public int getPlayerMaxCount() { return spawner.getPlayerMaxCount(); }

    @Override
    public SpawnButtonState getWarriorSpawnState() { return gameState.getWarriorSpawnState(); }

    @Override
    public SpawnButtonState getMonkSpawnState() { return gameState.getMonkSpawnState(); }

    @Override
    public boolean isPaused() { return gameState.isPaused() && !isGameOver(); }

    @Override
    public boolean isGameOver() { return gameState.isGameOver(); }

    @Override
    public String getGameOverReason() { return gameState.getGameOverReason(); }

    public GameState getGameState() { return gameState; }
    public PathfindingService getPathfindingService() { return pathfindingService; }
    public Spawner getSpawner() { return spawner; }
    public CombatResolver getCombatResolver() { return combatResolver; }
    public EnemyAI getEnemyAI() { return enemyAI; }
    public EffectManager getEffectManager() { return effectManager; }
    public ScoreService getScoreService() { return scoreService; }
}
