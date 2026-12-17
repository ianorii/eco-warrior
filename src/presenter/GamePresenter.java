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
import model.GameSettings;
import model.GameState;
import model.GameStatus;
import model.PlayerSession;
import model.Sheep;
import model.SpawnButtonState;
import model.TiledMap;
import model.Unit;
import model.UnitRole;
import model.VisualEffect;
import presenter.contract.GamePresenterContract;
import view.contract.GameViewContract;

import java.awt.event.KeyEvent;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * Presenter utama halaman permainan yang menjalankan game loop 10 FPS serta mengorkestrasi
 * AI unit, perilaku domba, input tap/keyboard pemain, spawner, combat, skor, dan status jeda/Game Over.
 */
public class GamePresenter implements GamePresenterContract {
    /** Frekuensi pembaruan logika & animasi permainan (frame per detik). */
    private static final int ANIM_FPS = 20;
    /** Periode antar-tick game loop dalam milidetik. */
    private static final long ANIM_PERIOD_MS = 1000 / ANIM_FPS;

    /** Delapan vektor arah (ortogonal & diagonal) untuk wander acak domba Normal. */
    private static final int[][] WANDER_DIRS = {
        { 0, -1}, { 0, 1}, {-1, 0}, { 1, 0},
        {-1, -1}, { 1, -1}, {-1, 1}, { 1, 1}
    };

    /** Kontrak view permainan yang menerima permintaan render ulang. */
    private GameViewContract view;
    /** Model peta tile arena permainan. */
    private final TiledMap model;

    /** State runtime permainan (unit, domba, skor, timer, status). */
    private final GameState gameState = new GameState();
    /** Pengelola siklus hidup efek visual aktif. */
    private final EffectManager effectManager = new EffectManager();
    /** Layanan pencari jalur A* untuk unit dan domba. */
    private final PathfindingService pathfindingService;
    /** Layanan perhitungan skor bertahan hidup, kill, dan heal. */
    private final ScoreService scoreService = new ScoreService();
    /** Layanan spawn entitas awal, domba/musuh berkala, dan spawn unit Player. */
    private final Spawner spawner = new Spawner();
    /** Layanan penyelesaian combat, proyektil panah/dinamit, dan pembakaran/penyembuhan domba. */
    private final CombatResolver combatResolver = new CombatResolver();
    /** Pengendali AI unit musuh dan respons auto-attack unit Player. */
    private final EnemyAI enemyAI = new EnemyAI();
    /** Penerjemah tap tile pemain menjadi perintah gerak/aksi ke unit Player. */
    private final InputResolver inputResolver = new InputResolver();
    /** Generator acak untuk pergerakan wander domba Normal. */
    private final Random wanderRandom = new Random();
    /** Layanan pemutar BGM dan sound effect non-blocking. */
    private final SoundManager soundManager = new SoundManager();
    /** Navigator perpindahan halaman untuk kembali ke Menu utama. */
    private final PageNavigator navigator;
    /** Repositori penyimpanan skor ke database. */
    private final AchievementRepository achievementRepo;
    /** Sesi pemain aktif (username). */
    private final PlayerSession playerSession;
    /** Pengaturan global game (satu sumber kebenaran dengan Settings). */
    private final GameSettings gameSettings;

    /** Penanda apakah halaman permainan sudah tampil dan sesi simulasi aktif. */
    private boolean sessionStarted = false;
    /** Penanda agar skor sesi hanya disimpan sekali saat Game Over. */
    private boolean scoreSavedThisSession = false;
    /** Executor tunggal untuk menjalankan game loop terjadwal. */
    private ScheduledExecutorService animScheduler;
    /** Handle task terjadwal game loop agar dapat dihentikan/dimulai ulang. */
    private ScheduledFuture<?> animTask;

    /**
     * Menyiapkan seluruh service RTS, entitas awal arena, dan loop permainan.
     *
     * @param view  kontrak view permainan yang akan dihubungkan
     * @param model peta tile arena permainan
     */
    public GamePresenter(GameViewContract view, TiledMap model) {
        this(view, model, null, null, null, new GameSettings());
    }

