/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : EffectManager.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Modul presenter untuk mengelola siklus hidup seluruh VisualEffect
             aktif dan menghapus efek yang animasinya sudah selesai.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package presenter;

import model.VisualEffect;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

public class EffectManager {
    private final List<VisualEffect> effects = new ArrayList<>();

    public void addEffect(VisualEffect effect) {
        if (effect != null && !effects.contains(effect)) {
            effects.add(effect);
        }
    }

    public void removeEffect(VisualEffect effect) {
        effects.remove(effect);
    }

    public List<VisualEffect> getEffects() {
        return Collections.unmodifiableList(effects);
    }

    /**
     * Memperbarui frame seluruh efek aktif dan menghapus yang sudah selesai.
     *
     * @param deltaMs waktu berlalu sejak tick terakhir (ms)
     */
    public void update(int deltaMs) {
        Iterator<VisualEffect> it = effects.iterator();
        while (it.hasNext()) {
            VisualEffect effect = it.next();
            effect.update(deltaMs);
            if (effect.isFinished()) {
                it.remove();
            }
        }
    }
}
