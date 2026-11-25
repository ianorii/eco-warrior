/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : Warrior.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Subclass karakter spesifik untuk unit Warrior (Ksatria).
             Mewarisi class Character dan memiliki perilaku serangan
             combo bergantian (ATTACK1 <-> ATTACK2).
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package model;

public class Warrior extends Character {
    private int attackIndex = 1; // 1 = ATTACK1, 2 = ATTACK2

    /**
     * Constructor default pada koordinat (0, 0).
     */
    public Warrior() {
        this(0, 0);
    }

    /**
     * Constructor dengan koordinat awal.
     *
     * @param x posisi X awal di layar
     * @param y posisi Y awal di layar
     */
    public Warrior(int x, int y) {
        super(x, y);
    }

    /**
     * Constructor dengan posisi dan arah hadap awal.
     *
     * @param x          posisi X awal di layar
     * @param y          posisi Y awal di layar
     * @param facingLeft arah hadap awal (true jika menghadap kiri)
     */
    public Warrior(int x, int y, boolean facingLeft) {
        super(x, y);
        setFacingLeft(facingLeft);
    }

    @Override
    protected void initDefaultActions() {
        // Registrasi seluruh aksi milik Warrior beserta path sprite sheet dari config
        addAction(new Action("IDLE", 8, 100, true, GameConfig.get("game.warriorIdle")));
        addAction(new Action("RUN", 6, 100, true, GameConfig.get("game.warriorRun")));
        addAction(new Action("ATTACK1", 4, 100, false, GameConfig.get("game.warriorAttack1")));
        addAction(new Action("ATTACK2", 4, 100, false, GameConfig.get("game.warriorAttack2")));
        setAction("IDLE");
    }

    /**
     * Menjalankan aksi utama (serangan) Warrior:
     * Bergantian combo antara ATTACK1 dan ATTACK2.
     */
    @Override
    public void performPrimaryAction() {
        if (attackIndex == 1) {
            restartAction("ATTACK1");
            attackIndex = 2;
        } else {
            restartAction("ATTACK2");
            attackIndex = 1;
        }
    }

    public int getAttackIndex() {
        return attackIndex;
    }

    public void setAttackIndex(int attackIndex) {
        this.attackIndex = attackIndex;
    }
}
