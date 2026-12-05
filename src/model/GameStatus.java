/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : GameStatus.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Enum status sesi permainan (berjalan, dijeda, atau game over).
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package model;

/**
 * Enum status siklus hidup sesi permainan saat ini.
 */
public enum GameStatus {
    RUNNING,   // Permainan sedang berjalan aktif
    PAUSED,    // Permainan sedang dijeda sementara
    GAME_OVER  // Permainan telah berakhir
}
