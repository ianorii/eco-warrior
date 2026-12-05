/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : UnitState.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Enum state machine perilaku unit RTS.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package model;

/**
 * Enum state machine untuk mengatur perilaku AI unit pada setiap tick permainan.
 */
public enum UnitState {
    IDLE,           // Diam menunggu atau mencari target baru
    MOVE_TO_TARGET, // Bergerak menuju target menggunakan jalur A*
    ATTACK,         // Menyerang target unit atau domba dalam jangkauan
    HEAL,           // Menyembuhkan domba terbakar atau unit kawan yang terluka
    DEAD            // Unit sudah gugur dan tidak lagi aktif
}
