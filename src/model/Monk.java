/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : Monk.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Subclass karakter spesifik untuk unit Monk (Biksu / Penyembuh).
             Mewarisi class Character dan mendaftarkan aksi IDLE, RUN, serta HEAL
             dari config/game.properties.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package model;

public class Monk extends Character {

    /**
     * Constructor default pada koordinat (0, 0).
     */
    public Monk() {
        this(0, 0);
    }

    /**
     * Constructor dengan koordinat awal.
     *
     * @param x posisi X awal di layar
     * @param y posisi Y awal di layar
     */
    public Monk(int x, int y) {
        super(x, y);
    }

    /**
     * Constructor dengan posisi dan arah hadap awal.
     *
     * @param x          posisi X awal di layar
     * @param y          posisi Y awal di layar
     * @param facingLeft arah hadap awal (true jika menghadap kiri)
     */
    public Monk(int x, int y, boolean facingLeft) {
        super(x, y);
        setFacingLeft(facingLeft);
    }

    @Override
    protected void initDefaultActions() {
        // Registrasi seluruh aksi milik Monk beserta path sprite sheet dari game.properties
        addAction(new Action("IDLE", 6, 100, true, GameConfig.get("game.monkIdle")));
        addAction(new Action("RUN", 4, 100, true, GameConfig.get("game.monkRun")));
        addAction(new Action("HEAL", 11, 100, false, GameConfig.get("game.monkHeal")));
        setAction("IDLE");
    }

    /**
     * Menjalankan aksi utama (penyembuhan) Monk.
     */
    @Override
    public void performPrimaryAction() {
        restartAction("HEAL");
    }

    /**
     * Hook untuk logika perilaku mandiri NPC Monk (opsional).
     * Saat ini dibiarkan kosong agar Monk tetap menjadi NPC statis.
     *
     * @param deltaMs waktu berlalu sejak tick terakhir (ms)
     */
    @Override
    public void updateBehavior(int deltaMs) {
        // Kosong: NPC statis (tambahkan logika mandiri di sini jika nanti diperlukan)
    }
}
