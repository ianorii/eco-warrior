/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : NpcController.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Modul presenter untuk mengelola daftar NPC, memperbarui animasi,
             serta menampung logika perilaku/interaksi NPC di arena.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import model.Character;
import model.TiledMap;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class NpcController {
    private final List<Character> npcs = new ArrayList<>();
    private TiledMap model;
    private CollisionManager collisionManager;
    private Pathfinder pathfinder;

    public NpcController() {
    }

    public void setNavigationDependencies(TiledMap model, CollisionManager collisionManager, Pathfinder pathfinder) {
        this.model = model;
        this.collisionManager = collisionManager;
        this.pathfinder = pathfinder;
    }

    public void setModel(TiledMap model) {
        this.model = model;
    }

    public void addNpc(Character npc) {
        if (npc != null && !npcs.contains(npc)) {
            npcs.add(npc);
        }
    }

    public void removeNpc(Character npc) {
        npcs.remove(npc);
    }

    public List<Character> getNpcs() {
        return Collections.unmodifiableList(npcs);
    }

    /**
     * Memperbarui animasi dan perilaku seluruh NPC pada setiap tick.
     *
     * @param deltaMs waktu berlalu sejak tick terakhir (ms)
     */
    public void update(int deltaMs) {
        update(deltaMs, null);
    }

    /**
     * Memperbarui animasi, navigasi pathfinding, dan perilaku seluruh NPC pada setiap tick.
     *
     * @param deltaMs waktu berlalu sejak tick terakhir (ms)
     * @param player  karakter pemain (opsional, digunakan jika NPC menuju/mengikuti pemain)
     */
    public void update(int deltaMs, Character player) {
        for (Character npc : npcs) {
            // TODO: Panggil algoritma pathfinding di sini jika NPC ingin bergerak menuju target (misal player / titik patroli):
            // 1. Hitung tile NPC saat ini dan tile target dari model.getTileWidth() / getTileHeight().
            // 2. Panggil pathfinder.findPath(npc, startCol, startRow, goalCol, goalRow).
            // 3. Jika jalur tersedia, gerakkan NPC langkah demi langkah memakai collisionManager.moveWithSliding(...),
            //    lalu perbarui npc.setFacingLeft(...) dan npc.setAction("RUN") / npc.setAction("IDLE").
            npc.updateBehavior(deltaMs);
            npc.update(deltaMs);
        }
    }
}
