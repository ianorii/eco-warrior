/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : GameHudRenderer.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Renderer HUD scoring ringkas, overlay Pause, dan overlay Game Over
             di dalam permainan menggunakan aset bingkai kayu, pita, ikon
             unit/domba, serta angka FontSet.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package view;

import model.GameConfig;
import model.UnitRole;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * Renderer HUD permainan pada sisi view.
 * Menggambar panel scoring di pojok kanan atas, dock spawn unit di tengah bawah,
 * pratinjau drag-and-drop unit pada tile, serta overlay jeda (Pause) dan Game Over
 * menggunakan gambar statis yang dipanggang (9-slice / 3-slice baking).
 */
public class GameHudRenderer {
    private static final String UI_BASE = "assets/image/UI Elements/UI Elements/"; // Direktori dasar aset UI

    // Dimensi ringkas HUD scoring dan tombol pause di pojok kanan atas
    public static final int HUD_MARGIN    = 10;
    public static final int PAUSE_BTN_SIZE = 44;
    public static final int HUD_GAP       = 8;
    public static final int HUD_Y         = 10;
    public static final int HUD_W         = 264;
    public static final int HUD_H         = 72;

    // Dimensi badge Wave di pojok kiri atas
    public static final int WAVE_HUD_X    = 10;
    public static final int WAVE_HUD_Y    = 10;
    public static final int WAVE_HUD_W    = 148;
    public static final int WAVE_HUD_H    = 46;

    // Dimensi dock spawn Warrior & Monk di tengah bawah
    public static final int DOCK_W             = 204;
    public static final int DOCK_H             = 124;
    public static final int DOCK_MARGIN_BOTTOM = 8;
    public static final int SPAWN_BTN_SIZE     = 76;
    public static final int SPAWN_BTN_GAP      = 14;

    // Dimensi kartu overlay Pause dan Game Over di tengah layar
    public static final int PAUSE_CARD_W    = 450;
    public static final int PAUSE_CARD_H    = 340;
    public static final int GAMEOVER_CARD_W = 480;
    public static final int GAMEOVER_CARD_H = 350;

    // Warna interior panel
    private static final Color PANEL_INNER_BG    = new Color(28, 38, 48, 224);
    private static final Color OVERLAY_INNER_BG  = new Color(30, 40, 50, 242);
    private static final Color INNER_BORDER      = new Color(18, 24, 32);
    private static final Color DIVIDER_GOLD      = new Color(242, 201, 76, 85);
    private static final Color LABEL_GOLD        = new Color(242, 201, 76);
    private static final Color LABEL_CREAM       = new Color(236, 241, 246);
    private static final Color ALERT_FIRE_BG     = new Color(180, 55, 45, 115);

    // Aset UI & FontSet
    private final BufferedImage numberFontSheet;
    private final BufferedImage letterFontSheet;
    private final BufferedImage woodTableSheet;
    private final BufferedImage bigRibbonsSheet;
    private final BufferedImage bigBarSheet;
    private final BufferedImage coinIcon;
    private final BufferedImage sheepSheet;
    private final BufferedImage fireSheet;
    private final BufferedImage blueWarriorSheet;
    private final BufferedImage blueMonkSheet;
    private final BufferedImage enemyTorchSheet;

    // Gambar ter-cache yang sudah dipanggang utuh
    private BufferedImage bakedHudFrame;
    private BufferedImage bakedWaveHudFrame;
    private BufferedImage bakedWaveRibbon;
    private BufferedImage bakedHudScoreBar;
    private BufferedImage bakedDockFrame;
    private BufferedImage bakedPauseFrame;
    private BufferedImage bakedBlueRibbon;
    private BufferedImage bakedPauseScoreBar;
    private BufferedImage bakedGameOverFrame;
    private BufferedImage bakedRedRibbon;
    private BufferedImage bakedGameOverScoreBar;

