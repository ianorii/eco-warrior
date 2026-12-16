/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : Unit.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Model unit RTS permainan (Enemy TNT/Torch dari Castle dan
             Player Warrior/Monk dari Pemukiman). Mewarisi Character agar
             kompatibel dengan MapRenderer dan A* PathfindingService.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package model;

import java.util.Collections;
import java.util.List;

/**
 * Class model unit RTS permainan (Enemy TNT/Torch dari Castle serta
 * Player Warrior/Monk dari Pemukiman). Mewarisi {@link Character} agar kompatibel
 * dengan renderer peta dan layanan pathfinding A*.
 */
public class Unit extends Character {
    // Identitas, kubu, peran, dan status vital unit
    private final int id;
    private final Faction faction;
    private final UnitRole role;

    private int hp;
    private final int maxHp;
    private UnitState unitState = UnitState.IDLE;

    // Target tempur/penyembuhan unit saat ini
    private Unit targetUnit;
    private Sheep targetSheep;

    // Durasi perlambatan gerak setelah terkena hit (ms)
    private static final int HIT_SLOW_DURATION_MS = 2000;

    // Timer aksi tempur/heal dan penanda variasi animasi serangan
    private int cooldownTimerMs = 0;              // Sisa jeda antar serangan/penyembuhan (ms)
    private int hitSlowTimerMs = 0;               // Sisa durasi perlambatan gerak saat terkena hit (ms)
    private int actionTicks = 0;                  // Penghitung tick sejak aksi dimulai untuk sinkronisasi hit
    private boolean hitAppliedThisAction = false; // Penanda apakah dampak serangan sudah diterapkan pada siklus aksi ini
    private int attackComboVariant = 1;           // Variasi kombo serangan Warrior: 1 = ATTACK1, 2 = ATTACK2

    // State navigasi tile & pathfinding A*
    private List<int[]> path = Collections.emptyList();
    private int waypointIdx = 0;
    private int goalCol = -1;
    private int goalRow = -1;
    private int activeRegion = TiledMap.REGION_NONE;
    private int stuckTicks = 0;

    /**
     * Constructor : membuat unit baru dengan role dan posisi tile awal.
     *
     * @param id         ID unik unit
     * @param faction    kubu unit (PLAYER atau ENEMY)
     * @param role       peran unit (ARCHER, WARRIOR, atau MONK)
     * @param col        kolom tile spawn awal
     * @param row        baris tile spawn awal
     * @param tileWidth  lebar satu tile (piksel)
     * @param tileHeight tinggi satu tile (piksel)
     * @param maxHp      kapasitas HP maksimum unit
     */
    public Unit(int id, Faction faction, UnitRole role, int col, int row, int tileWidth, int tileHeight, int maxHp) {
        super(0, 0);
        this.id = id;
        this.faction = faction;
        this.role = role;
        this.maxHp = Math.max(1, maxHp);
        this.hp = this.maxHp;
        initRoleActions();
        placeAtTile(col, row, tileWidth, tileHeight);
    }

    /**
     * Tidak mengandalkan initDefaultActions() dari super() sebelum faction & role terisi;
     * registrasi aksi dilakukan di initRoleActions().
     */
    @Override
    protected void initDefaultActions() {
        // Diisi setelah field faction dan role diinisialisasi oleh constructor Unit
    }

    /**
     * Mendaftarkan seluruh klip animasi aksi sesuai kombinasi role dan faction unit.
     */
    private void initRoleActions() {
        actions.clear();
        if (role == UnitRole.ARCHER) {
            // Enemy penyerang domba: TNT Purple (grid 7 kolom x 3 baris, 192x192 -> render 96x96)
            String tntPath = GameConfig.get("game.tnt");
            addAction(new Action("IDLE", 6, 100, true, tntPath, 7, 3, 0, 96));
            addAction(new Action("RUN", 6, 100, true, tntPath, 7, 3, 1, 96));
            addAction(new Action("SHOOT", 7, 100, false, tntPath, 7, 3, 2, 96));
        } else if (role == UnitRole.WARRIOR && faction == Faction.ENEMY) {
            // Enemy penyerang player: Torch Red (grid 7 kolom x 5 baris, 192x192 -> render 96x96)
            String torchPath = GameConfig.get("game.torch");
            addAction(new Action("IDLE", 7, 100, true, torchPath, 7, 5, 0, 96));
            addAction(new Action("RUN", 6, 100, true, torchPath, 7, 5, 1, 96));
            addAction(new Action("ATTACK1", 6, 100, false, torchPath, 7, 5, 2, 96));
            addAction(new Action("ATTACK2", 6, 100, false, torchPath, 7, 5, 2, 96));
        } else if (role == UnitRole.WARRIOR) {
            // Warrior kubu Player dengan dua variasi animasi serangan pedang
            addAction(new Action("IDLE", 8, 100, true, GameConfig.get("game.warriorIdle")));
            addAction(new Action("RUN", 6, 100, true, GameConfig.get("game.warriorRun")));
            addAction(new Action("ATTACK1", 4, 100, false, GameConfig.get("game.warriorAttack1")));
            addAction(new Action("ATTACK2", 4, 100, false, GameConfig.get("game.warriorAttack2")));
        } else {
            // Monk kubu Player dengan aksi penyembuhan (HEAL)
            addAction(new Action("IDLE", 6, 100, true, GameConfig.get("game.monkIdle")));
            addAction(new Action("RUN", 4, 100, true, GameConfig.get("game.monkRun")));
            addAction(new Action("HEAL", 11, 100, false, GameConfig.get("game.monkHeal")));
        }
        setAction("IDLE");
    }

