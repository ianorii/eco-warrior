/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : GamePresenter.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Class presenter untuk mengatur logika permainan, pergerakan &
             animasi karakter, siklus animasi sprite peta (efek air & pohon),
             serta koordinasi tampilan ke view.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import model.Character;
import model.TiledMap;
import model.VisualEffect;

import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

public class GamePresenter {
    private static final int ANIM_FPS = 10;                            // Animasi berjalan 10 FPS
    private static final long ANIM_PERIOD_MS = 1000 / ANIM_FPS;        // Periode per tick (100 ms)
    private static final int MOVE_SPEED = 8;                           // Kecepatan langkah karakter (pixel per tick)

    // Offset hitbox tumpuan kaki karakter (konsisten dengan TiledMap)
    private static final int FOOT_LEFT_OFFSET = 40;
    private static final int FOOT_RIGHT_OFFSET = 56;
    private static final int FOOT_TOP_OFFSET = 60;
    private static final int FOOT_BOTTOM_OFFSET = 66;

    private GameView view;                            // View yang dikendalikan presenter
    private TiledMap model;                           // Model peta dan kumpulan sprite lingkungan
    private Character character;                      // Model karakter pemain
    private final List<Character> npcs = new ArrayList<>(); // Daftar NPC di dalam arena permainan
    private final List<VisualEffect> effects = new ArrayList<>(); // Daftar efek visual aktif
    private ScheduledExecutorService animScheduler;   // Penjadwal siklus animasi
    private ScheduledFuture<?> animTask;              // Tugas animasi yang sedang berjalan

    // State tombol kontrol yang sedang aktif ditekan
    private boolean keyUp = false;
    private boolean keyDown = false;
    private boolean keyLeft = false;
    private boolean keyRight = false;
    private boolean keyAttack = false;

    // Arah hadap horizontal karakter (true = menghadap ke kiri)
    private boolean facingLeft = false;

    // Region aktif tempat karakter berdiri (1 = Walkable1, 2 = Walkable2, 3 = Walkable3, 99 = Connect)
    private int activeRegion = TiledMap.REGION_NONE;

    // State eksekusi aksi utama karakter (misalnya serang, tembak, skill)
    private boolean isAttacking = false;       // True jika karakter sedang mengeksekusi aksi non-looping
    private int attackTicks = 0;               // Durasi tick aksi saat ini (1 tick = 1 frame)
    private boolean attackComboQueued = false; // Antrean aksi jika tombol ditekan beruntun saat beraksi

    /**
     * Constructor : menghubungkan presenter dengan view dan map model,
     * membuat karakter dasar pada posisi default daratan, serta memulai timer animasi.
     *
     * @param view  view halaman permainan
     * @param model objek peta permainan TiledMap
     */
    public GamePresenter(GameView view, TiledMap model) {
        this(view, model, new Character(320, 260));
    }

    /**
     * Constructor dengan karakter kustom (mendukung segala subclass Character).
     *
     * @param view      view halaman permainan
     * @param model     objek peta permainan TiledMap
     * @param character objek model karakter
     */
    public GamePresenter(GameView view, TiledMap model, Character character) {
        this.view = view;
        this.model = model;
        this.character = (character != null) ? character : new Character(320, 260);

        // Jika peta memiliki layer walkable dan posisi awal tidak berada di area walkable,
        // cari posisi walkable terdekat agar karakter tidak terjebak
        if (this.model != null && this.model.hasWalkableLayer()) {
            this.activeRegion = this.model.getPixelRegion(this.character.getX() + 48, this.character.getY() + 63);
            if (this.activeRegion == TiledMap.REGION_NONE) {
                int[] safePos = this.model.findNearestWalkablePosition(this.character.getX(), this.character.getY());
                this.character.setX(safePos[0]);
                this.character.setY(safePos[1]);
                this.activeRegion = this.model.getPixelRegion(this.character.getX() + 48, this.character.getY() + 63);
            }
        }

        // Pasangkan presenter ke view
        if (view != null) {
            view.setPresenter(this);
        }

        // Inisialisasi dan jalankan timer animasi
        initAnimation();
    }

