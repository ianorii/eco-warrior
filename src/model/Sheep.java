/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : Sheep.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Model murni entitas Domba dengan siklus hidup Normal -> Burning -> Gone,
             timer terbakar, animasi sprite 64x64, dan state wander sederhana.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package model;

import java.awt.image.BufferedImage;
import java.util.Collections;
import java.util.List;

public class Sheep {
    public enum State {
        NORMAL,
        BURNING,
        GONE
    }

    public enum Anim {
        IDLE(6, 120),
        MOVE(4, 100),
        GRASS(12, 120);

        private final int totalFrames;
        private final int frameDurationMs;

        Anim(int totalFrames, int frameDurationMs) {
            this.totalFrames = totalFrames;
            this.frameDurationMs = frameDurationMs;
        }

        public int getTotalFrames() {
            return totalFrames;
        }

        public int getFrameDurationMs() {
            return frameDurationMs;
        }
    }

    private final int id;
    private int x;
    private int y;
    private int tileCol;
    private int tileRow;
    private int activeRegion = TiledMap.REGION_NONE;

    private State state = State.NORMAL;
    private int burnTimerMs = 0;
    private int maxBurnDurationMs = 10000;
    private int wanderTimerMs = 0;
    private int moveTargetCol = -1;
    private int moveTargetRow = -1;

    private List<int[]> path = Collections.emptyList();
    private int waypointIdx = 0;
    private int goalCol = -1;
    private int goalRow = -1;

    private boolean facingLeft = false;
    private Anim anim = Anim.IDLE;
    private int frameIdx = 0;
    private int frameTimerMs = 0;

    private final String idleSpritePath;
    private final String moveSpritePath;
    private final String grassSpritePath;
    private BufferedImage idleSheet;
    private BufferedImage moveSheet;
    private BufferedImage grassSheet;

    private VisualEffect fireEffect;

    public Sheep(int id, int col, int row, int tileWidth, int tileHeight) {
        this.id = id;
        this.idleSpritePath = GameConfig.get("game.sheepIdle");
        this.moveSpritePath = GameConfig.get("game.sheepMove");
        this.grassSpritePath = GameConfig.get("game.sheepGrass");
        placeAtTile(col, row, tileWidth, tileHeight);
    }

    /**
     * Menempatkan domba tepat di tengah tile (col, row) untuk sprite 64x64.
     */
    public void placeAtTile(int col, int row, int tileWidth, int tileHeight) {
        this.tileCol = col;
        this.tileRow = row;
        int tw = (tileWidth > 0) ? tileWidth : 32;
        int th = (tileHeight > 0) ? tileHeight : 32;
        this.x = col * tw + (tw / 2) - 32;
        this.y = row * th + (th / 2) - 32;
    }

    /**
     * Memperbarui koordinat tile domba dari posisi piksel saat ini.
     */
    public void syncTileFromPixels(int tileWidth, int tileHeight) {
        int tw = (tileWidth > 0) ? tileWidth : 32;
        int th = (tileHeight > 0) ? tileHeight : 32;
        this.tileCol = Math.floorDiv(x + 32, tw);
        this.tileRow = Math.floorDiv(y + 32, th);
    }

    /**
     * Mengubah status domba menjadi Burning dan mengatur timer terbakar.
     */
    public void ignite(int burnDurationMs) {
        if (state == State.GONE) return;
        this.state = State.BURNING;
        this.maxBurnDurationMs = Math.max(1, burnDurationMs);
        this.burnTimerMs = this.maxBurnDurationMs;
        this.moveTargetCol = -1;
        this.moveTargetRow = -1;
        clearPath();
        setAnim(Anim.IDLE);
    }

    /**
     * Menyembuhkan domba dari status Burning kembali ke Normal.
     */
    public void extinguishAndHeal() {
        if (state == State.GONE) return;
        this.state = State.NORMAL;
        this.burnTimerMs = 0;
        clearPath();
        if (this.fireEffect != null) {
            this.fireEffect.setFinished(true);
            this.fireEffect = null;
        }
    }

    /**
     * Menandai domba hilang permanen (Gone).
     */
    public void markGone() {
        this.state = State.GONE;
        this.burnTimerMs = 0;
        this.moveTargetCol = -1;
        this.moveTargetRow = -1;
        clearPath();
        if (this.fireEffect != null) {
            this.fireEffect.setFinished(true);
            this.fireEffect = null;
        }
    }

    public void clearPath() {
        this.path = Collections.emptyList();
        this.waypointIdx = 0;
        this.goalCol = -1;
        this.goalRow = -1;
    }