    /**
     * Menempatkan unit tepat pada tile (col, row) berdasarkan tumpuan kaki (+48, +63).
     *
     * @param col        kolom tile tujuan
     * @param row        baris tile tujuan
     * @param tileWidth  lebar tile (piksel)
     * @param tileHeight tinggi tile (piksel)
     */
    public void placeAtTile(int col, int row, int tileWidth, int tileHeight) {
        int tw = (tileWidth > 0) ? tileWidth : 32;
        int th = (tileHeight > 0) ? tileHeight : 32;
        this.x = col * tw + (tw / 2) - 48;
        this.y = row * th + (th / 2) - 63;
    }

    /**
     * Menghitung indeks kolom tile tempat tumpuan kaki unit berada.
     *
     * @param tileWidth lebar satu tile (piksel)
     * @return indeks kolom tile saat ini
     */
    public int getTileCol(int tileWidth) {
        int tw = (tileWidth > 0) ? tileWidth : 32;
        return Math.floorDiv(x + 48, tw);
    }

    /**
     * Menghitung indeks baris tile tempat tumpuan kaki unit berada.
     *
     * @param tileHeight tinggi satu tile (piksel)
     * @return indeks baris tile saat ini
     */
    public int getTileRow(int tileHeight) {
        int th = (tileHeight > 0) ? tileHeight : 32;
        return Math.floorDiv(y + 63, th);
    }

    /**
     * Memicu animasi aksi utama unit sesuai perannya (SHOOT, HEAL, atau kombo ATTACK1/ATTACK2).
     */
    @Override
    public void performPrimaryAction() {
        if (role == UnitRole.ARCHER) {
            restartAction("SHOOT");
        } else if (role == UnitRole.MONK) {
            restartAction("HEAL");
        } else {
            // Bergantian antara ATTACK1 dan ATTACK2 untuk variasi visual serangan jarak dekat
            if (attackComboVariant == 1) {
                restartAction("ATTACK1");
                attackComboVariant = 2;
            } else {
                restartAction("ATTACK2");
                attackComboVariant = 1;
            }
        }
    }

    /**
     * Mengurangi HP unit sebesar damage yang diterima; menandai DEAD jika HP habis,
     * atau memperlambat kecepatan gerak selama 2 detik jika unit masih hidup.
     *
     * @param damage besar damage yang masuk (diabaikan jika <= 0 atau unit sudah mati)
     */
    public void takeDamage(int damage) {
        if (unitState == UnitState.DEAD || damage <= 0) return;
        hp = Math.max(0, hp - damage);
        if (hp == 0) {
            markDead();
        } else {
            hitSlowTimerMs = HIT_SLOW_DURATION_MS;
        }
    }

    /**
     * Menandai unit gugur (DEAD) serta membersihkan target dan jalur navigasinya.
     */
    public void markDead() {
        unitState = UnitState.DEAD;
        hitSlowTimerMs = 0;
        targetUnit = null;
        targetSheep = null;
        clearNavigation();
    }

    @Override
    public void update(int deltaMs) {
        super.update(deltaMs);
        if (hitSlowTimerMs > 0 && deltaMs > 0) {
            hitSlowTimerMs = Math.max(0, hitSlowTimerMs - deltaMs);
        }
    }

    /**
     * Menghapus target aktif dan mengembalikan unit yang masih hidup ke state IDLE.
     */
    public void clearTargetsAndReturnIdle() {
        targetUnit = null;
        targetSheep = null;
        clearNavigation();
        if (unitState != UnitState.DEAD) {
            unitState = UnitState.IDLE;
            setAction("IDLE");
        }
    }

