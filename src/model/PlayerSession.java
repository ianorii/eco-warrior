package model;

/**
 * Menyimpan informasi sesi pemain yang sedang aktif (username dari layar Menu).
 */
public class PlayerSession {
    private String activeUsername = "";

    public String getActiveUsername() {
        return activeUsername;
    }

    public void setActiveUsername(String activeUsername) {
        this.activeUsername = (activeUsername != null) ? activeUsername.trim() : "";
    }
}
