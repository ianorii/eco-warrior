/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : GamePresenter.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Presenter utama (koordinator) yang menjalankan game loop dan
             menghubungkan GameView dengan model peta serta modul-modul logika
             (CollisionManager, PlayerController, NpcController, EffectManager).
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import model.Character;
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
    private static final int ANIM_FPS = 10;                     // Animasi berjalan 10 FPS
    private static final long ANIM_PERIOD_MS = 1000 / ANIM_FPS; // Periode per tick (100 ms)

    private static final int[][] WANDER_DIRS = {
        { 0, -1}, { 0, 1}, {-1, 0}, { 1, 0},
        {-1, -1}, { 1, -1}, {-1, 1}, { 1, 1}
    };

    private GameContract.View view;
    private TiledMap model;

    // Modul mode klasik / sandbox (dipertahankan untuk kompatibilitas)
    private final boolean rtsMode;
    private final NpcController npcController;
    private final EffectManager effectManager;
    private final CollisionManager collisionManager;
    private final CombatManager combatManager;
    private final Pathfinder pathfinder;
    private final PlayerController playerController;

    // Modul mode RTS Castle vs Pemukiman
    private final GameState gameState;
    private final PathfindingService pathfindingService;
    private final ScoreService scoreService;
    private final Spawner spawner;
    private final CombatResolver combatResolver;
    private final EnemyAI enemyAI;
    private final InputResolver inputResolver;
    private final Random wanderRandom = new Random();
    private boolean sessionStarted = false;

    private ScheduledExecutorService animScheduler;
    private ScheduledFuture<?> animTask;

    /**
     * Constructor RTS utama (Castle vs Pemukiman): memulai simulasi RTS penuh
     * saat halaman game mulai tampil (onViewShown / startRtsSession).
     *
     * @param view  view halaman permainan (kontrak GameContract.View)
     * @param model objek peta permainan TiledMap
     */
    public GamePresenter(GameContract.View view, TiledMap model) {
        this.view = view;
        this.model = model;
        this.rtsMode = true;

        this.npcController = new NpcController();
        this.effectManager = new EffectManager();
        this.collisionManager = new CollisionManager(model, null, this.npcController);
        this.combatManager = new CombatManager();
        this.pathfinder = new Pathfinder(model, this.collisionManager);
        this.playerController = new PlayerController(null, model, this.collisionManager, this.combatManager, this.npcController, this.effectManager);

        this.gameState = new GameState();
        this.pathfindingService = new PathfindingService(model);
        this.scoreService = new ScoreService();
        this.spawner = new Spawner();
        this.combatResolver = new CombatResolver();
        this.enemyAI = new EnemyAI();
        this.inputResolver = new InputResolver();

        this.spawner.spawnInitialEntities(this.gameState, model);

        if (view != null) {
            view.setPresenter(this);
        }

        initAnimation();
    }

    /**
     * Constructor dengan karakter kustom (mode sandbox kompatibilitas untuk Character/Warrior/Archer/Monk).
     *
     * @param view      view halaman permainan (kontrak GameContract.View)
     * @param model     objek peta permainan TiledMap
     * @param character objek model karakter pemain
     */
    public GamePresenter(GameContract.View view, TiledMap model, Character character) {
        this.view = view;
        this.model = model;
        this.rtsMode = false;
        this.sessionStarted = true;

        Character player = (character != null) ? character : new Character(320, 260);
        this.npcController = new NpcController();
        this.effectManager = new EffectManager();
        this.collisionManager = new CollisionManager(model, player, this.npcController);
        this.combatManager = new CombatManager();
        this.pathfinder = new Pathfinder(model, this.collisionManager);
        this.npcController.setNavigationDependencies(model, this.collisionManager, this.pathfinder);
        this.playerController = new PlayerController(player, model, this.collisionManager, this.combatManager, this.npcController, this.effectManager);

        this.gameState = new GameState();
        this.pathfindingService = new PathfindingService(model);
        this.scoreService = new ScoreService();
        this.spawner = new Spawner();
        this.combatResolver = new CombatResolver();
        this.enemyAI = new EnemyAI();
        this.inputResolver = new InputResolver();

        if (view != null) {
            view.setPresenter(this);
        }

        initAnimation();
    }

    /**
     * Menyiapkan penjadwal animasi untuk memutakhirkan game loop secara berkala.
     */
    private void initAnimation() {
        animScheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "game-animation");
            thread.setDaemon(true);
            return thread;
        });

        startAnimation();
    }

    /**
     * Satu siklus game loop : perbarui mode RTS (atau sandbox kompatibilitas) lalu refresh view.
     */
    private void tick() {
        if (gameState.isPaused()) {
            return;
        }

        int deltaMs = (int) ANIM_PERIOD_MS;
        if (model != null) {
            model.updateAnimation();
        }

        if (rtsMode) {
            if (sessionStarted && gameState.isRunning()) {
                scoreService.updateSurvivalScore(gameState, deltaMs);
                combatResolver.updateProjectiles(gameState, effectManager);
                combatResolver.updateBurningSheep(gameState, deltaMs);

                // Kondisi kalah: game over tepat ketika tidak ada domba tersisa (jumlah domba = 0)
                if (gameState.countActiveSheep() == 0) {
                    gameState.setStatus(GameStatus.GAME_OVER);
                } else {
                    updateSheepBehaviorAndAnimations(deltaMs);
                    enemyAI.updateUnits(gameState, model, pathfindingService, combatResolver, effectManager, scoreService, deltaMs);
                    spawner.update(gameState, model, deltaMs);
                    effectManager.update(deltaMs);
                }
            }
        } else {
            playerController.update(deltaMs);
            npcController.update(deltaMs, playerController.getCharacter());
            combatManager.updateProjectiles(effectManager, model, npcController.getNpcs());
            effectManager.update(deltaMs);
        }

        if (view != null) {
            view.refresh();
        }
    }

    /**
     * Memperbarui gerakan santai (wander) domba Normal, pergerakan domba Burning
     * mendekati Monk terdekat, dan frame animasi seluruh domba.
     */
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

    /**
     * Menggerakkan domba yang sedang terbakar mendekati unit Monk player terdekat.
     */
    private void moveBurningSheepTowardNearestMonk(Sheep sheep, int tw, int th, int speedPx) {
        Unit nearestMonk = findNearestPlayerMonk(sheep, tw, th);
        if (nearestMonk == null) {
            sheep.clearPath();
            sheep.setAnim(Sheep.Anim.IDLE);
            return;
        }

        int monkCol = nearestMonk.getTileCol(tw);
        int monkRow = nearestMonk.getTileRow(th);
        int sheepCol = sheep.getTileCol();
        int sheepRow = sheep.getTileRow();

        if (pathfindingService.isWithinActionRange(sheepCol, sheepRow, monkCol, monkRow, 1)) {
            sheep.clearPath();
            sheep.setAnim(Sheep.Anim.IDLE);
            return;
        }

        if (sheep.getPath().isEmpty()
                || sheep.getWaypointIdx() >= sheep.getPath().size()
                || sheep.getGoalCol() != monkCol
                || sheep.getGoalRow() != monkRow) {
            List<int[]> path = pathfindingService.findPathToRangeForSheep(sheep, monkCol, monkRow, 1);
            sheep.setPath(path);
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

    /**
     * Memulai timer animasi jika belum berjalan.
     */
    public void startAnimation() {
        if (animScheduler == null || (animTask != null && !animTask.isDone())) {
            return;
        }

        animTask = animScheduler.scheduleAtFixedRate(
            this::tick, 0, ANIM_PERIOD_MS, TimeUnit.MILLISECONDS
        );
    }

    /**
     * Menghentikan timer animasi (misalnya saat jeda atau keluar permainan).
     */
    public void stopAnimation() {
        if (animTask != null) {
            animTask.cancel(false);
            animTask = null;
        }
    }

    // --- Delegasi Input & Pergerakan Pemain ---

    @Override
    public void handleKeyPressed(int keyCode) {
        if (keyCode == KeyEvent.VK_ESCAPE || keyCode == KeyEvent.VK_P) {
            togglePause();
            return;
        }
        if (gameState.isPaused()) {
            return;
        }
        if (rtsMode) {
            if (keyCode == KeyEvent.VK_1 || keyCode == KeyEvent.VK_NUMPAD1) {
                onSpawnWarriorClicked();
                return;
            }
            if (keyCode == KeyEvent.VK_2 || keyCode == KeyEvent.VK_NUMPAD2) {
                onSpawnMonkClicked();
                return;
            }
        }
        playerController.handleKeyPressed(keyCode);
    }

    @Override
    public void handleKeyReleased(int keyCode) {
        if (gameState.isPaused()) {
            return;
        }
        if (playerController.handleKeyReleased(keyCode) && view != null) {
            view.refresh();
        }
    }

    /**
     * Menangani klik mouse pada layar permainan (diteruskan ke tap tile di mode RTS).
     *
     * @param mouseX koordinat X klik mouse (piksel)
     * @param mouseY koordinat Y klik mouse (piksel)
     */
    @Override
    public void handleMouseClicked(int mouseX, int mouseY) {
        if (rtsMode) {
            if (model == null) return;
            int tw = (model.getTileWidth() > 0) ? model.getTileWidth() : 32;
            int th = (model.getTileHeight() > 0) ? model.getTileHeight() : 32;
            handleTileTap(Math.floorDiv(mouseX, tw), Math.floorDiv(mouseY, th));
        } else {
            npcController.moveMonkToPixel(mouseX, mouseY);
        }
    }

    /**
     * Menangani input tap koordinat tile dari View ke InputResolver.
     */
    @Override
    public void handleTileTap(int tileCol, int tileRow) {
        if (!rtsMode || !sessionStarted || !gameState.isRunning()) {
            return;
        }
        boolean accepted = inputResolver.resolveTileTap(tileCol, tileRow, gameState, model, pathfindingService);
        if (accepted && view != null) {
            view.refresh();
        }
    }

    /**
     * Dipanggil View ketika panel game mulai tampil di layar agar simulasi RTS mulai berjalan.
     */
    @Override
    public void onViewShown() {
        if (rtsMode && !sessionStarted) {
            sessionStarted = true;
            if (view != null) {
                view.refresh();
            }
        }
    }

    /**
     * Mengulang sesi permainan RTS dari awal setelah Game Over atau saat restart manual.
     */
    @Override
    public void restartGame() {
        effectManager.clear();
        gameState.reset();
        if (rtsMode) {
            spawner.spawnInitialEntities(gameState, model);
            sessionStarted = true;
        }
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

    private boolean handleManualSpawn(UnitRole role) {
        if (!rtsMode || !sessionStarted || !gameState.isRunning()) {
            return false;
        }
        boolean spawned = spawner.requestManualPlayerSpawn(gameState, model, role);
        if (spawned && view != null) {
            view.refresh();
        }
        return spawned;
    }

    /**
     * Mengubah status jeda permainan (berjalan <-> dijeda).
     */
    @Override
    public void togglePause() {
        if (isGameOver()) return;
        if (gameState.isPaused()) {
            gameState.setStatus(GameStatus.RUNNING);
        } else if (gameState.isRunning()) {
            gameState.setStatus(GameStatus.PAUSED);
        }
        if (view != null) {
            view.refresh();
        }
    }

    /**
     * Melanjutkan kembali permainan yang sedang dijeda.
     */
    @Override
    public void resumeGame() {
        if (gameState.isPaused()) {
            gameState.setStatus(GameStatus.RUNNING);
            if (view != null) {
                view.refresh();
            }
        }
    }

    public void moveCharacter(int dx, int dy) {
        Character c = playerController.getCharacter();
        if (c != null) {
            c.move(dx, dy);
            if (view != null) {
                view.refresh();
            }
        }
    }

    public void setCharacterAnimation(Character.Animation animation) {
        Character c = playerController.getCharacter();
        if (c != null) {
            c.setAnimation(animation);
            if (view != null) {
                view.refresh();
            }
        }
    }

    // --- Akses Model & View ---

    @Override
    public TiledMap getModel() {
        return model;
    }

    public void setModel(TiledMap model) {
        this.model = model;
        this.collisionManager.setModel(model);
        this.pathfinder.setModel(model);
        this.npcController.setModel(model);
        this.playerController.setModel(model);
    }

    @Override
    public Character getCharacter() {
        return playerController.getCharacter();
    }

    public void setCharacter(Character character) {
        this.playerController.setCharacter(character);
        this.collisionManager.setPlayer(this.playerController.getCharacter());
    }

    public GameContract.View getView() {
        return view;
    }

    public void setView(GameContract.View view) {
        this.view = view;
    }

    // --- Akses Modul NPC & Efek Visual ---

    public void addNpc(Character npc) {
        npcController.addNpc(npc);
    }

    public void removeNpc(Character npc) {
        npcController.removeNpc(npc);
    }

    @Override
    public List<Character> getNpcs() {
        return npcController.getNpcs();
    }

    public void addEffect(VisualEffect effect) {
        effectManager.addEffect(effect);
    }

    public void removeEffect(VisualEffect effect) {
        effectManager.removeEffect(effect);
    }

    @Override
    public List<VisualEffect> getEffects() {
        return effectManager.getEffects();
    }

    // --- Akses State RTS untuk View (Kontrak GameContract.Presenter) ---

    @Override
    public List<Unit> getUnits() {
        return rtsMode ? Collections.unmodifiableList(gameState.getUnits()) : Collections.emptyList();
    }

    @Override
    public List<Sheep> getSheep() {
        return rtsMode ? Collections.unmodifiableList(gameState.getSheepList()) : Collections.emptyList();
    }

    @Override
    public int getScore() {
        return gameState.getScore();
    }

    @Override
    public int getActiveSheepCount() {
        return gameState.countActiveSheep();
    }

    @Override
    public int getBurningSheepCount() {
        return gameState.countBurningSheep();
    }

    @Override
    public int getEnemyCount() {
        return gameState.countUnitsByFaction(Faction.ENEMY);
    }

    @Override
    public int getPlayerUnitCount() {
        return gameState.countUnitsByFaction(Faction.PLAYER);
    }

    @Override
    public int getPlayerMaxCount() {
        return spawner.getPlayerMaxCount();
    }

    @Override
    public SpawnButtonState getWarriorSpawnState() {
        return gameState.getWarriorSpawnState();
    }

    @Override
    public SpawnButtonState getMonkSpawnState() {
        return gameState.getMonkSpawnState();
    }

    @Override
    public boolean isPaused() {
        return gameState.isPaused() && !isGameOver();
    }

    @Override
    public boolean isGameOver() {
        return rtsMode && gameState.isGameOver();
    }

    public GameState getGameState() {
        return gameState;
    }

    public PathfindingService getPathfindingService() {
        return pathfindingService;
    }

    public Spawner getSpawner() {
        return spawner;
    }

    public CombatResolver getCombatResolver() {
        return combatResolver;
    }

    public EnemyAI getEnemyAI() {
        return enemyAI;
    }

    public InputResolver getInputResolver() {
        return inputResolver;
    }

    public ScoreService getScoreService() {
        return scoreService;
    }

    // --- Delegasi Validasi Okupansi & Walkability ---

    public boolean isTileOccupied(int col, int row) {
        return collisionManager.isTileOccupied(col, row);
    }

    public boolean isTileOccupiedByOther(int col, int row, Character self) {
        return collisionManager.isTileOccupiedByOther(col, row, self);
    }

    public boolean isTileWalkable(int col, int row) {
        return collisionManager.isTileWalkable(col, row);
    }

    public boolean isTileWalkableFor(int col, int row, Character self) {
        return collisionManager.isTileWalkableFor(col, row, self);
    }

    public boolean isCharacterPositionOccupiedByOther(Character mover, int posX, int posY) {
        return collisionManager.isCharacterPositionOccupiedByOther(mover, posX, posY);
    }

    public boolean isCharacterMoveAllowedFor(Character mover, int nextX, int nextY, int moverRegion) {
        return collisionManager.isCharacterMoveAllowedFor(mover, nextX, nextY, moverRegion);
    }

    public int getActiveRegion() {
        return playerController.getActiveRegion();
    }

    public void setActiveRegion(int activeRegion) {
        playerController.setActiveRegion(activeRegion);
    }

    public boolean isAttacking() {
        return playerController.isAttacking();
    }

    // --- Getter Modul Presenter (untuk akses langsung jika dibutuhkan) ---

    public CollisionManager getCollisionManager() {
        return collisionManager;
    }

    public PlayerController getPlayerController() {
        return playerController;
    }

    public NpcController getNpcController() {
        return npcController;
    }

    public EffectManager getEffectManager() {
        return effectManager;
    }

    public CombatManager getCombatManager() {
        return combatManager;
    }

    public Pathfinder getPathfinder() {
        return pathfinder;
    }
}
