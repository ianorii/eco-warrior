/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : MenuBackdropRenderer.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Renderer latar pemandangan khusus halaman menu menggunakan aset
             langit, awan bergerak, laut, tebing, bangunan, pohon, dan unit
             tanpa menampilkan peta permainan (map.tmj).
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package view;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * Renderer latar pemandangan khusus halaman menu utama.
 * Menggambar langit senja, awan bergerak, laut berkilau, tebing pesisir kiri-kanan,
 * bangunan, pepohonan, domba, dan prajurit secara dekoratif tanpa memuat peta permainan.
 */
public class MenuBackdropRenderer {
    // Dimensi kanvas referensi latar menu
    private static final int BASE_WIDTH  = 1024;
    private static final int BASE_HEIGHT = 768;
    private static final int HORIZON_Y   = 340;
    private static final int TILE_SIZE   = 32;

    // Aset pemandangan menu
    private final BufferedImage terrainTilemap;
    private final BufferedImage waterFoamSheet;
    private final BufferedImage waterRock1Sheet;
    private final BufferedImage waterRock2Sheet;
    private final BufferedImage cloud1Img;
    private final BufferedImage cloud2Img;
    private final BufferedImage cloud3Img;
    private final BufferedImage castleImg;
    private final BufferedImage towerImg;
    private final BufferedImage houseImg;
    private final BufferedImage tree1Sheet;
    private final BufferedImage tree3Sheet;
    private final BufferedImage bush1Sheet;
    private final BufferedImage rock1Img;
    private final BufferedImage sheepIdleSheet;
    private final BufferedImage warriorIdleSheet;

    // Counter tick animasi latar menu
    private int animTick = 0;

    // Posisi horizontal awan yang bergerak perlahan
    private float cloud1X = 60f;
    private float cloud2X = 460f;
    private float cloud3X = 810f;

    /**
     * Constructor : memuat seluruh aset pemandangan dekoratif menu.
     */
    public MenuBackdropRenderer() {
        String terrain = "assets/image/Terrain/";
        String buildings = "assets/image/Buildings/Blue Buildings/";

        terrainTilemap   = UiSpriteRenderer.loadImage(terrain + "Tileset/Tilemap_color1.png");
        waterFoamSheet   = UiSpriteRenderer.loadImage(terrain + "Tileset/Water Foam.png");
        waterRock1Sheet  = UiSpriteRenderer.loadImage(terrain + "Decorations/Rocks in the Water/Water Rocks_01.png");
        waterRock2Sheet  = UiSpriteRenderer.loadImage(terrain + "Decorations/Rocks in the Water/Water Rocks_02.png");
        cloud1Img        = UiSpriteRenderer.loadImage(terrain + "Decorations/Clouds/Clouds_01.png");
        cloud2Img        = UiSpriteRenderer.loadImage(terrain + "Decorations/Clouds/Clouds_02.png");
        cloud3Img        = UiSpriteRenderer.loadImage(terrain + "Decorations/Clouds/Clouds_03.png");
        tree1Sheet       = UiSpriteRenderer.loadImage(terrain + "Resources/Wood/Trees/Tree1.png");
        tree3Sheet       = UiSpriteRenderer.loadImage(terrain + "Resources/Wood/Trees/Tree3.png");
        bush1Sheet       = UiSpriteRenderer.loadImage(terrain + "Decorations/Bushes/Bushe1.png");
        rock1Img         = UiSpriteRenderer.loadImage(terrain + "Decorations/Rocks/Rock1.png");
        sheepIdleSheet   = UiSpriteRenderer.loadImage(terrain + "Resources/Meat/Sheep/Sheep_Idle.png");

        castleImg        = UiSpriteRenderer.loadImage(buildings + "Castle.png");
        towerImg         = UiSpriteRenderer.loadImage(buildings + "Tower.png");
        houseImg         = UiSpriteRenderer.loadImage(buildings + "House1.png");
        warriorIdleSheet = UiSpriteRenderer.loadImage("assets/image/Units/Blue Units/Warrior/Warrior_Idle.png");
    }