    public List<int[]> getPath() { return path; }
    public void setPath(List<int[]> path) { this.path = (path != null) ? path : Collections.emptyList(); }
    public int getWaypointIdx() { return waypointIdx; }
    public void setWaypointIdx(int waypointIdx) { this.waypointIdx = waypointIdx; }
    public int getGoalCol() { return goalCol; }
    public void setGoalCol(int goalCol) { this.goalCol = goalCol; }
    public int getGoalRow() { return goalRow; }
    public void setGoalRow(int goalRow) { this.goalRow = goalRow; }

    /**
     * Memperbarui frame animasi domba.
     */
    public void updateAnimation(int deltaMs) {
        if (state == State.GONE || deltaMs <= 0) return;

        int duration = anim.getFrameDurationMs();
        int total = anim.getTotalFrames();
        frameTimerMs += deltaMs;
        while (duration > 0 && frameTimerMs >= duration) {
            frameTimerMs -= duration;
            frameIdx = (frameIdx + 1) % total;
        }
    }

    public int getFootY() {
        return y + 42;
    }

    public int getId() { return id; }
    public int getX() { return x; }
    public void setX(int x) { this.x = x; }
    public int getY() { return y; }
    public void setY(int y) { this.y = y; }
    public int getTileCol() { return tileCol; }
    public void setTileCol(int tileCol) { this.tileCol = tileCol; }
    public int getTileRow() { return tileRow; }
    public void setTileRow(int tileRow) { this.tileRow = tileRow; }
    public int getActiveRegion() { return activeRegion; }
    public void setActiveRegion(int activeRegion) { this.activeRegion = activeRegion; }

    public State getState() { return state; }
    public void setState(State state) { this.state = state; }
    public boolean isNormal() { return state == State.NORMAL; }
    public boolean isBurning() { return state == State.BURNING; }
    public boolean isGone() { return state == State.GONE; }

    public int getBurnTimerMs() { return burnTimerMs; }
    public void setBurnTimerMs(int burnTimerMs) { this.burnTimerMs = burnTimerMs; }
    public int getMaxBurnDurationMs() { return maxBurnDurationMs; }

    public int getWanderTimerMs() { return wanderTimerMs; }
    public void setWanderTimerMs(int wanderTimerMs) { this.wanderTimerMs = wanderTimerMs; }
    public int getMoveTargetCol() { return moveTargetCol; }
    public int getMoveTargetRow() { return moveTargetRow; }
    public void setMoveTarget(int col, int row) {
        this.moveTargetCol = col;
        this.moveTargetRow = row;
    }
    public void clearMoveTarget() {
        this.moveTargetCol = -1;
        this.moveTargetRow = -1;
    }
    public boolean hasMoveTarget() {
        return moveTargetCol >= 0 && moveTargetRow >= 0;
    }

    public boolean isFacingLeft() { return facingLeft; }
    public void setFacingLeft(boolean facingLeft) { this.facingLeft = facingLeft; }

    public Anim getAnim() { return anim; }
    public void setAnim(Anim anim) {
        if (anim != null && this.anim != anim) {
            this.anim = anim;
            this.frameIdx = 0;
            this.frameTimerMs = 0;
        }
    }

    public int getFrameIdx() { return frameIdx; }
    public int getTotalFrames() { return anim.getTotalFrames(); }

    public String getActiveSpritePath() {
        switch (anim) {
            case MOVE: return moveSpritePath;
            case GRASS: return grassSpritePath;
            case IDLE:
            default: return idleSpritePath;
        }
    }

    public BufferedImage getActiveSpriteSheet() {
        switch (anim) {
            case MOVE: return moveSheet;
            case GRASS: return grassSheet;
            case IDLE:
            default: return idleSheet;
        }
    }

    public String getIdleSpritePath() { return idleSpritePath; }
    public String getMoveSpritePath() { return moveSpritePath; }
    public String getGrassSpritePath() { return grassSpritePath; }

    public BufferedImage getIdleSheet() { return idleSheet; }
    public void setIdleSheet(BufferedImage idleSheet) { this.idleSheet = idleSheet; }
    public BufferedImage getMoveSheet() { return moveSheet; }
    public void setMoveSheet(BufferedImage moveSheet) { this.moveSheet = moveSheet; }
    public BufferedImage getGrassSheet() { return grassSheet; }
    public void setGrassSheet(BufferedImage grassSheet) { this.grassSheet = grassSheet; }

    public VisualEffect getFireEffect() { return fireEffect; }
    public void setFireEffect(VisualEffect fireEffect) { this.fireEffect = fireEffect; }
}
