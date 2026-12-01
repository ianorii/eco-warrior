/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : Archer.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Subclass karakter spesifik untuk unit Archer (Pemanah).
             Mewarisi class Character, mendaftarkan aksi IDLE, RUN, dan SHOOT
             dari config/game.properties, serta menembakkan panah saat aksi utama.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package model;

public class Archer extends Character {
    // Indeks frame saat proyektil dilepas pada sprite lempar TNT/Archer
    public static final int SHOOT_RELEASE_TICK = 2;

    /**
     * Constructor default pada koordinat (0, 0).
     */
    public Archer() {
        this(0, 0);
    }

    /**
     * Constructor dengan koordinat awal.
     *
     * @param x posisi X awal di layar
     * @param y posisi Y awal di layar
     */
    public Archer(int x, int y) {
        super(x, y);
    }

    /**
     * Constructor dengan posisi dan arah hadap awal.
     *
     * @param x          posisi X awal di layar
     * @param y          posisi Y awal di layar
     * @param facingLeft arah hadap awal (true jika menghadap kiri)
     */
    public Archer(int x, int y, boolean facingLeft) {
        super(x, y);
        setFacingLeft(facingLeft);
    }

    @Override
    protected void initDefaultActions() {
        // Registrasi seluruh aksi milik pelempar TNT/Archer beserta layout multi-baris
        String tntPath = GameConfig.get("game.tnt", GameConfig.get("game.archerIdle"));
        addAction(new Action("IDLE", 6, 100, true, tntPath, 7, 3, 0, 96));
        addAction(new Action("RUN", 6, 100, true, GameConfig.get("game.archerRun", tntPath), 7, 3, 1, 96));
        addAction(new Action("SHOOT", 7, 100, false, GameConfig.get("game.archerShoot", tntPath), 7, 3, 2, 96));
        setAction("IDLE");
    }

    /**
     * Menjalankan aksi utama (menembak) milik Archer.
     */
    @Override
    public void performPrimaryAction() {
        restartAction("SHOOT");
    }
}