    /**
     * Memajukan satu siklus animasi latar menu (awan, ombak, pohon, dan unit).
     */
    public void updateAnimation() {
        animTick++;
        cloud1X = advanceCloud(cloud1X, 0.7f, 288);
        cloud2X = advanceCloud(cloud2X, 0.45f, 288);
        cloud3X = advanceCloud(cloud3X, 0.9f, 288);
    }

    /**
     * Menggeser posisi awan secara horizontal dan mengembalikannya ke sisi kiri saat melewati layar.
     *
     * @param x     posisi X awan saat ini
     * @param speed kecepatan gerak horizontal per tick
     * @param width lebar sprite awan untuk batas wrap-around
     * @return posisi X awan terbaru
     */
    private float advanceCloud(float x, float speed, int width) {
        x += speed;
        if (x > BASE_WIDTH + 40) {
            x = -width - 40;
        }
        return x;
    }

    /**
     * Menggambar seluruh latar pemandangan menu agar pas dengan ukuran panel.
     *
     * @param g2d    objek grafis tujuan
     * @param width  lebar panel tujuan
     * @param height tinggi panel tujuan
     */
    public void draw(Graphics2D g2d, int width, int height) {
        if (width <= 0 || height <= 0) return;

        Graphics2D sg = (Graphics2D) g2d.create();
        if (width != BASE_WIDTH || height != BASE_HEIGHT) {
            sg.scale((double) width / BASE_WIDTH, (double) height / BASE_HEIGHT);
        }

        // 1. Langit senja dan garis cakrawala laut
        drawSkyAndOcean(sg);

        // 2. Awan bergerak di langit bagian atas
        drawClouds(sg);

        // 3. Ombak batu laut di perairan tengah
        drawWaterRocks(sg);

        // 4. Tebing pesisir kiri & kanan beserta bangunan, pohon, dan unit penjaga
        drawLeftCliffOutpost(sg);
        drawRightCliffOutpost(sg);

        // 5. Lapisan gelap halus agar elemen menu di tengah selalu kontras dan terbaca
        drawAtmosphericVignette(sg);

        sg.dispose();
    }

    /**
     * Menggambar gradasi langit senja, kabut cakrawala, permukaan laut, serta kilau ombak.
     *
     * @param g2d objek grafis yang sudah diskalakan ke kanvas referensi
     */
    private void drawSkyAndOcean(Graphics2D g2d) {
        // Gradasi langit dari biru tua ke horizon toska hangat
        GradientPaint skyGrad = new GradientPaint(
            0, 0, new Color(18, 34, 48),
            0, HORIZON_Y, new Color(46, 98, 114)
        );
        g2d.setPaint(skyGrad);
        g2d.fillRect(0, 0, BASE_WIDTH, HORIZON_Y);

        // Garis kabut lembut di cakrawala
        GradientPaint horizonGlow = new GradientPaint(
            0, HORIZON_Y - 50, new Color(96, 165, 168, 0),
            0, HORIZON_Y, new Color(120, 190, 186, 85)
        );
        g2d.setPaint(horizonGlow);
        g2d.fillRect(0, HORIZON_Y - 50, BASE_WIDTH, 50);

        // Laut tenang dari garis cakrawala ke bawah layar
        GradientPaint oceanGrad = new GradientPaint(
            0, HORIZON_Y, new Color(40, 108, 118),
            0, BASE_HEIGHT, new Color(20, 56, 70)
        );
        g2d.setPaint(oceanGrad);
        g2d.fillRect(0, HORIZON_Y, BASE_WIDTH, BASE_HEIGHT - HORIZON_Y);

        // Garis kilau ombak horizontal tipis di permukaan laut
        g2d.setColor(new Color(145, 215, 212, 32));
        for (int i = 0; i < 6; i++) {
            int wy = HORIZON_Y + 26 + i * 54;
            int wx = ((i * 190) + animTick * (i % 2 == 0 ? 1 : -1)) % BASE_WIDTH;
            if (wx < 0) wx += BASE_WIDTH;
            g2d.fillRoundRect(wx, wy, 110, 3, 3, 3);
            g2d.fillRoundRect((wx + 520) % BASE_WIDTH, wy + 18, 75, 2, 2, 2);
        }
    }

