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
        // Inisialisasi aksi universal (IDLE dan RUN) dari parent class
        super.initDefaultActions();

        // Registrasi aksi spesifik milik Warrior (serangan pedang combo)
        addAction(new Action("ATTACK", 4, 100, false));
        addAction(new Action("ATTACK1", 4, 100, false));
        addAction(new Action("ATTACK2", 4, 100, false));
    }

    /**
     * Menjalankan aksi utama (serangan) Warrior:
     * Bergantian combo antara ATTACK1 dan ATTACK2.
     */
    @Override
    public void performPrimaryAction() {
        if (attackIndex == 1) {
            setAnimation(Animation.ATTACK1);
            attackIndex = 2;
        } else {
            setAnimation(Animation.ATTACK2);
            attackIndex = 1;
        }
        setFrameIdx(0);
    }

    public int getAttackIndex() {
        return attackIndex;
    }

    public void setAttackIndex(int attackIndex) {
        this.attackIndex = attackIndex;
    }
}
