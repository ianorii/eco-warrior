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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class NpcController {
    private final List<Character> npcs = new ArrayList<>();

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
        for (Character npc : npcs) {
            npc.updateBehavior(deltaMs);
            npc.update(deltaMs);
        }
    }
}
