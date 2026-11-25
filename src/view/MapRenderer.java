/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : MapRenderer.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Renderer peta di sisi view. Memuat gambar tileset/sprite sheet
             dari path yang disediakan model TiledMap, lalu menggambar layer,
             sprite pohon, busa air, serta karakter ke Graphics2D.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package view;

import model.Character;
import model.TiledMap;
import model.TiledMap.Layer;
import model.TiledMap.Tileset;
import model.Tree;
import model.WaterFoam;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class MapRenderer {
    // Tileset pohon yang sprite sheet-nya perlu di-cache per tipe
    private static final Set<String> TREE_TYPES = Set.of("Tree1", "Tree2", "Tree3", "Tree4");

    private final TiledMap map;

    // Cache gambar berdasarkan path agar tileset dan sprite karakter tidak dimuat berulang
    private final Map<String, BufferedImage> imageCache = new HashMap<>();
    private final Map<String, BufferedImage> treeImages = new HashMap<>();
    private BufferedImage waterFoamImage;

    /**
     * Constructor : menyimpan referensi model dan memuat seluruh gambar yang dibutuhkan.
     *
     * @param map model peta yang akan dirender
     */
    public MapRenderer(TiledMap map) {
        this.map = map;
        loadImages();
    }

    // Getter model yang dirender
    public TiledMap getMap() {
        return map;
    }

    /**
     * Memuat seluruh gambar tileset, sprite sheet pohon, busa air, dan karakter.
     */
    private void loadImages() {
        if (map == null) return;

        for (Tileset ts : map.getTilesets()) {
            BufferedImage img = loadImage(ts.imagePath);
            if (img != null && ts.name != null && TREE_TYPES.contains(ts.name)) {
                treeImages.put(ts.name, img);
            }
        }

        waterFoamImage = loadImage(map.getWaterFoamImagePath());
    }

    /**
     * Memuat satu gambar dari file, memakai cache jika path sudah pernah dimuat.
     */
    private BufferedImage loadImage(String path) {
        if (path == null || path.isBlank()) return null;

        if (imageCache.containsKey(path)) {
            return imageCache.get(path);
        }

        try {
            BufferedImage img = ImageIO.read(new File(path));
            if (img == null) {
                System.err.println("Gambar tidak ditemukan/tidak valid: " + path);
            } else {
                imageCache.put(path, img);
            }
            return img;
        } catch (Exception e) {
            System.err.println("Gagal memuat gambar '" + path + "' : " + e.getMessage());
            return null;
        }
    }

    /**
     * Menggambar seluruh peta ke canvas tanpa karakter.
     *
     * @param g2d objek grafis tujuan
     */
    public void draw(Graphics2D g2d) {
        draw(g2d, null);
    }

    /**
     * Menggambar seluruh peta beserta karakter ke canvas:
     * 1. Air dasar (layer pertama)
     * 2. Efek busa air
     * 3. Layer daratan, tangga, bangunan
     * 4. Sprite pohon dan karakter dengan depth sorting (z-ordering berdasarkan posisi Y)
     *
     * @param g2d       objek grafis tujuan
     * @param character state karakter yang akan digambar (boleh null)
     */
    public void draw(Graphics2D g2d, Character character) {
        draw(g2d, character, null);
    }

    /**
     * Menggambar seluruh peta beserta karakter pemain dan daftar NPC ke canvas:
     * 1. Air dasar (layer pertama)
     * 2. Efek busa air
     * 3. Layer daratan, tangga, bangunan
     * 4. Sprite pohon, pemain, dan NPC dengan depth sorting (z-ordering berdasarkan posisi Y)
     *
     * @param g2d       objek grafis tujuan
     * @param character state karakter pemain yang akan digambar (boleh null)
     * @param npcs      daftar NPC yang akan digambar (boleh null atau kosong)
     */
    public void draw(Graphics2D g2d, Character character, List<Character> npcs) {
        if (map == null) return;

        List<Layer> layers = map.getLayers();

        // 1. Gambar layer dasar air (abaikan jika layer tersebut adalah layer navigasi/walkable/connect)
        if (!layers.isEmpty()) {
            Layer baseLayer = layers.get(0);
            if (!isNavOrCollisionLayer(baseLayer.name)) {
                drawTileLayer(g2d, baseLayer);
            }
        }

        // 2. Gambar efek sprite busa air
        for (WaterFoam foam : map.getWaterFoamSprites()) {
            SpriteRenderer.drawWaterFoam(g2d, foam, waterFoamImage);
        }

        // 3. Gambar layer daratan, tangga, dan bangunan
        for (int i = 1; i < layers.size(); i++) {
            Layer layer = layers.get(i);
            String name = layer.name != null ? layer.name : "";

            // Layer "water foam" sudah digambar sebagai sprite animasi
            if (name.trim().equalsIgnoreCase("water foam")) {
                continue;
            }

            // Layer navigasi ("walkable1/2/3", "connect", dll) hanya untuk logika pergerakan, tidak digambar
            if (isNavOrCollisionLayer(name)) {
                continue;
            }

            // Layer pohon ditangani khusus
            if (name.equals("Tree") || name.equals("Tile Layer 10") || name.equals("Tile Layer 11")) {
                // Pada layer "Tree", tetap gambar tile selain pohon (misalnya House3)
                if (name.equals("Tree")) {
                    drawNonTreeTiles(g2d, layer);
                }
                continue;
            }

            // Gambar layer standar (daratan, tangga, bangunan)
            drawTileLayer(g2d, layer);
        }

        // 4. Gambar seluruh sprite pohon, karakter pemain, dan NPC secara terurut kedalamannya (z-order)
        List<Character> renderChars = new ArrayList<>();
        if (character != null) renderChars.add(character);
        if (npcs != null) {
            for (Character npc : npcs) {
                if (npc != null) renderChars.add(npc);
            }
        }
        renderChars.sort(Comparator.comparingInt(Character::getY));

        int nextCharIdx = 0;
        for (Tree tree : map.getTreeSprites()) {
            int treeBottomY = tree.getY() + tree.getHeight();
            // Gambar karakter yang posisinya berada di belakang pohon saat ini
            while (nextCharIdx < renderChars.size() && renderChars.get(nextCharIdx).getY() + 64 <= treeBottomY) {
                drawCharacter(g2d, renderChars.get(nextCharIdx++));
            }
            SpriteRenderer.drawTree(g2d, tree, treeImages.get(tree.getTreeType()));
        }

        // Gambar sisa karakter yang berada di depan seluruh pohon
        while (nextCharIdx < renderChars.size()) {
            drawCharacter(g2d, renderChars.get(nextCharIdx++));
        }
    }

    /**
     * Memuat dan meng-cache seluruh sprite sheet yang terdaftar pada objek karakter tertentu.
     *
     * @param character model karakter (Warrior, Archer, Monk, dll.)
     */
    public void preloadCharacterImages(Character character) {
        if (character == null) return;

        for (Character.Action action : character.getActions().values()) {
            if (action.getSpriteSheet() == null && action.getSpritePath() != null) {
                BufferedImage img = loadImage(action.getSpritePath());
                if (img != null) {
                    action.setSpriteSheet(img);
                }
            }
        }
    }

    /**
     * Menggambar karakter secara generik menggunakan CharacterRenderer.
     *
     * @param g2d       objek grafis tujuan
     * @param character state karakter yang akan digambar
     */
    public void drawCharacter(Graphics2D g2d, Character character) {
        if (character == null) return;

        BufferedImage sheet = character.getActiveSpriteSheet();
        if (sheet == null) {
            preloadCharacterImages(character);
            sheet = character.getActiveSpriteSheet();
        }
        if (sheet == null) {
            Character.Action idleAction = character.getAction("IDLE");
            if (idleAction != null) {
                sheet = idleAction.getSpriteSheet();
            }
        }
        CharacterRenderer.draw(g2d, character, sheet);
    }

    /**
     * Mengambil sprite sheet milik suatu karakter untuk aksi tertentu (memuat jika belum di-cache).
     *
     * @param character  objek karakter
     * @param actionName nama aksi karakter
     * @return BufferedImage sprite sheet, atau null jika tidak tersedia
     */
    public BufferedImage getCharacterImage(Character character, String actionName) {
        if (character == null || actionName == null) return null;
        Character.Action action = character.getAction(actionName);
        if (action == null) return null;
        if (action.getSpriteSheet() == null && action.getSpritePath() != null) {
            action.setSpriteSheet(loadImage(action.getSpritePath()));
        }
        return action.getSpriteSheet();
    }

    /**
     * Menggambar satu layer tile biasa.
     */
    private void drawTileLayer(Graphics2D g2d, Layer layer) {
        int[] data = layer.data;
        for (int row = 0; row < map.getMapHeight(); row++) {
            for (int col = 0; col < map.getMapWidth(); col++) {
                int gid = data[row * map.getMapWidth() + col] & 0x1FFFFFFF;
                if (gid == 0) continue;

                Tileset ts = findTileset(gid);
                BufferedImage img = getTilesetImage(ts);
                if (img == null) continue;

                drawTile(g2d, img, ts, gid, col, row);
            }
        }
    }

    /**
     * Menggambar tile pada layer pohon yang bukan merupakan pohon (misalnya House3).
     */
    private void drawNonTreeTiles(Graphics2D g2d, Layer layer) {
        int[] data = layer.data;
        for (int row = 0; row < map.getMapHeight(); row++) {
            for (int col = 0; col < map.getMapWidth(); col++) {
                int gid = data[row * map.getMapWidth() + col] & 0x1FFFFFFF;
                if (gid == 0) continue;

                // GID pohon dimulai dari 310 (Tree1); abaikan jika merupakan tile pohon
                if (gid >= 310) continue;

                Tileset ts = findTileset(gid);
                BufferedImage img = getTilesetImage(ts);
                if (img == null) continue;

                drawTile(g2d, img, ts, gid, col, row);
            }
        }
    }

    /**
     * Menggambar potongan tileset ke posisi tile pada layar.
     */
    private void drawTile(Graphics2D g2d, BufferedImage img, Tileset ts, int gid, int col, int row) {
        int localId = gid - ts.firstGid;
        int srcX = (localId % ts.columns) * map.getTileWidth();
        int srcY = (localId / ts.columns) * map.getTileHeight();

        int destX = col * map.getTileWidth();
        int destY = row * map.getTileHeight();

        g2d.drawImage(
            img,
            destX, destY, destX + map.getTileWidth(), destY + map.getTileHeight(),
            srcX, srcY, srcX + map.getTileWidth(), srcY + map.getTileHeight(),
            null
        );
    }

    /**
     * Mendapatkan gambar tileset dari cache berdasarkan path.
     */
    private BufferedImage getTilesetImage(Tileset ts) {
        if (ts == null || ts.imagePath == null) return null;
        return imageCache.get(ts.imagePath);
    }

    /**
     * Mencari tileset yang sesuai dengan GID tertentu.
     */
    private Tileset findTileset(int gid) {
        Tileset found = null;
        for (Tileset ts : map.getTilesets()) {
            if (gid >= ts.firstGid) found = ts;
            else break;
        }
        return found;
    }

    /**
     * Memeriksa apakah layer merupakan layer navigasi/collision (walkable, connect)
     * yang tidak perlu digambar dengan aset ke layar.
     */
    private boolean isNavOrCollisionLayer(String name) {
        if (name == null) return false;
        String s = name.trim().toLowerCase();
        return s.startsWith("walkab") || s.startsWith("connect");
    }
}
