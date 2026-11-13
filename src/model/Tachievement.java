package model;

public class Tachievement {
    // atribut sesuai kolom pada database
    private String username;
    private int destroyer;
    private int fire;
    private int achievement;

    // constructor
    public Tachievement(String username, int destroyer, int fire, int achievement) {
        this.username = username;
        this.destroyer = destroyer;
        this.fire = fire;
        this.achievement = achievement;
    }

    // setter and getter for username
    public void setUsername(String username) {
        this.username = username;
    }
    public String getUsername() {
        return this.username;
    }

    // setter and getter for destroyer
    public void setDestroyer(int destroyer) {
        this.destroyer = destroyer;
    }
    public int getDestroyer() {
        return this.destroyer;
    }

    // setter and getter for fire
    public void setFire(int fire) {
        this.fire = fire;
    }
    public int getFire() {
        return this.fire;
    }

    // setter and getter for achievement
    public void setAchievement(int achievement) {
        this.achievement = achievement;
    }
    public int getAchievement() {
        return this.achievement;
    }
}
