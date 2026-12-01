/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : Unit.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Model unit RTS permainan (Enemy Archer/Warrior dari Castle dan
             Player Warrior/Monk dari Pemukiman). Mewarisi Character agar
             kompatibel dengan MapRenderer, Pathfinder, dan CollisionManager.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package model;

import java.util.Collections;
import java.util.List;

public class Unit extends Character {
    private final int id;
    private final Faction faction;
    private final UnitRole role;

    private int hp;
    private final int maxHp;
    private UnitState unitState = UnitState.IDLE;

    private Unit targetUnit;
    private Sheep targetSheep;

    private int cooldownTimerMs = 0;
    private int actionTicks = 0;
    private boolean hitAppliedThisAction = false;
    private int attackComboVariant = 1; // 1 = ATTACK1, 2 = ATTACK2

    // State navigasi tile & pathfinding A*
    private List<int[]> path = Collections.emptyList();
    private int waypointIdx = 0;
    private int goalCol = -1;
    private int goalRow = -1;
    private int activeRegion = TiledMap.REGION_NONE;
    private int stuckTicks = 0;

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

    private void initRoleActions() {
        actions.clear();
        if (role == UnitRole.ARCHER) {
            // Enemy penyerang domba: TNT Purple (grid 7 kolom x 3 baris, 192x192 -> render 96x96)
            String tntPath = GameConfig.get("game.tnt", GameConfig.get("game.archerIdle"));
            addAction(new Action("IDLE", 6, 100, true, tntPath, 7, 3, 0, 96));
            addAction(new Action("RUN", 6, 100, true, GameConfig.get("game.archerRun", tntPath), 7, 3, 1, 96));
            addAction(new Action("SHOOT", 7, 100, false, GameConfig.get("game.archerShoot", tntPath), 7, 3, 2, 96));
        } else if (role == UnitRole.WARRIOR && faction == Faction.ENEMY) {
            // Enemy penyerang player: Torch Red (grid 7 kolom x 5 baris, 192x192 -> render 96x96)
            String torchPath = GameConfig.get("game.torch", GameConfig.get("game.warriorEnemyIdle"));
            addAction(new Action("IDLE", 7, 100, true, torchPath, 7, 5, 0, 96));
            addAction(new Action("RUN", 6, 100, true, GameConfig.get("game.warriorEnemyRun", torchPath), 7, 5, 1, 96));
            addAction(new Action("ATTACK1", 6, 100, false, GameConfig.get("game.warriorEnemyAttack1", torchPath), 7, 5, 2, 96));
            addAction(new Action("ATTACK2", 6, 100, false, GameConfig.get("game.warriorEnemyAttack2", torchPath), 7, 5, 2, 96));
        } else if (role == UnitRole.WARRIOR) {
            addAction(new Action("IDLE", 8, 100, true, GameConfig.get("game.warriorIdle")));
            addAction(new Action("RUN", 6, 100, true, GameConfig.get("game.warriorRun")));
            addAction(new Action("ATTACK1", 4, 100, false, GameConfig.get("game.warriorAttack1")));
            addAction(new Action("ATTACK2", 4, 100, false, GameConfig.get("game.warriorAttack2")));
        } else {
            addAction(new Action("IDLE", 6, 100, true, GameConfig.get("game.monkIdle")));
            addAction(new Action("RUN", 4, 100, true, GameConfig.get("game.monkRun")));
            addAction(new Action("HEAL", 11, 100, false, GameConfig.get("game.monkHeal")));
        }
        setAction("IDLE");
    }

    /**
     * Menempatkan unit tepat pada tile (col, row) berdasarkan tumpuan kaki (+48, +63).
     */
    public void placeAtTile(int col, int row, int tileWidth, int tileHeight) {
        int tw = (tileWidth > 0) ? tileWidth : 32;
        int th = (tileHeight > 0) ? tileHeight : 32;
        this.x = col * tw + (tw / 2) - 48;
        this.y = row * th + (th / 2) - 63;
    }

