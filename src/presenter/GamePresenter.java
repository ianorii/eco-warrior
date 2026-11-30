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
import model.TiledMap;
import model.VisualEffect;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

public class GamePresenter implements GameContract.Presenter {
    private static final int ANIM_FPS = 10;                     // Animasi berjalan 10 FPS
    private static final long ANIM_PERIOD_MS = 1000 / ANIM_FPS; // Periode per tick (100 ms)

    private GameContract.View view;
    private TiledMap model;

    private final NpcController npcController;
    private final EffectManager effectManager;
    private final CollisionManager collisionManager;
    private final CombatManager combatManager;
    private final Pathfinder pathfinder;
    private final PlayerController playerController;

    private ScheduledExecutorService animScheduler;
    private ScheduledFuture<?> animTask;

    /**
     * Constructor : menghubungkan presenter dengan view dan map model menggunakan Character dasar.
     *
     * @param view  view halaman permainan (kontrak GameContract.View)
     * @param model objek peta permainan TiledMap
     */
    public GamePresenter(GameContract.View view, TiledMap model) {
        this(view, model, new Character(320, 260));
    }

    /**
     * Constructor dengan karakter kustom (mendukung segala subclass Character).
     *
     * @param view      view halaman permainan (kontrak GameContract.View)
     * @param model     objek peta permainan TiledMap
     * @param character objek model karakter pemain
     */
    public GamePresenter(GameContract.View view, TiledMap model, Character character) {
        this.view = view;
        this.model = model;

        Character player = (character != null) ? character : new Character(320, 260);
        this.npcController = new NpcController();
        this.effectManager = new EffectManager();
        this.collisionManager = new CollisionManager(model, player, this.npcController);
        this.combatManager = new CombatManager();
        this.pathfinder = new Pathfinder(model, this.collisionManager);
        this.npcController.setNavigationDependencies(model, this.collisionManager, this.pathfinder);
        this.playerController = new PlayerController(player, model, this.collisionManager, this.combatManager, this.npcController, this.effectManager);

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
     * Satu siklus game loop : perbarui model peta, pemain, NPC, efek visual, lalu refresh view.
     */
    private void tick() {
        if (model != null) {
            model.updateAnimation();
        }
        playerController.update((int) ANIM_PERIOD_MS);
        npcController.update((int) ANIM_PERIOD_MS, playerController.getCharacter());
        combatManager.updateProjectiles(effectManager, model, npcController.getNpcs());
        effectManager.update((int) ANIM_PERIOD_MS);

        if (view != null) {
            view.refresh();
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
        playerController.handleKeyPressed(keyCode);
    }

    @Override
    public void handleKeyReleased(int keyCode) {
        if (playerController.handleKeyReleased(keyCode) && view != null) {
            view.refresh();
        }
    }

    /**
     * Menangani klik mouse pada layar permainan untuk menggerakkan NPC Monk menuju tile yang diklik.
     *
     * @param mouseX koordinat X klik mouse (piksel)
     * @param mouseY koordinat Y klik mouse (piksel)
     */
    @Override
    public void handleMouseClicked(int mouseX, int mouseY) {
        npcController.moveMonkToPixel(mouseX, mouseY);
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