    /**
     * Constructor : memuat seluruh aset grafis HUD, ikon unit, dan FontSet,
     * lalu memanggang elemen bingkai statis agar rendering lebih efisien.
     */
    public GameHudRenderer() {
        numberFontSheet   = UiSpriteRenderer.loadImage(UI_BASE + "FontSet/Gemini_Generated_Image_m2kneam2kneam2kn.png");
        letterFontSheet   = UiSpriteRenderer.loadImage(UI_BASE + "FontSet/Gemini_Generated_Image_rhxcfjrhxcfjrhxc.png");
        woodTableSheet    = UiSpriteRenderer.loadImage(UI_BASE + "Wood Table/WoodTable.png");
        bigRibbonsSheet   = UiSpriteRenderer.loadImage(UI_BASE + "Ribbons/BigRibbons.png");
        bigBarSheet       = UiSpriteRenderer.loadImage(UI_BASE + "Bars/BigBar_Base.png");
        coinIcon          = UiSpriteRenderer.loadImage(UI_BASE + "Icons/Icon_03.png");

        sheepSheet        = UiSpriteRenderer.loadImage("assets/image/Terrain/Resources/Meat/Sheep/Sheep_Idle.png");
        fireSheet         = UiSpriteRenderer.loadImage("assets/image/Particle FX/Fire_02.png");
        blueWarriorSheet  = UiSpriteRenderer.loadImage(
            GameConfig.get("game.warriorIdle", "assets/image/Units/Blue Units/Warrior/Warrior_Idle.png")
        );
        blueMonkSheet     = UiSpriteRenderer.loadImage(
            GameConfig.get("game.monkIdle", "assets/image/Units/Blue Units/Monk/Idle.png")
        );
        enemyTorchSheet   = UiSpriteRenderer.loadImage(
            GameConfig.get("game.torch", "assets/image/Units/Enemy/Torch_Red.png")
        );

        bakeStaticElements();
    }

    /**
     * Memanggang bingkai 9-slice, bar 3-slice, dan pita dekoratif berukuran tetap
     * ke dalam cache {@link BufferedImage} agar tidak dihitung ulang setiap frame.
     */
    private void bakeStaticElements() {
        bakedHudFrame         = UiSpriteRenderer.buildNineSlice7x7Image(woodTableSheet, HUD_W, HUD_H, 0.25f);
        bakedWaveHudFrame     = UiSpriteRenderer.buildNineSlice7x7Image(woodTableSheet, WAVE_HUD_W, WAVE_HUD_H, 0.22f);
        bakedWaveRibbon       = UiSpriteRenderer.buildThreeSliceRibbonImage(bigRibbonsSheet, 1, 220, 44);
        bakedHudScoreBar      = UiSpriteRenderer.buildThreeSliceBarImage(bigBarSheet, 140, 24);
        bakedDockFrame        = UiSpriteRenderer.buildNineSlice7x7Image(woodTableSheet, DOCK_W, DOCK_H, 0.28f);
        bakedPauseFrame       = UiSpriteRenderer.buildNineSlice7x7Image(woodTableSheet, PAUSE_CARD_W, PAUSE_CARD_H, 0.44f);
        bakedBlueRibbon       = UiSpriteRenderer.buildThreeSliceRibbonImage(bigRibbonsSheet, 0, 310, 52);
        bakedPauseScoreBar    = UiSpriteRenderer.buildThreeSliceBarImage(bigBarSheet, 250, 42);
        bakedGameOverFrame    = UiSpriteRenderer.buildNineSlice7x7Image(woodTableSheet, GAMEOVER_CARD_W, GAMEOVER_CARD_H, 0.46f);
        bakedRedRibbon        = UiSpriteRenderer.buildThreeSliceRibbonImage(bigRibbonsSheet, 1, 356, 56);
        bakedGameOverScoreBar = UiSpriteRenderer.buildThreeSliceBarImage(bigBarSheet, 290, 48);
    }