    /**
     * Menghapus jalur pathfinding A*, target tile, dan penghitung macet (stuckTicks).
     */
    public void clearNavigation() {
        path = Collections.emptyList();
        waypointIdx = 0;
        goalCol = -1;
        goalRow = -1;
        stuckTicks = 0;
    }

    /**
     * Mengecek apakah unit masih hidup dan belum berstatus DEAD.
     *
     * @return true jika unit masih hidup (HP > 0)
     */
    public boolean isAlive() {
        return unitState != UnitState.DEAD && hp > 0;
    }

    /**
     * Mengecek apakah unit masih hidup dan sedang berada dalam state IDLE.
     *
     * @return true jika unit hidup dan diam menunggu target
     */
    public boolean isIdle() {
        return isAlive() && unitState == UnitState.IDLE;
    }

    // Getter ID unik unit
    public int getId() { return id; }
    // Getter kubu/faksi unit
    public Faction getFaction() { return faction; }
    // Getter peran tempur unit
    public UnitRole getRole() { return role; }
    // Getter HP unit saat ini
    public int getHp() { return hp; }
    // Setter HP unit (dibatasi pada rentang 0..maxHp)
    public void setHp(int hp) { this.hp = Math.max(0, Math.min(maxHp, hp)); }
    // Getter kapasitas HP maksimum unit
    public int getMaxHp() { return maxHp; }

    // Getter state AI unit saat ini
    public UnitState getUnitState() { return unitState; }
    // Setter state AI unit
    public void setUnitState(UnitState unitState) { this.unitState = unitState; }

    // Getter unit target serangan/penyembuhan saat ini
    public Unit getTargetUnit() { return targetUnit; }
    // Setter unit target serangan/penyembuhan
    public void setTargetUnit(Unit targetUnit) { this.targetUnit = targetUnit; }

    // Getter domba target saat ini (untuk TNT Archer atau Monk)
    public Sheep getTargetSheep() { return targetSheep; }
    // Setter domba target saat ini
    public void setTargetSheep(Sheep targetSheep) { this.targetSheep = targetSheep; }

    // Getter sisa cooldown antar aksi tempur/penyembuhan (ms)
    public int getCooldownTimerMs() { return cooldownTimerMs; }
    // Setter sisa cooldown aksi (minimum 0 ms)
    public void setCooldownTimerMs(int cooldownTimerMs) { this.cooldownTimerMs = Math.max(0, cooldownTimerMs); }

    // Mengecek apakah unit sedang dalam durasi perlambatan gerak akibat terkena hit
    public boolean isHitSlowed() { return hitSlowTimerMs > 0; }

    // Getter jumlah tick sejak animasi aksi aktif dimulai
    public int getActionTicks() { return actionTicks; }
    // Setter jumlah tick animasi aksi aktif
    public void setActionTicks(int actionTicks) { this.actionTicks = actionTicks; }

    // Mengecek apakah efek hit/heal sudah diterapkan pada siklus aksi berjalan
    public boolean isHitAppliedThisAction() { return hitAppliedThisAction; }
    // Menandai status penerapan efek hit/heal pada siklus aksi berjalan
    public void setHitAppliedThisAction(boolean hitAppliedThisAction) { this.hitAppliedThisAction = hitAppliedThisAction; }

    // Getter daftar waypoint jalur gerak A*
    public List<int[]> getPath() { return path; }
    // Setter daftar waypoint jalur gerak A* (fallback ke list kosong jika null)
    public void setPath(List<int[]> path) { this.path = (path != null) ? path : Collections.emptyList(); }
    // Getter indeks waypoint yang sedang dituju
    public int getWaypointIdx() { return waypointIdx; }
    // Setter indeks waypoint yang sedang dituju
    public void setWaypointIdx(int waypointIdx) { this.waypointIdx = waypointIdx; }
    // Getter kolom tile tujuan akhir pathfinding
    public int getGoalCol() { return goalCol; }
    // Setter kolom tile tujuan akhir pathfinding
    public void setGoalCol(int goalCol) { this.goalCol = goalCol; }
    // Getter baris tile tujuan akhir pathfinding
    public int getGoalRow() { return goalRow; }
    // Setter baris tile tujuan akhir pathfinding
    public void setGoalRow(int goalRow) { this.goalRow = goalRow; }
    // Getter ID region navigasi yang sedang ditempati unit
    public int getActiveRegion() { return activeRegion; }
    // Setter ID region navigasi unit
    public void setActiveRegion(int activeRegion) { this.activeRegion = activeRegion; }
    // Getter penghitung tick saat unit tertahan tidak bergerak
    public int getStuckTicks() { return stuckTicks; }
    // Setter penghitung tick saat unit tertahan
    public void setStuckTicks(int stuckTicks) { this.stuckTicks = stuckTicks; }
}
