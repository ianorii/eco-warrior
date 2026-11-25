/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : Pathfinder.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Template modul presenter untuk algoritma pathfinding NPC (A* / BFS / dll.)
             berdasarkan data walkable peta TiledMap dan okupansi tile dinamis
             dari CollisionManager.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import model.Character;
import model.TiledMap;

import java.util.Collections;
import java.util.List;

public class Pathfinder {
    private TiledMap model;
    private CollisionManager collisionManager;

    public Pathfinder(TiledMap model, CollisionManager collisionManager) {
        this.model = model;
        this.collisionManager = collisionManager;
    }

    public void setModel(TiledMap model) {
        this.model = model;
    }

    public void setCollisionManager(CollisionManager collisionManager) {
        this.collisionManager = collisionManager;
    }

    /**
     * Mencari jalur tile (daftar pasangan koordinat {col, row}) dari posisi awal
     * menuju posisi tujuan untuk karakter {@code mover}.
     *
     * @param mover    karakter yang akan mencari jalur (untuk pengecekan self-occupancy)
     * @param startCol kolom tile awal
     * @param startRow baris tile awal
     * @param goalCol  kolom tile tujuan
     * @param goalRow  baris tile tujuan
     * @return daftar tile {col, row} berurutan dari awal ke tujuan, atau list kosong jika tidak ada jalur
     */
    public List<int[]> findPath(Character mover, int startCol, int startRow, int goalCol, int goalRow) {
        // TODO: Implementasikan algoritma pathfinding (misalnya A* atau BFS) di sini.
        // Referensi helper yang sudah tersedia:
        // - Ukuran grid peta : model.getMapWidth(), model.getMapHeight()
        // - Validasi tile walkable & tidak ditempati karakter lain :
        //   collisionManager.isTileWalkableFor(col, row, mover)
        // - Aturan perpindahan antar-walkable melewati Connect :
        //   model.getTileRegion(col, row) (TiledMap.REGION_CONNECT = 99)
        return Collections.emptyList();
    }
}