    /**
     * Menggambar panel scoring HUD ringkas di pojok kanan atas (di sebelah kiri tombol Pause).
     *
     * @param g2d          objek grafis tujuan
     * @param panelW       lebar panel permainan
     * @param score        skor pemain saat ini
     * @param activeSheep  jumlah domba yang masih aktif
     * @param burningSheep jumlah domba yang sedang terbakar
     * @param playerUnits  jumlah unit milik pemain
     * @param enemyUnits   jumlah unit musuh yang aktif
     */
    public void drawHud(Graphics2D g2d, int panelW, int score, int activeSheep, int burningSheep,
                        int playerUnits, int enemyUnits) {
        Graphics2D hg = (Graphics2D) g2d.create();
        hg.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int hudX = Math.max(HUD_MARGIN, panelW - HUD_MARGIN - PAUSE_BTN_SIZE - HUD_GAP - HUD_W);

        if (bakedHudFrame != null) {
            hg.drawImage(bakedHudFrame, hudX, HUD_Y, null);
        }
        int inX = hudX + 8;
        int inY = HUD_Y + 8;
        int inW = HUD_W - 16;
        int inH = HUD_H - 21;
        hg.setColor(PANEL_INNER_BG);
        hg.fillRoundRect(inX, inY, inW, inH, 5, 5);
        hg.setColor(INNER_BORDER);
        hg.drawRoundRect(inX, inY, inW - 1, inH - 1, 5, 5);

        int topRowY = inY + 3;
        if (coinIcon != null) {
            hg.drawImage(coinIcon, inX + 7, topRowY + 4, 16, 16, null);
        }
        hg.setFont(new Font("Monospaced", Font.BOLD, 12));
        hg.setColor(new Color(14, 18, 24));
        hg.drawString("SKOR", inX + 28, topRowY + 16);
        hg.setColor(LABEL_GOLD);
        hg.drawString("SKOR", inX + 27, topRowY + 15);

        int barX = inX + inW - 146;
        int barY = topRowY;
        if (bakedHudScoreBar != null) {
            hg.drawImage(bakedHudScoreBar, barX, barY, null);
        }
        drawNumberRight(hg, String.valueOf(Math.max(0, score)), barX + 12, barY + 4, 116, 14);

        int divY = inY + 29;
        hg.setColor(DIVIDER_GOLD);
        hg.drawLine(inX + 6, divY, inX + inW - 6, divY);

        int colW = (inW - 12) / 4;
        int statY = divY + 2;

        drawStatCell(hg, inX + 6, statY, colW,
            sheepSheet, 20, 20, 43, 42,
            String.valueOf(activeSheep), false);

        drawStatCell(hg, inX + 6 + colW, statY, colW,
            fireSheet, 136, 14, 152, 28,
            String.valueOf(burningSheep), burningSheep > 0);

        drawStatCell(hg, inX + 6 + colW * 2, statY, colW,
            blueWarriorSheet, 31, 24, 70, 68,
            String.valueOf(playerUnits), false);

        drawStatCell(hg, inX + 6 + colW * 3, statY, colW,
            enemyTorchSheet, 53, 54, 127, 133,
            String.valueOf(enemyUnits), false);

        hg.dispose();
    }

    /**
     * Menggambar dock spawn unit Player (bingkai WoodTable + pip kapasitas unit)
     * di tengah bawah layar.
     *
     * @param g2d            objek grafis tujuan
     * @param panelW         lebar panel permainan
     * @param panelH         tinggi panel permainan
     * @param playerUnits    jumlah unit pemain aktif saat ini
     * @param playerMaxCount kapasitas maksimum unit pemain
     */
    public void drawSpawnDock(Graphics2D g2d, int panelW, int panelH, int playerUnits, int playerMaxCount) {
        if (panelW <= 0 || panelH <= 0) return;

        Graphics2D dg = (Graphics2D) g2d.create();
        int dockX = getDockX(panelW);
        int dockY = getDockY(panelH);

        if (bakedDockFrame != null) {
            dg.drawImage(bakedDockFrame, dockX, dockY, null);
        }

        int inX = dockX + 8;
        int inY = dockY + 8;
        int inW = DOCK_W - 16;
        int inH = DOCK_H - 22;
        dg.setColor(PANEL_INNER_BG);
        dg.fillRoundRect(inX, inY, inW, inH, 6, 6);
        dg.setColor(INNER_BORDER);
        dg.drawRoundRect(inX, inY, inW - 1, inH - 1, 6, 6);

        // Bar kapasitas unit (pip) di bagian atas dock: biru-emas saat tersedia, merah saat penuh
        int maxCount = Math.max(1, playerMaxCount);
        boolean full = playerUnits >= maxCount;
        int stripW = SPAWN_BTN_SIZE * 2 + SPAWN_BTN_GAP;
        int stripX = dockX + (DOCK_W - stripW) / 2;
        int pipGap = 3;
        int pipW = Math.max(6, (stripW - (maxCount - 1) * pipGap) / maxCount);
        int totalPipsW = maxCount * pipW + (maxCount - 1) * pipGap;
        int pipStartX = stripX + (stripW - totalPipsW) / 2;
        int pipY = inY + 5;
        int pipH = 7;

        Color activeFill = full ? new Color(224, 68, 62) : new Color(82, 186, 232);
        Color activeRim  = full ? new Color(255, 148, 142) : new Color(192, 236, 255);
        Color emptyFill  = new Color(20, 28, 36);
        Color emptyRim   = new Color(64, 80, 96);

        for (int i = 0; i < maxCount; i++) {
            int px = pipStartX + i * (pipW + pipGap);
            boolean filled = i < playerUnits;
            dg.setColor(filled ? activeFill : emptyFill);
            dg.fillRoundRect(px, pipY, pipW, pipH, 3, 3);
            dg.setColor(filled ? activeRim : emptyRim);
            dg.drawRoundRect(px, pipY, pipW - 1, pipH - 1, 3, 3);
        }

        dg.dispose();
    }