    public int getTileCol(int tileWidth) {
        int tw = (tileWidth > 0) ? tileWidth : 32;
        return Math.floorDiv(x + 48, tw);
    }

    public int getTileRow(int tileHeight) {
        int th = (tileHeight > 0) ? tileHeight : 32;
        return Math.floorDiv(y + 63, th);
    }

    @Override
    public void performPrimaryAction() {
        if (role == UnitRole.ARCHER) {
            restartAction("SHOOT");
        } else if (role == UnitRole.MONK) {
            restartAction("HEAL");
        } else {
            if (attackComboVariant == 1) {
                restartAction("ATTACK1");
                attackComboVariant = 2;
            } else {
                restartAction("ATTACK2");
                attackComboVariant = 1;
            }
        }
    }

    public void takeDamage(int damage) {
        if (unitState == UnitState.DEAD || damage <= 0) return;
        hp = Math.max(0, hp - damage);
        if (hp == 0) {
            markDead();
        }
    }

    public void markDead() {
        unitState = UnitState.DEAD;
        targetUnit = null;
        targetSheep = null;
        clearNavigation();
    }

    public void clearTargetsAndReturnIdle() {
        targetUnit = null;
        targetSheep = null;
        clearNavigation();
        if (unitState != UnitState.DEAD) {
            unitState = UnitState.IDLE;
            setAction("IDLE");
        }
    }

    public void clearNavigation() {
        path = Collections.emptyList();
        waypointIdx = 0;
        goalCol = -1;
        goalRow = -1;
        stuckTicks = 0;
    }

    public boolean isAlive() {
        return unitState != UnitState.DEAD && hp > 0;
    }

    public boolean isIdle() {
        return isAlive() && unitState == UnitState.IDLE;
    }

    public int getId() { return id; }
    public Faction getFaction() { return faction; }
    public UnitRole getRole() { return role; }
    public int getHp() { return hp; }
    public void setHp(int hp) { this.hp = Math.max(0, Math.min(maxHp, hp)); }
    public int getMaxHp() { return maxHp; }

    public UnitState getUnitState() { return unitState; }
    public void setUnitState(UnitState unitState) { this.unitState = unitState; }

    public Unit getTargetUnit() { return targetUnit; }
    public void setTargetUnit(Unit targetUnit) { this.targetUnit = targetUnit; }

    public Sheep getTargetSheep() { return targetSheep; }
    public void setTargetSheep(Sheep targetSheep) { this.targetSheep = targetSheep; }

    public int getCooldownTimerMs() { return cooldownTimerMs; }
    public void setCooldownTimerMs(int cooldownTimerMs) { this.cooldownTimerMs = Math.max(0, cooldownTimerMs); }

    public int getActionTicks() { return actionTicks; }
    public void setActionTicks(int actionTicks) { this.actionTicks = actionTicks; }

    public boolean isHitAppliedThisAction() { return hitAppliedThisAction; }
    public void setHitAppliedThisAction(boolean hitAppliedThisAction) { this.hitAppliedThisAction = hitAppliedThisAction; }

    public List<int[]> getPath() { return path; }
    public void setPath(List<int[]> path) { this.path = (path != null) ? path : Collections.emptyList(); }
    public int getWaypointIdx() { return waypointIdx; }
    public void setWaypointIdx(int waypointIdx) { this.waypointIdx = waypointIdx; }
    public int getGoalCol() { return goalCol; }
    public void setGoalCol(int goalCol) { this.goalCol = goalCol; }
    public int getGoalRow() { return goalRow; }
    public void setGoalRow(int goalRow) { this.goalRow = goalRow; }
    public int getActiveRegion() { return activeRegion; }
    public void setActiveRegion(int activeRegion) { this.activeRegion = activeRegion; }
    public int getStuckTicks() { return stuckTicks; }
    public void setStuckTicks(int stuckTicks) { this.stuckTicks = stuckTicks; }
}
