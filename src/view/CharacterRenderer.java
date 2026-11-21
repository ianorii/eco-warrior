/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : CharacterRenderer.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Renderer karakter di sisi view. Menggambar frame animasi aktif
             dari sprite sheet ke posisi karakter di layar. Detail pemotongan
             sprite sheet didelegasikan ke SpriteRenderer.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package view;

import model.Character;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

public final class CharacterRenderer {

    private CharacterRenderer() {
        // Utility class : tidak perlu diinstansiasi
    }

    /**
     * Menggambar karakter dengan sprite sheet milik animasi yang sedang aktif.
     * Sheet diasumsikan berisi frame berjajar horizontal (satu baris).
     *
     * @param g2d       objek grafis tujuan
     * @param character state karakter yang akan digambar
     * @param sheet     sprite sheet untuk animasi aktif (IDLE/RUN/ATTACK)
     */
    public static void draw(Graphics2D g2d, Character character, BufferedImage sheet) {
        if (character == null || sheet == null) return;

        Character.Animation animation = character.getAnimation();
        int totalFrames = (animation != null) ? animation.getTotalFrames() : character.getTotalFrames();
        if (totalFrames <= 0) return;

        // Lebar frame dihitung dari lebar sprite sheet / jumlah frame animasi
        int frameWidth = sheet.getWidth() / totalFrames;
        int frameHeight = sheet.getHeight();

        SpriteRenderer.drawFrame(
            g2d, sheet,
            character.getFrameIdx(), 0,
            frameWidth, frameHeight,
            character.getX(), character.getY(),
            frameWidth, frameHeight
        );
    }
}