    /**
     * Menghitung koordinat X pojok kiri dock spawn agar terpusat horizontal.
     *
     * @param panelW lebar panel permainan
     * @return posisi X dock spawn
     */
    public int getDockX(int panelW) {
        return Math.max(0, (panelW - DOCK_W) / 2);
    }

    /**
     * Menghitung koordinat Y pojok atas dock spawn di bagian bawah layar.
     *
     * @param panelH tinggi panel permainan
     * @return posisi Y dock spawn
     */
    public int getDockY(int panelH) {
        return Math.max(0, panelH - DOCK_H - DOCK_MARGIN_BOTTOM);
    }

    /**
     * Menghitung koordinat X tombol spawn Warrior di dalam dock.
     *
     * @param panelW lebar panel permainan
     * @return posisi X tombol Warrior
     */
    public int getWarriorButtonX(int panelW) {
        return getDockX(panelW) + (DOCK_W - (SPAWN_BTN_SIZE * 2 + SPAWN_BTN_GAP)) / 2;
    }

    /**
     * Menghitung koordinat X tombol spawn Monk di sebelah kanan tombol Warrior.
     *
     * @param panelW lebar panel permainan
     * @return posisi X tombol Monk
     */
    public int getMonkButtonX(int panelW) {
        return getWarriorButtonX(panelW) + SPAWN_BTN_SIZE + SPAWN_BTN_GAP;
    }

    /**
     * Menghitung koordinat Y tombol spawn di dalam dock (di bawah bar pip kapasitas).
     *
     * @param panelH tinggi panel permainan
     * @return posisi Y tombol spawn
     */
    public int getSpawnButtonY(int panelH) {
        return getDockY(panelH) + 8 + 18;
    }

    /**
     * Memeriksa apakah titik koordinat layar berada di dalam area dock spawn.
     *
     * @param x      koordinat X kursor
     * @param y      koordinat Y kursor
     * @param panelW lebar panel permainan
     * @param panelH tinggi panel permainan
     * @return true jika titik berada di dalam batas dock spawn
     */
    public boolean isPointInsideSpawnDock(int x, int y, int panelW, int panelH) {
        int dockX = getDockX(panelW);
        int dockY = getDockY(panelH);
        return x >= dockX && x <= dockX + DOCK_W && y >= dockY && y <= dockY + DOCK_H;
    }

    /**
     * Memeriksa apakah titik koordinat layar berada di area panel HUD skor pojok kanan atas.
     */
    public boolean isPointInsideHud(int x, int y, int panelW) {
        int hudX = Math.max(HUD_MARGIN, panelW - HUD_MARGIN - PAUSE_BTN_SIZE - HUD_GAP - HUD_W);
        return x >= hudX && x <= hudX + HUD_W && y >= HUD_Y && y <= HUD_Y + HUD_H;
    }

    /**
     * Memeriksa apakah titik koordinat layar berada di area badge Wave pojok kiri atas.
     */
    public boolean isPointInsideWaveHud(int x, int y) {
        return x >= WAVE_HUD_X && x <= WAVE_HUD_X + WAVE_HUD_W
            && y >= WAVE_HUD_Y && y <= WAVE_HUD_Y + WAVE_HUD_H;
    }

