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

import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Mengelola seluruh {@link VisualEffect} yang sedang aktif di arena permainan,
 * termasuk pembaruan animasi per tick dan pembersihan efek yang sudah selesai.
 */
public class EffectManager {
    private final List<VisualEffect> effects = new CopyOnWriteArrayList<>(); // Daftar efek visual aktif (aman untuk thread render & tick)

    /**
     * Menambahkan instance efek visual baru jika belum terdaftar.
     *
     * @param effect objek efek visual
     */
    public void addEffect(VisualEffect effect) {
        if (effect != null && !effects.contains(effect)) {
            effects.add(effect);
        }
    }

    /**
     * Menghapus efek visual tertentu secara manual.
     *
     * @param effect objek efek visual yang akan dihapus
     */
    public void removeEffect(VisualEffect effect) {
        effects.remove(effect);
    }

    /**
     * Menghapus seluruh efek visual aktif (misalnya saat restart permainan).
     */
    public void clear() {
        effects.clear();
    }

    /**
     * Mengambil daftar efek visual aktif (read-only) untuk dirender oleh View.
     *
     * @return list read-only berisi objek VisualEffect aktif
     */
    public List<VisualEffect> getEffects() {
        return Collections.unmodifiableList(effects);
    }

    /**
     * Memperbarui frame seluruh efek aktif dan menghapus yang sudah selesai.
     *
     * @param deltaMs waktu berlalu sejak tick terakhir (ms)
     */
    public void update(int deltaMs) {
        for (VisualEffect effect : effects) {
            effect.update(deltaMs);
        }
        // Hapus otomatis efek non-looping atau proyektil yang sudah selesai
        effects.removeIf(VisualEffect::isFinished);
    }
}