    /**
     * Constructor lengkap dengan navigator, repositori skor, sesi pemain, dan pengaturan global.
     */
    public GamePresenter(GameViewContract view, TiledMap model, PageNavigator navigator,
                         AchievementRepository achievementRepo, PlayerSession playerSession,
                         GameSettings gameSettings) {
        this.view = view;
        this.model = model;
        this.navigator = navigator;
        this.achievementRepo = achievementRepo;
        this.playerSession = playerSession;
        this.gameSettings = (gameSettings != null) ? gameSettings : new GameSettings();
        this.pathfindingService = new PathfindingService(model);
        this.combatResolver.setSoundManager(this.soundManager);
        this.enemyAI.setSoundManager(this.soundManager);
        this.soundManager.applySettings(this.gameSettings);
        this.gameSettings.addChangeListener(() -> this.soundManager.applySettings(this.gameSettings));
        this.spawner.spawnInitialEntities(this.gameState, model);

        if (view != null) {
            view.setPresenter(this);
        }
        initAnimation();
    }

    /**
     * Menginisialisasi thread daemon penjadwal game loop dan langsung memulainya.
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
     * Satu siklus pembaruan simulasi permainan (10 FPS): melewati proses jika sedang jeda,
     * memperbarui animasi peta, skor, proyektil, domba terbakar, perilaku domba, AI unit,
     * spawner, efek visual, memeriksa kondisi Game Over, lalu menyegarkan View.
     */
    private void tick() {
        // Saat pause aktif, simulasi dan repaint tick dibekukan sementara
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

            // Evaluasi kekalahan setelah update burn sheep, lalu lanjutkan update AI & spawner jika masih berjalan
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
     *
     * @return true jika permainan berakhir (GAME_OVER)
     */
    public boolean evaluateGameOver() {
        if (!gameState.isRunning()) {
            return gameState.isGameOver();
        }
        if (gameState.countActiveSheep() == 0) {
            gameState.setGameOverReason("Semua domba telah habis!");
            gameState.setStatus(GameStatus.GAME_OVER);
            onGameOverEntered();
            return true;
        }
        if (gameState.countUnitsByFaction(Faction.PLAYER) == 0) {
            gameState.setGameOverReason("Semua karakter player telah habis!");
            gameState.setStatus(GameStatus.GAME_OVER);
            onGameOverEntered();
            return true;
        }
        return false;
    }

    private void onGameOverEntered() {
        soundManager.stopBgm();
        if (!scoreSavedThisSession && achievementRepo != null && playerSession != null) {
            scoreSavedThisSession = true;
            final String user = playerSession.getActiveUsername();
            final int fire = gameState.getHealsCount();
            final int destroyer = gameState.getKillsCount();
            Thread dbThread = new Thread(
                () -> scoreService.saveSessionAchievement(achievementRepo, user, fire, destroyer),
                "save-score-db"
            );
            dbThread.setDaemon(true);
            dbThread.start();
        }
    }

    /**
     * Memperbarui perilaku dan frame animasi seluruh domba aktif:
     * domba Normal berjalan acak/merumput, sedangkan domba Burning berlari mendekati Monk terdekat.
     *
     * @param deltaMs waktu berlalu sejak tick terakhir (ms)
     */
    private void updateSheepBehaviorAndAnimations(int deltaMs) {
        if (model == null) return;

        int tw = (model.getTileWidth() > 0) ? model.getTileWidth() : 32;
        int th = (model.getTileHeight() > 0) ? model.getTileHeight() : 32;
        int wanderIntervalMs = GameConfig.getInt("rts.sheep.wanderIntervalMs", 800);
        int moveSpeedPx = Math.max(1, GameConfig.getInt("rts.sheep.moveSpeedPx", 3) / 2);
        int burningSpeedPx = Math.max(2, GameConfig.getInt("rts.sheep.burningSpeedPx", 4) / 2);

        for (Sheep sheep : gameState.getSheepList()) {
            if (sheep == null || sheep.isGone()) continue;

            if (sheep.isNormal()) {
                List<int[]> path = sheep.getPath();
                if (path != null && sheep.getWaypointIdx() < path.size()) {
                    pathfindingService.stepSheepAlongPath(sheep, moveSpeedPx);
                    if (sheep.getWaypointIdx() >= path.size()) {
                        sheep.clearPath();
                        sheep.setAnim(Sheep.Anim.GRASS);
                        // Beri variasi jeda singkat sebelum memilih titik jalan acak berikutnya
                        sheep.setWanderTimerMs(wanderRandom.nextInt(Math.max(1, wanderIntervalMs / 2)));
                    }
                } else if (sheep.hasMoveTarget()) {
                    stepSheepTowardTarget(sheep, tw, th, moveSpeedPx);
                } else {
                    sheep.setWanderTimerMs(sheep.getWanderTimerMs() + deltaMs);
                    if (sheep.getWanderTimerMs() >= wanderIntervalMs) {
                        sheep.setWanderTimerMs(0);
                        pickRandomWanderTileForSheep(sheep, tw, th);
                    }
                }
            } else if (sheep.isBurning()) {
                moveBurningSheepTowardNearestMonk(sheep, tw, th, burningSpeedPx);
            }
            sheep.updateAnimation(deltaMs);
        }
    }

    /**
     * Mengarahkan domba yang sedang terbakar menuju jarak jangkauan Monk Player terdekat
     * menggunakan pathfinding A* agar lebih mudah diselamatkan.
     *
     * @param sheep   domba berstatus BURNING
     * @param tw      lebar tile dalam piksel
     * @param th      tinggi tile dalam piksel
     * @param speedPx kecepatan lari domba terbakar (piksel/tick)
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

    /**
     * Mencari unit Monk Player hidup terdekat dari posisi domba berdasarkan jarak Manhattan tile.
     *
     * @param sheep domba pencari pertolongan
     * @param tw    lebar tile dalam piksel
     * @param th    tinggi tile dalam piksel
     * @return unit Monk Player terdekat, atau {@code null} jika tidak ada Monk hidup
     */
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

    /**
     * Memilih tujuan tile acak berjarak 2-4 tile (di luar area Castle & tile Connect)
     * lalu membangun jalur A* agar domba Normal terus bergerak acak tidak diam di satu tempat.
     *
     * @param sheep domba yang akan berjalan
     * @param tw    lebar tile dalam piksel
     * @param th    tinggi tile dalam piksel
     */
    private void pickRandomWanderTileForSheep(Sheep sheep, int tw, int th) {
        int curCol = sheep.getTileCol();
        int curRow = sheep.getTileRow();
        int castleRegion = model.getCastleRegion();

        // Coba pilih tujuan acak berjarak 2-4 tile melalui A*
        for (int attempt = 0; attempt < 12; attempt++) {
            int dc = wanderRandom.nextInt(9) - 4; // -4 .. +4
            int dr = wanderRandom.nextInt(9) - 4;
            if (Math.abs(dc) + Math.abs(dr) < 2) continue;

            int nc = curCol + dc;
            int nr = curRow + dr;
            int nReg = model.getTileRegion(nc, nr);
            if (nReg == TiledMap.REGION_NONE || nReg == TiledMap.REGION_CONNECT) continue;
            if (castleRegion != TiledMap.REGION_NONE && nReg == castleRegion) continue;
            if (isTileOccupiedByAnySheepOrUnit(nc, nr, sheep, tw, th)) continue;

            List<int[]> path = pathfindingService.findPathForSheep(sheep, nc, nr);
            if (!path.isEmpty()) {
                sheep.setPath(path);
                sheep.setWaypointIdx(0);
                sheep.setGoalCol(nc);
                sheep.setGoalRow(nr);
                sheep.setAnim(Sheep.Anim.MOVE);
                return;
            }
        }

        // Fallback: langkah 1 tile acak di region yang sama jika area sekitar sempit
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

    /**
     * Memeriksa apakah tile (col, row) ditempati oleh domba lain atau unit hidup mana pun.
     *
     * @param col  indeks kolom tile
     * @param row  indeks baris tile
     * @param self domba penguji yang dikecualikan dari pemeriksaan
     * @param tw   lebar tile dalam piksel
     * @param th   tinggi tile dalam piksel
     * @return true jika tile sudah terisi
     */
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

    /**
     * Menggerakkan domba Normal satu langkah piksel menuju tile target wander-nya
     * dan mengembalikan animasi ke IDLE setelah tiba di titik tengah tile tujuan.
     *
     * @param sheep   domba yang bergerak
     * @param tw      lebar tile dalam piksel
     * @param th      tinggi tile dalam piksel
     * @param speedPx kecepatan gerak domba per tick (piksel)
     */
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
     * Memulai penjadwalan task game loop jika belum berjalan.
     */
    public void startAnimation() {
        if (animScheduler == null || (animTask != null && !animTask.isDone())) {
            return;
        }
        animTask = animScheduler.scheduleAtFixedRate(this::tick, 0, ANIM_PERIOD_MS, TimeUnit.MILLISECONDS);
    }

    /**
     * Menghentikan sementara task game loop terjadwal.
     */
    public void stopAnimation() {
        if (animTask != null) {
            animTask.cancel(false);
            animTask = null;
        }
    }

    /**
     * Menangani tombol pintasan keyboard: ESC/P untuk jeda, dan 1/2 untuk spawn cepat Warrior/Monk.
     *
     * @param keyCode kode tombol dari {@link KeyEvent}
     */
    @Override
    public void handleKeyPressed(int keyCode) {
        if (keyCode == KeyEvent.VK_SPACE || keyCode == KeyEvent.VK_ESCAPE) {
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

    /**
     * Meneruskan tap tile pemain ke {@link InputResolver} dan menyegarkan view jika perintah diterima.
     *
     * @param tileCol indeks kolom tile
     * @param tileRow indeks baris tile
     */
    @Override
    public void handleTileTap(int tileCol, int tileRow) {
        if (!sessionStarted || !gameState.isRunning()) {
            return;
        }
        if (inputResolver.resolveTileTap(tileCol, tileRow, gameState, model, pathfindingService) && view != null) {
            view.refresh();
        }
    }

    /**
     * Menandai sesi permainan telah aktif saat halaman game pertama kali ditampilkan.
     */
    @Override
    public void onViewShown() {
        if (!sessionStarted) {
            sessionStarted = true;
            soundManager.startBgm();
            if (view != null) {
                view.refresh();
            }
        } else if (gameState.isRunning()) {
            soundManager.startBgm();
        }
    }

    /**
     * Menghentikan BGM saat halaman game disembunyikan dari layar.
     */
    @Override
    public void onViewHidden() {
        soundManager.stopBgm();
    }

    /**
     * Mereset seluruh efek visual, state permainan, dan men-spawn ulang entitas awal untuk memulai ronde baru.
     */
    @Override
    public void restartGame() {
        effectManager.clear();
        gameState.reset();
        spawner.spawnInitialEntities(gameState, model);
        sessionStarted = true;
        scoreSavedThisSession = false;
        soundManager.restartBgm();
        if (view != null) {
            view.refresh();
        }
    }

    /**
     * Memproses klik tombol spawn manual unit Warrior.
     *
     * @return true jika Warrior berhasil di-spawn
     */
    @Override
    public boolean onSpawnWarriorClicked() {
        return handleManualSpawn(UnitRole.WARRIOR);
    }

    /**
     * Memproses klik tombol spawn manual unit Monk.
     *
     * @return true jika Monk berhasil di-spawn
     */
    @Override
    public boolean onSpawnMonkClicked() {
        return handleManualSpawn(UnitRole.MONK);
    }

    /**
     * Memeriksa validitas posisi drop unit Player pada koordinat tile tertentu saat sesi aktif.
     *
     * @param role    peran unit Player
     * @param tileCol indeks kolom target
     * @param tileRow indeks baris target
     * @return true jika unit boleh ditempatkan di tile tersebut
     */
    @Override
    public boolean canDropPlayerAt(UnitRole role, int tileCol, int tileRow) {
        if (!sessionStarted || !gameState.isRunning()) {
            return false;
        }
        return spawner.canDropPlayerUnitAt(gameState, model, role, tileCol, tileRow);
    }

    /**
     * Menempatkan unit Player pada tile tertentu lewat mekanisme drag-and-drop.
     *
     * @param role    peran unit Player
     * @param tileCol indeks kolom target
     * @param tileRow indeks baris target
     * @return true jika unit berhasil di-spawn
     */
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

    /** {@inheritDoc} */
    @Override
    public boolean isTappableTile(int tileCol, int tileRow) {
        if (!sessionStarted || !gameState.isRunning()) {
            return false;
        }
        return inputResolver.hasTappableTargetAtTile(tileCol, tileRow, gameState, model);
    }

    /**
     * Helper internal untuk memproses spawn manual unit Player di zona Pemukiman.
     *
     * @param role peran unit Player yang diminta
     * @return true jika spawn berhasil
     */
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

    /**
     * Mengalihkan status jeda permainan (abaikan jika permainan sudah Game Over).
     */
    @Override
    public void togglePause() {
        if (isGameOver()) return;
        gameState.setStatus(gameState.isPaused() ? GameStatus.RUNNING : GameStatus.PAUSED);
        if (gameState.isPaused()) {
            soundManager.pauseBgm();
        } else {
            soundManager.resumeBgm();
        }
        if (view != null) {
            view.refresh();
        }
    }

    /**
     * Melanjutkan permainan dari kondisi PAUSED kembali ke RUNNING.
     */
    @Override
    public void resumeGame() {
        if (gameState.isPaused()) {
            gameState.setStatus(GameStatus.RUNNING);
            soundManager.resumeBgm();
            if (view != null) {
                view.refresh();
            }
        }
    }

    /**
     * Mengambil instance view yang terhubung dengan presenter ini.
     *
     * @return objek {@link GameViewContract}
     */
    public GameViewContract getView() { return view; }

    /**
     * Mengubah/menghubungkan instance view untuk presenter ini.
     *
     * @param view objek {@link GameViewContract} baru
     */
    public void setView(GameViewContract view) { this.view = view; }

    /** {@inheritDoc} */
    @Override
    public TiledMap getModel() { return model; }

    /** {@inheritDoc} */
    @Override
    public List<VisualEffect> getEffects() { return effectManager.getEffects(); }

    /** {@inheritDoc} */
    @Override
    public List<Unit> getUnits() { return Collections.unmodifiableList(gameState.getUnits()); }

    /** {@inheritDoc} */
    @Override
    public List<Sheep> getSheep() { return Collections.unmodifiableList(gameState.getSheepList()); }

    /** {@inheritDoc} */
    @Override
    public int getScore() { return gameState.getScore(); }

    /** {@inheritDoc} */
    @Override
    public int getActiveSheepCount() { return gameState.countActiveSheep(); }

    /** {@inheritDoc} */
    @Override
    public int getBurningSheepCount() { return gameState.countBurningSheep(); }

    /** {@inheritDoc} */
    @Override
    public int getEnemyCount() { return gameState.countUnitsByFaction(Faction.ENEMY); }

    /** {@inheritDoc} */
    @Override
    public int getPlayerUnitCount() { return gameState.countUnitsByFaction(Faction.PLAYER); }

    /** {@inheritDoc} */
    @Override
    public int getPlayerMaxCount() { return spawner.getPlayerMaxCount(); }

    /** {@inheritDoc} */
    @Override
    public int getCurrentWave() { return gameState.getCurrentWave(); }

    /** {@inheritDoc} */
    @Override
    public float getWaveProgress() { return spawner.getWaveProgressRatio(gameState); }

    /** {@inheritDoc} */
    @Override
    public boolean isWaveBannerActive() { return gameState.getWaveBannerTimerMs() > 0 && gameState.isRunning(); }

    /** {@inheritDoc} */
    @Override
    public SpawnButtonState getWarriorSpawnState() { return gameState.getWarriorSpawnState(); }

    /** {@inheritDoc} */
    @Override
    public SpawnButtonState getMonkSpawnState() { return gameState.getMonkSpawnState(); }

    /** {@inheritDoc} */
    @Override
    public boolean isPaused() { return gameState.isPaused() && !isGameOver(); }

    /** {@inheritDoc} */
    @Override
    public boolean isGameOver() { return gameState.isGameOver(); }

    /** {@inheritDoc} */
    @Override
    public String getGameOverReason() { return gameState.getGameOverReason(); }

    /** {@inheritDoc} */
    @Override
    public void onBackToMenuClicked() {
        soundManager.stopBgm();
        effectManager.clear();
        gameState.reset();
        spawner.spawnInitialEntities(gameState, model);
        sessionStarted = false;
        scoreSavedThisSession = false;
        if (navigator != null) {
            navigator.showPage("MENU");
        }
    }

    /** {@inheritDoc} */
    @Override
    public void onMasterVolumeChanged(int volume) {
        gameSettings.setMasterVolume(volume);
        if (view != null) {
            view.refresh();
        }
    }

    /** {@inheritDoc} */
    @Override
    public void onToggleBgmClicked() {
        gameSettings.setBgmEnabled(!gameSettings.isBgmEnabled());
        if (view != null) {
            view.refresh();
        }
    }

    /** {@inheritDoc} */
    @Override
    public int getMasterVolume() { return gameSettings.getMasterVolume(); }

    /** {@inheritDoc} */
    @Override
    public boolean isBgmEnabled() { return gameSettings.isBgmEnabled(); }

    /** {@inheritDoc} */
    @Override
    public boolean isShowFps() { return gameSettings.isShowFps(); }

    /** {@inheritDoc} */
    @Override
    public int getFireCount() { return gameState.getHealsCount(); }

    /** {@inheritDoc} */
    @Override
    public int getDestroyerCount() { return gameState.getKillsCount(); }

    /** {@inheritDoc} */
    @Override
    public int getSessionAchievement() {
        return scoreService.calculateAchievement(gameState.getHealsCount(), gameState.getKillsCount());
    }

    /**
     * Mengambil objek {@link GameState} internal (berguna untuk integrasi dan pengujian).
     *
     * @return state permainan aktif
     */
    public GameState getGameState() { return gameState; }

    /**
     * Mengambil layanan {@link PathfindingService} yang digunakan presenter.
     *
     * @return instance PathfindingService
     */
    public PathfindingService getPathfindingService() { return pathfindingService; }

    /**
     * Mengambil layanan {@link Spawner} yang digunakan presenter.
     *
     * @return instance Spawner
     */
    public Spawner getSpawner() { return spawner; }

    /**
     * Mengambil layanan {@link CombatResolver} yang digunakan presenter.
     *
     * @return instance CombatResolver
     */
    public CombatResolver getCombatResolver() { return combatResolver; }

    /**
     * Mengambil layanan {@link EnemyAI} yang digunakan presenter.
     *
     * @return instance EnemyAI
     */
    public EnemyAI getEnemyAI() { return enemyAI; }

    /**
     * Mengambil layanan {@link EffectManager} yang digunakan presenter.
     *
     * @return instance EffectManager
     */
    public EffectManager getEffectManager() { return effectManager; }

    /**
     * Mengambil layanan {@link ScoreService} yang digunakan presenter.
     *
     * @return instance ScoreService
     */
    public ScoreService getScoreService() { return scoreService; }
}
