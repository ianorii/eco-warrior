/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : NpcController.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Modul presenter untuk mengelola daftar NPC, mengeksekusi navigasi
             pathfinding A* (lurus dan diagonal) menuju tile tujuan, serta
             memperbarui animasi NPC setiap tick.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import model.Character;
import model.Monk;
import model.TiledMap;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class NpcController {
    private static final int NPC_MOVE_SPEED = 6; // Kecepatan langkah NPC (piksel per tick)

    /**
     * State navigasi per individu NPC (daftar waypoint A*, indeks tujuan aktif, dan region).
     */
    private static final class NpcNavState {
        List<int[]> path = Collections.emptyList();
        int waypointIdx = 0;
        int goalCol = -1;
        int goalRow = -1;
        int activeRegion = TiledMap.REGION_NONE;
    }

    private final List<Character> npcs = new ArrayList<>();
    private final Map<Character, NpcNavState> navStates = new HashMap<>();
    private TiledMap model;
    private CollisionManager collisionManager;
    private Pathfinder pathfinder;

    /**
     * Constructor default.
     */
    public NpcController() {
    }

    /**
     * Menghubungkan modul navigasi yang dibutuhkan oleh pengendali NPC.
     *
     * @param model            model peta permainan
     * @param collisionManager pengelola kolisi dan okupansi tile
     * @param pathfinder       algoritma pencari jalur A*
     */
    public void setNavigationDependencies(TiledMap model, CollisionManager collisionManager, Pathfinder pathfinder) {
        this.model = model;
        this.collisionManager = collisionManager;
        this.pathfinder = pathfinder;
    }

    // Setter model peta
    public void setModel(TiledMap model) {
        this.model = model;
    }

    /**
     * Mendaftarkan NPC baru ke dalam daftar aktif dan mencatat region awalnya.
     */
    public void addNpc(Character npc) {
        if (npc != null && !npcs.contains(npc)) {
            npcs.add(npc);
            NpcNavState state = new NpcNavState();
            if (model != null && model.hasWalkableLayer()) {
                state.activeRegion = model.getPixelRegion(npc.getX() + 48, npc.getY() + 63);
            }
            navStates.put(npc, state);
        }
    }

    /**
     * Menghapus NPC beserta state navigasinya dari daftar aktif.
     */
    public void removeNpc(Character npc) {
        npcs.remove(npc);
        navStates.remove(npc);
    }

    // Getter daftar seluruh NPC (read-only)
    public List<Character> getNpcs() {
        return Collections.unmodifiableList(npcs);
    }

    /**
     * Mengarahkan NPC bertipe Monk menuju tile pada koordinat piksel klik mouse.
     *
     * @param pixelX posisi X klik mouse pada panel
     * @param pixelY posisi Y klik mouse pada panel
     * @return true jika jalur A* valid berhasil dibuat atau Monk sudah berada di tile tersebut
     */
    public boolean moveMonkToPixel(int pixelX, int pixelY) {
        Character monk = findMonk();
        if (monk == null || model == null) {
            return false;
        }
        int tw = getTileWidth();
        int th = getTileHeight();
        int goalCol = Math.floorDiv(pixelX, tw);
        int goalRow = Math.floorDiv(pixelY, th);
        return moveNpcToTile(monk, goalCol, goalRow);
    }

    /**
     * Menghitung jalur A* untuk {@code npc} menuju tile (goalCol, goalRow).
     *
     * @param npc     NPC yang akan digerakkan
     * @param goalCol kolom tile tujuan
     * @param goalRow baris tile tujuan
     * @return true jika jalur valid ditemukan atau NPC sudah berada di tujuan
     */
    public boolean moveNpcToTile(Character npc, int goalCol, int goalRow) {
        if (npc == null || pathfinder == null || model == null) {
            return false;
        }

        int tw = getTileWidth();
        int th = getTileHeight();
        // Konversi posisi tumpuan kaki NPC menjadi koordinat tile saat ini
        int startCol = Math.floorDiv(npc.getX() + 48, tw);
        int startRow = Math.floorDiv(npc.getY() + 63, th);

        NpcNavState state = navStates.computeIfAbsent(npc, k -> new NpcNavState());
        if (state.activeRegion == TiledMap.REGION_NONE && model.hasWalkableLayer()) {
            state.activeRegion = model.getPixelRegion(npc.getX() + 48, npc.getY() + 63);
        }

        if (startCol == goalCol && startRow == goalRow) {
            clearPath(npc, state);
            return true;
        }

        List<int[]> path = pathfinder.findPath(npc, startCol, startRow, goalCol, goalRow);
        if (path.isEmpty()) {
            return false;
        }

        state.path = path;
        state.waypointIdx = 0;
        state.goalCol = goalCol;
        state.goalRow = goalRow;
        return true;
    }

    /**
     * Memperbarui animasi dan perilaku seluruh NPC pada setiap tick.
     */
    public void update(int deltaMs) {
        update(deltaMs, null);
    }

    /**
     * Memperbarui navigasi pathfinding A*, perilaku, dan frame animasi seluruh NPC.
     *
     * @param deltaMs waktu berlalu sejak tick terakhir (ms)
     * @param player  karakter pemain (opsional)
     */
    public void update(int deltaMs, Character player) {
        for (Character npc : npcs) {
            updateNpcNavigation(npc);
            npc.updateBehavior(deltaMs);
            npc.update(deltaMs);
        }
    }

    /**
     * Menggerakkan satu NPC menuju waypoint berikutnya dalam jalur A* (mendukung gerak diagonal).
     */
    private void updateNpcNavigation(Character npc) {
        NpcNavState state = navStates.get(npc);
        if (state == null || state.path == null || state.waypointIdx >= state.path.size()) {
            return;
        }

        int tw = getTileWidth();
        int th = getTileHeight();

        int[] waypoint = state.path.get(state.waypointIdx);
        int targetCol = waypoint[0];
        int targetRow = waypoint[1];

        // Jika tile tujuan antara tiba-tiba ditempati karakter lain, hitung ulang A*
        if (collisionManager != null && !collisionManager.isTileWalkableFor(targetCol, targetRow, npc)) {
            if (!repathToGoal(npc, state, tw, th)) {
                clearPath(npc, state);
                return;
            }
            waypoint = state.path.get(state.waypointIdx);
            targetCol = waypoint[0];
            targetRow = waypoint[1];
        }

        // Hitung posisi piksel agar tumpuan kaki karakter (x+48, y+63) tepat berada di tengah tile target
        int targetX = targetCol * tw + (tw / 2) - 48;
        int targetY = targetRow * th + (th / 2) - 63;

        int curX = npc.getX();
        int curY = npc.getY();
        int curCol = Math.floorDiv(curX + 48, tw);
        int curRow = Math.floorDiv(curY + 63, th);

        int diffX = targetX - curX;
        int diffY = targetY - curY;

        if (diffX == 0 && diffY == 0) {
            advanceWaypointOrFinish(npc, state);
            return;
        }

        int dx = clampStep(diffX, NPC_MOVE_SPEED);
        int dy = clampStep(diffY, NPC_MOVE_SPEED);

        // Pada langkah lurus (bukan diagonal), luruskan posisi sumbu tegak lurus terlebih dahulu
        // agar NPC masuk dengan mulus ke celah sempit seperti tangga Connect.
        // Pada langkah diagonal, sumbu X dan Y digerakkan bersamaan.
        boolean isCardinalMove = (targetCol == curCol) || (targetRow == curRow);
        if (isCardinalMove) {
            if (targetCol != curCol && diffY != 0) {
                dx = 0;
            } else if (targetRow != curRow && diffX != 0) {
                dy = 0;
            }
        }

        // Perbarui arah hadap sprite sesuai komponen gerak horizontal
        if (dx < 0) {
            npc.setFacingLeft(true);
        } else if (dx > 0) {
            npc.setFacingLeft(false);
        }

        // Eksekusi gerak bertahap melalui CollisionManager agar tetap mematuhi aturan peta dan kolisi
        if (collisionManager != null) {
            state.activeRegion = collisionManager.moveWithSliding(npc, dx, dy, state.activeRegion);
        } else {
            npc.move(dx, dy);
        }

        // Jika pergerakan terhenti di tengah jalan (misal terblokir mendadak), coba hitung ulang A*
        if (npc.getX() == curX && npc.getY() == curY) {
            if (!repathToGoal(npc, state, tw, th)) {
                clearPath(npc, state);
            }
            return;
        }

        npc.setAction("RUN");

        if (npc.getX() == targetX && npc.getY() == targetY) {
            advanceWaypointOrFinish(npc, state);
        }
    }

    /**
     * Menggeser indeks ke waypoint berikutnya atau menghentikan navigasi jika tujuan akhir tercapai.
     */
    private void advanceWaypointOrFinish(Character npc, NpcNavState state) {
        state.waypointIdx++;
        if (state.waypointIdx >= state.path.size()) {
            clearPath(npc, state);
        }
    }

    /**
     * Menghitung ulang rute A* dari tile NPC saat ini menuju goal akhir yang tersimpan.
     */
    private boolean repathToGoal(Character npc, NpcNavState state, int tw, int th) {
        if (pathfinder == null || state.goalCol < 0 || state.goalRow < 0) {
            return false;
        }
        int startCol = Math.floorDiv(npc.getX() + 48, tw);
        int startRow = Math.floorDiv(npc.getY() + 63, th);
        if (startCol == state.goalCol && startRow == state.goalRow) {
            return false;
        }
        List<int[]> newPath = pathfinder.findPath(npc, startCol, startRow, state.goalCol, state.goalRow);
        if (newPath.isEmpty()) {
            return false;
        }
        state.path = newPath;
        state.waypointIdx = 0;
        return true;
    }

    /**
     * Menghapus jalur aktif NPC dan mengembalikan animasi ke kondisi diam (IDLE).
     */
    private void clearPath(Character npc, NpcNavState state) {
        state.path = Collections.emptyList();
        state.waypointIdx = 0;
        state.goalCol = -1;
        state.goalRow = -1;
        if (!"IDLE".equals(npc.getActionName())) {
            npc.setAction("IDLE");
        }
    }

    /**
     * Mencari instance NPC bertipe Monk dari daftar NPC yang terdaftar.
     */
    private Character findMonk() {
        for (Character npc : npcs) {
            if (npc instanceof Monk) {
                return npc;
            }
        }
        return npcs.isEmpty() ? null : npcs.get(0);
    }

    private int getTileWidth() {
        return (model != null && model.getTileWidth() > 0) ? model.getTileWidth() : 32;
    }

    private int getTileHeight() {
        return (model != null && model.getTileHeight() > 0) ? model.getTileHeight() : 32;
    }

    // Membatasi besar perpindahan per tick agar tidak melebihi jarak sisa maupun batas kecepatan
    private int clampStep(int diff, int maxStep) {
        if (diff == 0) return 0;
        int mag = Math.min(Math.abs(diff), maxStep);
        return diff > 0 ? mag : -mag;
    }

    /**
     * Mengecek apakah NPC tertentu masih memiliki waypoint aktif yang sedang ditempuh.
     */
    public boolean isNpcMoving(Character npc) {
        NpcNavState state = navStates.get(npc);
        return state != null && state.path != null && state.waypointIdx < state.path.size();
    }
}