    /**
     * Menggambar badge nomor Wave dan bar progres menuju wave berikutnya di pojok kiri atas.
     */
    public void drawWaveHud(Graphics2D g2d, int currentWave, float waveProgress) {
        Graphics2D wg = (Graphics2D) g2d.create();
        wg.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        if (bakedWaveHudFrame != null) {
            wg.drawImage(bakedWaveHudFrame, WAVE_HUD_X, WAVE_HUD_Y, null);
        }
        int inX = WAVE_HUD_X + 7;
        int inY = WAVE_HUD_Y + 6;
        int inW = WAVE_HUD_W - 14;
        int inH = WAVE_HUD_H - 16;

        wg.setColor(PANEL_INNER_BG);
        wg.fillRoundRect(inX, inY, inW, inH, 5, 5);
        wg.setColor(INNER_BORDER);
        wg.drawRoundRect(inX, inY, inW - 1, inH - 1, 5, 5);

        wg.setFont(new Font("Monospaced", Font.BOLD, 13));
        String label = "WAVE " + Math.max(1, currentWave);
        wg.setColor(new Color(14, 18, 24));
        wg.drawString(label, inX + 9, inY + 15);
        wg.setColor(LABEL_GOLD);
        wg.drawString(label, inX + 8, inY + 14);

        // Bar progres waktu menuju wave berikutnya
        int barX = inX + 8;
        int barY = inY + 20;
        int barW = inW - 16;
        int barH = 5;
        float clamped = Math.max(0f, Math.min(1f, waveProgress));
        wg.setColor(new Color(18, 24, 30));
        wg.fillRoundRect(barX, barY, barW, barH, 3, 3);
        wg.setColor(new Color(235, 96, 72));
        wg.fillRoundRect(barX, barY, Math.round(barW * clamped), barH, 3, 3);

        wg.dispose();
    }

    /**
     * Menggambar banner notifikasi singkat saat pergantian Wave terjadi.
     */
    public void drawWaveBanner(Graphics2D g2d, int panelW, int currentWave) {
        if (panelW <= 0) return;
        Graphics2D bg = (Graphics2D) g2d.create();
        bg.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int bannerW = 220;
        int bannerH = 44;
        int bx = (panelW - bannerW) / 2;
        int by = 16;

        if (bakedWaveRibbon != null) {
            bg.drawImage(bakedWaveRibbon, bx, by, null);
        } else {
            bg.setColor(new Color(176, 48, 44, 225));
            bg.fillRoundRect(bx, by, bannerW, bannerH, 10, 10);
        }

        String text = "WAVE " + Math.max(1, currentWave);
        bg.setFont(new Font("Monospaced", Font.BOLD, 19));
        FontMetrics fm = bg.getFontMetrics();
        int tx = bx + (bannerW - fm.stringWidth(text)) / 2;
        int ty = by + 27;
        bg.setColor(new Color(22, 16, 18));
        bg.drawString(text, tx + 2, ty + 2);
        bg.setColor(LABEL_CREAM);
        bg.drawString(text, tx, ty);

        bg.dispose();
    }