    /**
     * Menyiapkan penjadwal animasi untuk memutakhirkan frame sprite
     * busa air, pohon, pergerakan, dan animasi karakter secara berkala.
     */
    private void initAnimation() {
        // Thread daemon agar tidak menahan aplikasi saat ditutup
        animScheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "game-animation");
            thread.setDaemon(true);
            return thread;
        });

        startAnimation();
    }

    /**
     * Satu siklus animasi : perbarui pergerakan, model peta, dan karakter lalu minta view menggambar ulang.
     */
    private void tick() {
        if (model != null) {
            model.updateAnimation();
        }
        if (character != null) {
            updateMovement();
            character.update((int) ANIM_PERIOD_MS);
        }
        updateNpcs((int) ANIM_PERIOD_MS);
        updateEffects((int) ANIM_PERIOD_MS);
        if (view != null) {
            view.refresh();
        }
    }

    /**
     * Memperbarui frame animasi seluruh efek visual dan menghapus efek yang sudah selesai.
     */
    private void updateEffects(int deltaMs) {
        Iterator<VisualEffect> it = effects.iterator();
        while (it.hasNext()) {
            VisualEffect effect = it.next();
            effect.update(deltaMs);
            if (effect.isFinished()) {
                it.remove();
            }
        }
    }

    /**
     * Memperbarui animasi dan perilaku seluruh NPC di arena permainan.
     * Jika ingin menambahkan algoritma interaksi NPC dengan pemain atau peta,
     * letakkan logikanya di method ini (atau di updateBehavior() pada class NPC).
     *
     * @param deltaMs waktu berlalu sejak tick terakhir (ms)
     */
    private void updateNpcs(int deltaMs) {
        for (Character npc : npcs) {
            npc.updateBehavior(deltaMs);
            npc.update(deltaMs);
        }
    }

    /**
     * Memulai satu siklus aksi utama karakter secara polimorfis.
     */
    private void startAttack() {
        if (character == null) return;
        character.performPrimaryAction();
        if (character.isAttacking()) {
            isAttacking = true;
            attackTicks = 0;
            attackComboQueued = false;
            character.setFacingLeft(facingLeft);
        }
    }

    /**
     * Memperbarui posisi koordinat dan animasi karakter berdasarkan tombol aktif.
     */
    private void updateMovement() {
        if (character == null) return;

        // Penanganan aksi aktif (non-looping)
        if (isAttacking) {
            attackTicks++;
            // Durasi tick disesuaikan dengan total frame aksi karakter
            int attackFrames = character.getTotalFrames();
            if (attackTicks >= attackFrames) {
                if (keyAttack || attackComboQueued) {
                    // Lanjutkan ke aksi berikutnya
                    startAttack();
                } else {
                    // Siklus aksi selesai, kembalikan ke status bergerak atau diam
                    isAttacking = false;
                    attackTicks = 0;
                    attackComboQueued = false;
                    character.setAction((keyUp || keyDown || keyLeft || keyRight) ? "RUN" : "IDLE");
                    character.setFacingLeft(facingLeft);
                }
            }
            return;
        }

        // Pemicu serangan jika tombol serang aktif dan belum mulai menyerang
        if (keyAttack) {
            startAttack();
            return;
        }

        // Perbarui arah hadap saat tombol horizontal ditekan
        if (keyLeft && !keyRight) {
            facingLeft = true;
            character.setFacingLeft(true);
        } else if (keyRight && !keyLeft) {
            facingLeft = false;
            character.setFacingLeft(false);
        }

        int dx = 0;
        int dy = 0;
        if (keyUp) dy -= MOVE_SPEED;
        if (keyDown) dy += MOVE_SPEED;
        if (keyLeft) dx -= MOVE_SPEED;
        if (keyRight) dx += MOVE_SPEED;

        if (dx != 0 || dy != 0) {
            int currentX = character.getX();
            int currentY = character.getY();

            // Batasi agar karakter tidak keluar dari batas layar
            int maxW = (model != null) ? model.getScreenWidth() - 96 : 1024 - 96;
            int maxH = (model != null) ? model.getScreenHeight() - 96 : 768 - 96;

            int stepX = Integer.signum(dx);
            int stepY = Integer.signum(dy);

            // Gerak bertahap pada sumbu X (mendukung sliding di tepi rintangan, tangga, dan karakter lain)
            for (int i = 0; i < Math.abs(dx); i++) {
                int nextX = currentX + stepX;
                if (nextX >= 0 && nextX <= maxW && isCharacterMoveAllowedFor(character, nextX, currentY, activeRegion)) {
                    currentX = nextX;
                    if (model != null) {
                        activeRegion = model.resolveActiveRegion(currentX, currentY, activeRegion);
                    }
                } else {
                    break;
                }
            }

            // Gerak bertahap pada sumbu Y (mendukung sliding di tepi rintangan, tangga, dan karakter lain)
            for (int i = 0; i < Math.abs(dy); i++) {
                int nextY = currentY + stepY;
                if (nextY >= 0 && nextY <= maxH && isCharacterMoveAllowedFor(character, currentX, nextY, activeRegion)) {
                    currentY = nextY;
                    if (model != null) {
                        activeRegion = model.resolveActiveRegion(currentX, currentY, activeRegion);
                    }
                } else {
                    break;
                }
            }

            character.setX(currentX);
            character.setY(currentY);

            character.setAction("RUN");
            character.setFacingLeft(facingLeft);
        } else {
            // Kembali ke animasi idle sesuai arah hadap karakter
            if (!"IDLE".equals(character.getActionName())) {
                character.setAction("IDLE");
            }
            character.setFacingLeft(facingLeft);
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

    /**
     * Menangani input tombol ditekan dari view.
     *
     * @param keyCode kode tombol keyboard (KeyEvent.VK_*)
     */
    public void handleKeyPressed(int keyCode) {
        switch (keyCode) {
            case KeyEvent.VK_W:
            case KeyEvent.VK_UP:
                keyUp = true;
                break;
            case KeyEvent.VK_S:
            case KeyEvent.VK_DOWN:
                keyDown = true;
                break;
            case KeyEvent.VK_A:
            case KeyEvent.VK_LEFT:
                keyLeft = true;
                facingLeft = true;
                break;
            case KeyEvent.VK_D:
            case KeyEvent.VK_RIGHT:
                keyRight = true;
                facingLeft = false;
                break;
            case KeyEvent.VK_SPACE:
            case KeyEvent.VK_J:
                keyAttack = true;
                if (!isAttacking) {
                    startAttack();
                } else {
                    attackComboQueued = true;
                }
                break;
            default:
                break;
        }
    }

    /**
     * Menangani input tombol dilepas dari view.
     *
     * @param keyCode kode tombol keyboard
     */
    public void handleKeyReleased(int keyCode) {
        switch (keyCode) {
            case KeyEvent.VK_W:
            case KeyEvent.VK_UP:
                keyUp = false;
                break;
            case KeyEvent.VK_S:
            case KeyEvent.VK_DOWN:
                keyDown = false;
                break;
            case KeyEvent.VK_A:
            case KeyEvent.VK_LEFT:
                keyLeft = false;
                break;
            case KeyEvent.VK_D:
            case KeyEvent.VK_RIGHT:
                keyRight = false;
                break;
            case KeyEvent.VK_SPACE:
            case KeyEvent.VK_J:
                keyAttack = false;
                break;
            default:
                break;
        }

        // Jika semua tombol dilepas dan tidak sedang menyerang, kembalikan animasi ke IDLE sesuai arah hadap
        if (!keyUp && !keyDown && !keyLeft && !keyRight && !keyAttack && !isAttacking && character != null) {
            character.setAction("IDLE");
            character.setFacingLeft(facingLeft);
            if (view != null) {
                view.refresh();
            }
        }
    }

    /**
     * Memindahkan posisi karakter sejauh pergeseran tertentu.
     *
     * @param dx pergeseran horizontal dalam piksel
     * @param dy pergehn vertikal dalam piksel
     */
    public void moveCharacter(int dx, int dy) {
        if (character != null) {
            character.move(dx, dy);
            if (view != null) {
                view.refresh();
            }
        }
    }

    /**
     * Mengatur jenis animasi karakter aktif.
     *
     * @param animation jenis animasi baru
     */
    public void setCharacterAnimation(Character.Animation animation) {
        if (character != null) {
            character.setAnimation(animation);
            if (view != null) {
                view.refresh();
            }
        }
    }

    // Getter model peta TiledMap yang dikelola presenter
    public TiledMap getModel() {
        return model;
    }

    // Setter model peta TiledMap
    public void setModel(TiledMap model) {
        this.model = model;
    }

    // Getter model karakter yang dikelola presenter
    public Character getCharacter() {
        return character;
    }

    // Setter model karakter
    public void setCharacter(Character character) {
        this.character = character;
    }

    // Menambahkan NPC ke dalam permainan
    public void addNpc(Character npc) {
        if (npc != null && !npcs.contains(npc)) {
            npcs.add(npc);
        }
    }

    // Menghapus NPC dari permainan
    public void removeNpc(Character npc) {
        npcs.remove(npc);
    }

    // Mengambil daftar seluruh NPC (read-only)
    public List<Character> getNpcs() {
        return Collections.unmodifiableList(npcs);
    }

    // Menambahkan efek visual ke dalam arena permainan
    public void addEffect(VisualEffect effect) {
        if (effect != null && !effects.contains(effect)) {
            effects.add(effect);
        }
    }

    // Menghapus efek visual dari arena permainan
    public void removeEffect(VisualEffect effect) {
        effects.remove(effect);
    }

    // Mengambil daftar seluruh efek visual aktif (read-only)
    public List<VisualEffect> getEffects() {
        return Collections.unmodifiableList(effects);
    }

    private int getTileWidth() {
        return (model != null && model.getTileWidth() > 0) ? model.getTileWidth() : 32;
    }

    private int getTileHeight() {
        return (model != null && model.getTileHeight() > 0) ? model.getTileHeight() : 32;
    }

    /**
     * Mengecek apakah hitbox kaki karakter pada posisi layar (charX, charY) menempati tile (col, row).
     */
    private boolean doesPositionOccupyTile(int charX, int charY, int col, int row) {
        int tw = getTileWidth();
        int th = getTileHeight();
        int minCol = Math.floorDiv(charX + FOOT_LEFT_OFFSET, tw);
        int maxCol = Math.floorDiv(charX + FOOT_RIGHT_OFFSET, tw);
        int minRow = Math.floorDiv(charY + FOOT_TOP_OFFSET, th);
        int maxRow = Math.floorDiv(charY + FOOT_BOTTOM_OFFSET, th);
        return col >= minCol && col <= maxCol && row >= minRow && row <= maxRow;
    }

    /**
     * Mengecek apakah tile (col, row) sedang ditempati oleh karakter mana pun (pemain atau NPC).
     */
    public boolean isTileOccupied(int col, int row) {
        return isTileOccupiedByOther(col, row, null);
    }

    /**
     * Mengecek apakah tile (col, row) sedang ditempati oleh karakter lain selain {@code self}.
     */
    public boolean isTileOccupiedByOther(int col, int row, Character self) {
        if (character != null && character != self && doesPositionOccupyTile(character.getX(), character.getY(), col, row)) {
            return true;
        }
        for (Character npc : npcs) {
            if (npc != null && npc != self && doesPositionOccupyTile(npc.getX(), npc.getY(), col, row)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Mengecek apakah tile (col, row) dapat dilalui secara statis maupun dinamis (tidak ditempati karakter mana pun).
     */
    public boolean isTileWalkable(int col, int row) {
        return isTileWalkableFor(col, row, null);
    }

    /**
     * Mengecek apakah tile (col, row) dapat dilalui oleh {@code self} (walkable pada peta dan tidak ditempati karakter lain).
     */
    public boolean isTileWalkableFor(int col, int row, Character self) {
        if (model != null && !model.isTileWalkable(col, row)) {
            return false;
        }
        return !isTileOccupiedByOther(col, row, self);
    }

    /**
     * Mengecek apakah posisi layar (posX, posY) untuk {@code mover} bertabrakan dengan tile yang ditempati karakter lain.
     */
    public boolean isCharacterPositionOccupiedByOther(Character mover, int posX, int posY) {
        int tw = getTileWidth();
        int th = getTileHeight();
        int minCol = Math.floorDiv(posX + FOOT_LEFT_OFFSET, tw);
        int maxCol = Math.floorDiv(posX + FOOT_RIGHT_OFFSET, tw);
        int minRow = Math.floorDiv(posY + FOOT_TOP_OFFSET, th);
        int maxRow = Math.floorDiv(posY + FOOT_BOTTOM_OFFSET, th);

        for (int row = minRow; row <= maxRow; row++) {
            for (int col = minCol; col <= maxCol; col++) {
                if (isTileOccupiedByOther(col, row, mover)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Mengecek apakah perpindahan {@code mover} ke (nextX, nextY) diperbolehkan:
     * memenuhi aturan walkable/connect pada peta serta tidak memasuki tile yang ditempati karakter lain.
     */
    public boolean isCharacterMoveAllowedFor(Character mover, int nextX, int nextY, int moverRegion) {
        if (model != null && !model.isCharacterMoveAllowed(nextX, nextY, moverRegion)) {
            return false;
        }
        return !isCharacterPositionOccupiedByOther(mover, nextX, nextY);
    }

    // Getter view yang dikendalikan presenter
    public GameView getView() {
        return view;
    }

    // Setter view
    public void setView(GameView view) {
        this.view = view;
    }

    // Getter region aktif karakter saat ini
    public int getActiveRegion() {
        return activeRegion;
    }

    // Setter region aktif karakter
    public void setActiveRegion(int activeRegion) {
        this.activeRegion = activeRegion;
    }

    // Getter status apakah aksi utama/serangan sedang berlangsung
    public boolean isAttacking() {
        return isAttacking;
    }
}
