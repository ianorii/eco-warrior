/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : Tachievement.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Class model untuk merepresentasikan data achievement pemain
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package model;

/**
 * Class model (POJO) yang merepresentasikan satu baris data achievement pemain
 * pada tabel {@code tachievement}.
 */
public class Tachievement {
    // Atribut sesuai kolom pada database
    private String username;    // Nama pemain
    private int destroyer;      // Jumlah objek perusak lingkungan yang dihancurkan
    private int fire;           // Jumlah tembakan yang dilakukan pemain
    private int achievement;    // Total achievement yang diperoleh pemain

    /**
     * Constructor : membuat objek data achievement pemain.
     *
     * @param username    nama pemain
     * @param destroyer   jumlah objek perusak yang dihancurkan
     * @param fire        jumlah tembakan yang dilakukan
     * @param achievement total achievement yang diperoleh
     */
    public Tachievement(String username, int destroyer, int fire, int achievement) {
        this.username    = username;
        this.destroyer   = destroyer;
        this.fire        = fire;
        this.achievement = achievement;
    }

    // Setter dan getter untuk username
    public void setUsername(String username) {
        this.username = username;
    }

    public String getUsername() {
        return this.username;
    }

    // Setter dan getter untuk destroyer
    public void setDestroyer(int destroyer) {
        this.destroyer = destroyer;
    }

    public int getDestroyer() {
        return this.destroyer;
    }

    // Setter dan getter untuk fire
    public void setFire(int fire) {
        this.fire = fire;
    }

    public int getFire() {
        return this.fire;
    }

    // Setter dan getter untuk achievement
    public void setAchievement(int achievement) {
        this.achievement = achievement;
    }

    public int getAchievement() {
        return this.achievement;
    }
}