    /**
     * Menggambar preview drag-and-drop unit pada tile tujuan (sorotan hijau/merah + sprite transparan).
     *
     * @param g2d       objek grafis tujuan
     * @param role      peran unit yang sedang diseret (Warrior atau Monk)
     * @param tileCol   indeks kolom tile tujuan
     * @param tileRow   indeks baris tile tujuan
     * @param tileW     lebar satu tile dalam piksel
     * @param tileH     tinggi satu tile dalam piksel
     * @param validDrop true jika tile valid untuk penempatan unit, false jika terhalang/tidak valid
     */
    public void drawDragSpawnPreview(Graphics2D g2d, UnitRole role,
                                     int tileCol, int tileRow, int tileW, int tileH,
                                     boolean validDrop) {
        if (role == null || tileW <= 0 || tileH <= 0) return;

        int tileX = tileCol * tileW;
        int tileY = tileRow * tileH;

        Graphics2D dg = (Graphics2D) g2d.create();
        Color fill = validDrop ? new Color(64, 214, 108, 95) : new Color(224, 64, 64, 95);
        Color rim = validDrop ? new Color(148, 255, 174, 230) : new Color(255, 130, 130, 230);

        dg.setColor(fill);
        dg.fillRoundRect(tileX + 1, tileY + 1, tileW - 2, tileH - 2, 6, 6);
        dg.setColor(rim);
        dg.setStroke(new BasicStroke(2.0f));
        dg.drawRoundRect(tileX + 1, tileY + 1, tileW - 2, tileH - 2, 6, 6);

        BufferedImage sheet = (role == UnitRole.MONK) ? blueMonkSheet : blueWarriorSheet;
        int totalFrames = (role == UnitRole.MONK) ? 6 : 8;
        if (sheet != null && totalFrames > 0) {
            int frameW = sheet.getWidth() / totalFrames;
            int frameH = sheet.getHeight();
            int drawX = tileX + (tileW / 2) - 48;
            int drawY = tileY + (tileH / 2) - 63;

            Composite prevComp = dg.getComposite();
            dg.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, validDrop ? 0.78f : 0.42f));
            SpriteRenderer.drawFrame(dg, sheet, 0, 0, frameW, frameH, drawX, drawY, 96, 96, true);
            dg.setComposite(prevComp);
        }

        if (!validDrop) {
            dg.setColor(new Color(255, 160, 160, 220));
            dg.setStroke(new BasicStroke(2.0f));
            dg.drawLine(tileX + 8, tileY + 8, tileX + tileW - 8, tileY + tileH - 8);
            dg.drawLine(tileX + tileW - 8, tileY + 8, tileX + 8, tileY + tileH - 8);
        }

        // Bingkai sudut panel kursor (Cursor_04) tepat di tile yang sedang disorot
        UiSpriteRenderer.drawCornerBorder(
            dg,
            UiSpriteRenderer.getCursorBorderImage(),
            tileX - 3, tileY - 3, tileW + 6, tileH + 6,
            0.65f,
            1.0f
        );

        dg.dispose();
    }

    /**
     * Menggambar border panel kursor (Cursor_04) di tile peta yang sedang diarahkan oleh kursor.
     * Ketika mengarah ke target interaktif (domba terbakar / unit musuh), border sedikit diperbesar & lebih terang.
     */
    public void drawTileCursorBorder(Graphics2D g2d, int tileCol, int tileRow,
                                     int tileW, int tileH, boolean interactiveTarget) {
        if (tileCol < 0 || tileRow < 0 || tileW <= 0 || tileH <= 0) return;

        int pad = interactiveTarget ? 4 : 1;
        int bx = tileCol * tileW - pad;
        int by = tileRow * tileH - pad;
        int bw = tileW + pad * 2;
        int bh = tileH + pad * 2;

        UiSpriteRenderer.drawCornerBorder(
            g2d,
            UiSpriteRenderer.getCursorBorderImage(),
            bx, by, bw, bh,
            interactiveTarget ? 0.68f : 0.55f,
            interactiveTarget ? 1.0f : 0.65f
        );
    }

    /**
     * Mengembalikan sprite sheet FontSet angka yang dipakai HUD dan tombol spawn.
     *
     * @return sprite sheet angka FontSet
     */
    public BufferedImage getNumberFontSheet() {
        return numberFontSheet;
    }

    /**
     * Menggambar satu sel statistik (ikon sprite proporsional + angka FontSet).
     *
     * @param g2d            objek grafis tujuan
     * @param x              posisi X sel
     * @param y              posisi Y sel
     * @param w              lebar sel
     * @param iconSheet      sprite sheet ikon
     * @param sx1            koordinat X kiri area ikon sumber
     * @param sy1            koordinat Y atas area ikon sumber
     * @param sx2            koordinat X kanan area ikon sumber
     * @param sy2            koordinat Y bawah area ikon sumber
     * @param countText      teks angka statistik yang ditampilkan
     * @param alertHighlight true untuk memberi sorotan latar merah peringatan
     */
    private void drawStatCell(Graphics2D g2d, int x, int y, int w,
                              BufferedImage iconSheet, int sx1, int sy1, int sx2, int sy2,
                              String countText, boolean alertHighlight) {
        if (alertHighlight) {
            g2d.setColor(ALERT_FIRE_BG);
            g2d.fillRoundRect(x + 1, y, w - 2, 19, 5, 5);
        }

        int iconBox = 17;
        if (iconSheet != null) {
            int srcW = sx2 - sx1;
            int srcH = sy2 - sy1;
            float scale = Math.min((float) iconBox / srcW, (float) iconBox / srcH);
            int dw = Math.max(1, Math.round(srcW * scale));
            int dh = Math.max(1, Math.round(srcH * scale));
            int dx = x + 4 + (iconBox - dw) / 2;
            int dy = y + 1 + (iconBox - dh) / 2;
            g2d.drawImage(iconSheet, dx, dy, dx + dw, dy + dh, sx1, sy1, sx2, sy2, null);
        }

        int numX = x + iconBox + 7;
        int numY = y + 3;
        if (numberFontSheet != null) {
            UiSpriteRenderer.drawBitmapNumber(g2d, numberFontSheet, countText, numX, numY, 13, 1);
        } else {
            g2d.setFont(new Font("Monospaced", Font.BOLD, 13));
            g2d.setColor(LABEL_CREAM);
            g2d.drawString(countText, numX, y + 14);
        }
    }

    /**
     * Menggambar layar Pause di tengah arena permainan beserta skor saat ini.
     *
     * @param g2d          objek grafis tujuan
     * @param panelW       lebar panel permainan
     * @param panelH       tinggi panel permainan
     * @param currentScore skor pemain saat permainan dijeda
     */
    public void drawPauseOverlay(Graphics2D g2d, int panelW, int panelH, int currentScore, int masterVolume) {
        Graphics2D pg = (Graphics2D) g2d.create();
        pg.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        pg.setColor(new Color(8, 12, 18, 165));
        pg.fillRect(0, 0, panelW, panelH);

        int cx = (panelW - PAUSE_CARD_W) / 2;
        int cy = (panelH - PAUSE_CARD_H) / 2 - 6;

        if (bakedPauseFrame != null) {
            pg.drawImage(bakedPauseFrame, cx, cy, null);
        }
        int inX = cx + 14;
        int inY = cy + 14;
        int inW = PAUSE_CARD_W - 28;
        int inH = PAUSE_CARD_H - 36;
        pg.setColor(OVERLAY_INNER_BG);
        pg.fillRoundRect(inX, inY, inW, inH, 8, 8);
        pg.setColor(INNER_BORDER);
        pg.drawRoundRect(inX, inY, inW - 1, inH - 1, 8, 8);

        int ribbonX = (panelW - 310) / 2;
        int ribbonY = cy - 14;
        if (bakedBlueRibbon != null) {
            pg.drawImage(bakedBlueRibbon, ribbonX, ribbonY, null);
        }
        if (letterFontSheet != null) {
            UiSpriteRenderer.drawBitmapText(pg, letterFontSheet, "PAUSED", panelW / 2, ribbonY + 9, 26, 2);
        } else {
            pg.setFont(new Font("Monospaced", Font.BOLD, 22));
            pg.setColor(Color.WHITE);
            String title = "PAUSED";
            FontMetrics fm = pg.getFontMetrics();
            pg.drawString(title, (panelW - fm.stringWidth(title)) / 2, ribbonY + 32);
        }

        int barX = (panelW - 250) / 2;
        int barY = cy + 62;
        if (bakedPauseScoreBar != null) {
            pg.drawImage(bakedPauseScoreBar, barX, barY, null);
        }
        if (coinIcon != null) {
            pg.drawImage(coinIcon, barX + 16, barY + 9, 21, 21, null);
        }
        drawNumberCentered(pg, String.valueOf(Math.max(0, currentScore)), barX + 44, barY + 8, 186, 21);

        // Label Volume & BGM untuk kontrol slider & toggle di GamePanel
        pg.setFont(new Font("Monospaced", Font.BOLD, 14));
        pg.setColor(LABEL_CREAM);
        pg.drawString("VOLUME (" + masterVolume + "%)", cx + 36, cy + 150);
        pg.drawString("BACKSOUND (BGM)", cx + 36, cy + 198);

        pg.dispose();
    }

    /**
     * Menggambar layar Game Over beserta pita merah, alasan kekalahan, skor akhir,
     * serta rincian Fire, Destroyer, dan Achievement.
     */
    public void drawGameOverOverlay(Graphics2D g2d, int panelW, int panelH, int finalScore,
                                    String reason, int fireCount, int destroyerCount, int achievement) {
        Graphics2D og = (Graphics2D) g2d.create();
        og.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // Latar gelap transparan menutupi arena
        og.setColor(new Color(8, 12, 18, 175));
        og.fillRect(0, 0, panelW, panelH);

        int cx = (panelW - GAMEOVER_CARD_W) / 2;
        int cy = (panelH - GAMEOVER_CARD_H) / 2 - 6;

        if (bakedGameOverFrame != null) {
            og.drawImage(bakedGameOverFrame, cx, cy, null);
        }
        int inX = cx + 15;
        int inY = cy + 15;
        int inW = GAMEOVER_CARD_W - 30;
        int inH = GAMEOVER_CARD_H - 38;
        og.setColor(OVERLAY_INNER_BG);
        og.fillRoundRect(inX, inY, inW, inH, 8, 8);
        og.setColor(INNER_BORDER);
        og.drawRoundRect(inX, inY, inW - 1, inH - 1, 8, 8);

        int ribbonX = (panelW - 356) / 2;
        int ribbonY = cy - 16;
        if (bakedRedRibbon != null) {
            og.drawImage(bakedRedRibbon, ribbonX, ribbonY, null);
        }
        if (letterFontSheet != null) {
            UiSpriteRenderer.drawBitmapText(og, letterFontSheet, "GAME OVER", panelW / 2, ribbonY + 9, 28, 2);
        } else {
            og.setFont(new Font("Monospaced", Font.BOLD, 24));
            og.setColor(Color.WHITE);
            String title = "GAME OVER";
            FontMetrics fm = og.getFontMetrics();
            og.drawString(title, (panelW - fm.stringWidth(title)) / 2, ribbonY + 34);
        }

        og.setFont(new Font("Monospaced", Font.BOLD, 13));
        og.setColor(LABEL_GOLD);
        String scoreTitle = "SKOR AKHIR";
        FontMetrics stFm = og.getFontMetrics();
        og.drawString(scoreTitle, (panelW - stFm.stringWidth(scoreTitle)) / 2, cy + 76);

        int barX = (panelW - 290) / 2;
        int barY = cy + 86;
        if (bakedGameOverScoreBar != null) {
            og.drawImage(bakedGameOverScoreBar, barX, barY, null);
        }
        if (coinIcon != null) {
            og.drawImage(coinIcon, barX + 18, barY + 10, 24, 24, null);
        }
        drawNumberCentered(og, String.valueOf(Math.max(0, finalScore)), barX + 52, barY + 9, 212, 24);

        // Rincian Fire, Destroyer, dan Achievement
        og.setFont(new Font("Monospaced", Font.BOLD, 14));
        og.setColor(LABEL_CREAM);
        String statsLine = String.format("FIRE: %d   |   DESTROYER: %d", fireCount, destroyerCount);
        FontMetrics statsFm = og.getFontMetrics();
        og.drawString(statsLine, (panelW - statsFm.stringWidth(statsLine)) / 2, cy + 182);

        og.setColor(LABEL_GOLD);
        String achLine = "ACHIEVEMENT: +" + achievement;
        FontMetrics achFm = og.getFontMetrics();
        og.drawString(achLine, (panelW - achFm.stringWidth(achLine)) / 2, cy + 208);

        og.dispose();
    }

    /**
     * Menggambar rangkaian angka FontSet secara rata kanan di dalam kotak acuan.
     *
     * @param g2d         objek grafis tujuan
     * @param text        teks angka yang akan digambar
     * @param boxX        posisi X kiri kotak acuan
     * @param boxY        posisi Y atas kotak acuan
     * @param boxW        lebar kotak acuan
     * @param digitHeight tinggi angka dalam piksel
     */
    private void drawNumberRight(Graphics2D g2d, String text, int boxX, int boxY,
                                 int boxW, int digitHeight) {
        if (numberFontSheet != null) {
            int numW = UiSpriteRenderer.measureBitmapNumberWidth(text, digitHeight, 1);
            int drawX = boxX + Math.max(0, boxW - numW);
            UiSpriteRenderer.drawBitmapNumber(g2d, numberFontSheet, text, drawX, boxY, digitHeight, 1);
        } else {
            g2d.setFont(new Font("Monospaced", Font.BOLD, digitHeight));
            g2d.setColor(LABEL_GOLD);
            FontMetrics fm = g2d.getFontMetrics();
            g2d.drawString(text, boxX + boxW - fm.stringWidth(text), boxY + fm.getAscent());
        }
    }

    /**
     * Menggambar rangkaian angka FontSet secara rata tengah di dalam kotak acuan.
     *
     * @param g2d         objek grafis tujuan
     * @param text        teks angka yang akan digambar
     * @param boxX        posisi X kiri kotak acuan
     * @param boxY        posisi Y atas kotak acuan
     * @param boxW        lebar kotak acuan
     * @param digitHeight tinggi angka dalam piksel
     */
    private void drawNumberCentered(Graphics2D g2d, String text, int boxX, int boxY,
                                    int boxW, int digitHeight) {
        if (numberFontSheet != null) {
            int numW = UiSpriteRenderer.measureBitmapNumberWidth(text, digitHeight, 2);
            int drawX = boxX + Math.max(0, (boxW - numW) / 2);
            UiSpriteRenderer.drawBitmapNumber(g2d, numberFontSheet, text, drawX, boxY, digitHeight, 2);
        } else {
            g2d.setFont(new Font("Monospaced", Font.BOLD, digitHeight));
            g2d.setColor(LABEL_GOLD);
            FontMetrics fm = g2d.getFontMetrics();
            g2d.drawString(text, boxX + (boxW - fm.stringWidth(text)) / 2, boxY + fm.getAscent());
        }
    }
}
