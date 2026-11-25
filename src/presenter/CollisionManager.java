/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : CollisionManager.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Modul presenter untuk menangani okupansi tile oleh karakter,
             validasi tile walkable dinamis, serta pergerakan bertahap (sliding)
             sesuai aturan layer Walkable dan Connect.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import model.Character;
import model.TiledMap;

public class CollisionManager {
    // Offset hitbox tumpuan kaki karakter (konsisten dengan TiledMap)
    private static final int FOOT_LEFT_OFFSET = 40;
    private static final int FOOT_RIGHT_OFFSET = 56;
    private static final int FOOT_TOP_OFFSET = 60;
    private static final int FOOT_BOTTOM_OFFSET = 66;

    private TiledMap model;
    private Character player;
    private final NpcController npcController;

    public CollisionManager(TiledMap model, Character player, NpcController npcController) {
        this.model = model;
        this.player = player;
        this.npcController = npcController;
    }

    public void setModel(TiledMap model) {
        this.model = model;
    }

    public void setPlayer(Character player) {
        this.player = player;
    }

    public int getTileWidth() {
        return (model != null && model.getTileWidth() > 0) ? model.getTileWidth() : 32;
    }

    public int getTileHeight() {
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
        if (player != null && player != self && doesPositionOccupyTile(player.getX(), player.getY(), col, row)) {
            return true;
        }
        if (npcController != null) {
            for (Character npc : npcController.getNpcs()) {
                if (npc != null && npc != self && doesPositionOccupyTile(npc.getX(), npc.getY(), col, row)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Mengecek apakah tile (col, row) dapat dilalui secara statis maupun dinamis.
     */
    public boolean isTileWalkable(int col, int row) {
        return isTileWalkableFor(col, row, null);
    }

    /**
     * Mengecek apakah tile (col, row) dapat dilalui oleh {@code self}.
     *
     * TODO: Gunakan method ini di dalam Pathfinder.findPath(...) untuk memeriksa apakah
     * tile tetangga walkable sekaligus tidak sedang ditempati karakter lain.
     * Jika pathfinding memperhitungkan aturan transisi antar-walkable melalui Connect,
     * kombinasikan pula dengan model.getTileRegion(col, row) / isCharacterMoveAllowedFor(...).
     */
    public boolean isTileWalkableFor(int col, int row, Character self) {
        if (model != null && !model.isTileWalkable(col, row)) {
            return false;
        }
        return !isTileOccupiedByOther(col, row, self);
    }

    /**
     * Mengecek apakah posisi layar (posX, posY) untuk {@code mover} bertabrakan dengan tile karakter lain.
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
     * Mengecek apakah perpindahan {@code mover} ke (nextX, nextY) diperbolehkan.
     */
    public boolean isCharacterMoveAllowedFor(Character mover, int nextX, int nextY, int moverRegion) {
        if (model != null && !model.isCharacterMoveAllowed(nextX, nextY, moverRegion)) {
            return false;
        }
        return !isCharacterPositionOccupiedByOther(mover, nextX, nextY);
    }

    /**
     * Menggerakkan karakter secara bertahap pada sumbu X lalu Y (mendukung sliding di tepi
     * rintangan, tangga Connect, dan karakter lain), lalu mengembalikan region aktif terbaru.
     */
    public int moveWithSliding(Character mover, int dx, int dy, int currentRegion) {
        if (mover == null) return currentRegion;

        int currentX = mover.getX();
        int currentY = mover.getY();
        int activeRegion = currentRegion;

        int maxW = (model != null) ? model.getScreenWidth() - 96 : 1024 - 96;
        int maxH = (model != null) ? model.getScreenHeight() - 96 : 768 - 96;

        int stepX = Integer.signum(dx);
        int stepY = Integer.signum(dy);

        for (int i = 0; i < Math.abs(dx); i++) {
            int nextX = currentX + stepX;
            if (nextX >= 0 && nextX <= maxW && isCharacterMoveAllowedFor(mover, nextX, currentY, activeRegion)) {
                currentX = nextX;
                if (model != null) {
                    activeRegion = model.resolveActiveRegion(currentX, currentY, activeRegion);
                }
            } else {
                break;
            }
        }

        for (int i = 0; i < Math.abs(dy); i++) {
            int nextY = currentY + stepY;
            if (nextY >= 0 && nextY <= maxH && isCharacterMoveAllowedFor(mover, currentX, nextY, activeRegion)) {
                currentY = nextY;
                if (model != null) {
                    activeRegion = model.resolveActiveRegion(currentX, currentY, activeRegion);
                }
            } else {
                break;
            }
        }

        mover.setX(currentX);
        mover.setY(currentY);
        return activeRegion;
    }
}
