package model;

public class Tachievement {
    // Atribut sesuai kolom pada database
    private String username;
    private int destroyer;
    private int fire;
    private int achievement;

    // Constructor
    public Tachievement(String username, int destroyer, int fire, int achievement) {
        this.username = username;
        this.destroyer = destroyer;
        this.fire = fire;
        this.achievement = achievement;
    }

    // Setter and getter for username
    public void setUsername(String username) {
        this.username = username;
    }
    public String getUsername() {
        return this.username;
    }

    // Setter and getter for destroyer
    public void setDestroyer(int destroyer) {
        this.destroyer = destroyer;
    }
    public int getDestroyer() {
        return this.destroyer;
    }

    // Setter and getter for fire
    public void setFire(int fire) {
        this.fire = fire;
    }
    public int getFire() {
        return this.fire;
    }

    // Setter and getter for achievement
    public void setAchievement(int achievement) {
        this.achievement = achievement;
    }
    public int getAchievement() {
        return this.achievement;
    }
}