    /**
     * Menggambar tiga lapisan awan semi-transparan di langit bagian atas.
     *
     * @param g2d objek grafis tujuan
     */
    private void drawClouds(Graphics2D g2d) {
        Composite oldComp = g2d.getComposite();
        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.55f));
        if (cloud1Img != null) g2d.drawImage(cloud1Img, Math.round(cloud1X), 26, null);
        if (cloud2Img != null) g2d.drawImage(cloud2Img, Math.round(cloud2X), 118, null);
        if (cloud3Img != null) g2d.drawImage(cloud3Img, Math.round(cloud3X), 52, null);
        g2d.setComposite(oldComp);
    }

    /**
     * Menggambar animasi batu karang berombak di perairan tengah.
     *
     * @param g2d objek grafis tujuan
     */
    private void drawWaterRocks(Graphics2D g2d) {
        int f1 = animTick % 16;
        int f2 = (animTick + 7) % 16;
        drawHorizontalFrame(g2d, waterRock1Sheet, f1, 16, 280, 410, 40, 40);
        drawHorizontalFrame(g2d, waterRock2Sheet, f2, 16, 690, 440, 40, 40);
    }

    /**
     * Menggambar tebing hijau di sisi kiri layar (Kastil Biru, pohon, dan Warrior).
     *
     * @param g2d objek grafis tujuan
     */
    private void drawLeftCliffOutpost(Graphics2D g2d) {
        // Busa ombak digambar tepat di garis dasar tebing sebelum lapisan tebing menimpanya
        int foamFrame = animTick % 16;
        for (int col = 0; col <= 6; col++) {
            drawHorizontalFrame(g2d, waterFoamSheet, (foamFrame + col * 2) % 16, 16,
                col * TILE_SIZE - 32, 544, 96, 96);
        }

        // Tebing rumput mulus (3 baris rumput + 1 baris dinding batu)
        drawCliffPlatform(g2d, 0, 480, 7, 3);

        // Bangunan Castle + pohon + semak + prajurit penjaga di area luar tabel
        if (castleImg != null) {
            g2d.drawImage(castleImg, 10, 412, null);
        }
        drawHorizontalFrame(g2d, tree1Sheet, animTick % 8, 8, -24, 496, 96, 128);
        drawHorizontalFrame(g2d, bush1Sheet, (animTick + 1) % 8, 8, 20, 548, 64, 64);
        drawHorizontalFrame(g2d, warriorIdleSheet, animTick % 8, 8, 66, 500, 96, 96);
    }

    /**
     * Menggambar tebing hijau di sisi kanan layar (Tower, House, pohon, dan Sheep).
     *
     * @param g2d objek grafis tujuan
     */
    private void drawRightCliffOutpost(Graphics2D g2d) {
        int foamFrame = (animTick + 5) % 16;
        for (int col = 25; col <= 31; col++) {
            drawHorizontalFrame(g2d, waterFoamSheet, (foamFrame + col * 2) % 16, 16,
                col * TILE_SIZE - 32, 544, 96, 96);
        }

        // Tebing rumput dan batu sisi kanan
        drawCliffPlatform(g2d, 800, 480, 7, 3);

        if (towerImg != null) {
            g2d.drawImage(towerImg, 944, 398, null);
        }
        if (houseImg != null) {
            g2d.drawImage(houseImg, 880, 452, null);
        }
        drawHorizontalFrame(g2d, tree3Sheet, (animTick + 2) % 8, 8, 932, 506, 96, 96);
        drawHorizontalFrame(g2d, bush1Sheet, (animTick + 4) % 8, 8, 922, 558, 64, 64);
        if (rock1Img != null) {
            g2d.drawImage(rock1Img, 842, 560, null);
        }
        drawHorizontalFrame(g2d, sheepIdleSheet, animTick % 6, 6, 886, 526, 64, 64);
    }

    /**
     * Menyusun potongan tile tebing (rumput atas + dinding batu) dari Tilemap_color1.png.
     *
     * @param g2d       objek grafis tujuan
     * @param startX    posisi X awal platform tebing
     * @param startY    posisi Y awal platform tebing
     * @param cols      jumlah kolom tile horizontal
     * @param grassRows jumlah baris tile rumput di atas tebing batu
     */
    private void drawCliffPlatform(Graphics2D g2d, int startX, int startY, int cols, int grassRows) {
        if (terrainTilemap == null) return;

        Object oldHint = g2d.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        // Lapisan rumput atas, tengah, dan tepi jurang (baris tileset 0, 1, 2)
        for (int r = 0; r < grassRows; r++) {
            int tileRow = (r == 0) ? 0 : (r == grassRows - 1 ? 2 : 1);
            for (int c = 0; c < cols; c++) {
                int tileCol = (c == 0) ? 5 : (c == cols - 1 ? 7 : 6);
                drawTerrainTile(g2d, tileCol, tileRow, startX + c * TILE_SIZE, startY + r * TILE_SIZE);
            }
        }

        // Dinding tebing batu tepat di bawah tepi rumput (baris tileset 4)
        for (int c = 0; c < cols; c++) {
            int tileCol = (c == 0) ? 5 : (c == cols - 1 ? 7 : 6);
            drawTerrainTile(g2d, tileCol, 4, startX + c * TILE_SIZE, startY + grassRows * TILE_SIZE);
        }

        if (oldHint != null) {
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldHint);
        }
    }

    /**
     * Menggambar satu tile medan dari sprite sheet {@code Tilemap_color1.png}.
     *
     * @param g2d     objek grafis tujuan
     * @param tileCol indeks kolom tile pada tileset
     * @param tileRow indeks baris tile pada tileset
     * @param destX   posisi X tujuan pada kanvas
     * @param destY   posisi Y tujuan pada kanvas
     */
    private void drawTerrainTile(Graphics2D g2d, int tileCol, int tileRow, int destX, int destY) {
        int sx = tileCol * TILE_SIZE;
        int sy = tileRow * TILE_SIZE;
        g2d.drawImage(
            terrainTilemap,
            destX, destY, destX + TILE_SIZE, destY + TILE_SIZE,
            sx, sy, sx + TILE_SIZE, sy + TILE_SIZE,
            null
        );
    }

    /**
     * Menggambar satu frame dari sprite sheet berjajar horizontal secara berulang.
     *
     * @param g2d         objek grafis tujuan
     * @param sheet       sprite sheet horizontal
     * @param frameIdx    indeks frame saat ini
     * @param totalFrames jumlah seluruh frame pada sprite sheet
     * @param destX       posisi X tujuan
     * @param destY       posisi Y tujuan
     * @param destW       lebar gambar tujuan
     * @param destH       tinggi gambar tujuan
     */
    private void drawHorizontalFrame(Graphics2D g2d, BufferedImage sheet, int frameIdx, int totalFrames,
                                     int destX, int destY, int destW, int destH) {
        if (sheet == null || totalFrames <= 0) return;
        int fw = sheet.getWidth() / totalFrames;
        int fh = sheet.getHeight();
        int sx = (frameIdx % totalFrames) * fw;
        g2d.drawImage(sheet, destX, destY, destX + destW, destY + destH, sx, 0, sx + fw, fh, null);
    }

    /**
     * Menggambar lapisan vignette gelap dan gradasi atas-bawah agar kontras elemen UI terjaga.
     *
     * @param g2d objek grafis tujuan
     */
    private void drawAtmosphericVignette(Graphics2D g2d) {
        g2d.setColor(new Color(10, 16, 24, 95));
        g2d.fillRect(0, 0, BASE_WIDTH, BASE_HEIGHT);

        GradientPaint topShade = new GradientPaint(
            0, 0, new Color(8, 12, 18, 115),
            0, 220, new Color(8, 12, 18, 0)
        );
        g2d.setPaint(topShade);
        g2d.fillRect(0, 0, BASE_WIDTH, 220);

        GradientPaint bottomShade = new GradientPaint(
            0, BASE_HEIGHT - 220, new Color(8, 12, 18, 0),
            0, BASE_HEIGHT, new Color(8, 12, 18, 145)
        );
        g2d.setPaint(bottomShade);
        g2d.fillRect(0, BASE_HEIGHT - 220, BASE_WIDTH, 220);
    }
}
