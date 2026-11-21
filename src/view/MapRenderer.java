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
import model.GameConfig;
import model.TiledMap;
import model.TiledMap.Layer;
import model.TiledMap.Tileset;
import model.Tree;
import model.WaterFoam;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class MapRenderer {
    // Tileset pohon yang sprite sheet-nya perlu di-cache per tipe
    private static final Set<String> TREE_TYPES = Set.of("Tree1", "Tree2", "Tree3", "Tree4");

    private final TiledMap map;

    // Cache gambar berdasarkan path agar tileset yang sama tidak dimuat berulang
    private final Map<String, BufferedImage> imageCache = new HashMap<>();
    private final Map<String, BufferedImage> treeImages = new HashMap<>();
    private final Map<Character.Animation, BufferedImage> characterImages = new EnumMap<>(Character.Animation.class);
    private BufferedImage waterFoamImage;

    // Sprite sheet karakter per arah dan aksi
    private BufferedImage characterIdleRight;
    private BufferedImage characterIdleLeft;
    private BufferedImage characterRunRight;
    private BufferedImage characterRunLeft;
    private BufferedImage characterAttackRight;
    private BufferedImage characterAttackLeft;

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
        loadCharacterImages();
    }

    /**
     * Memuat sprite sheet animasi karakter (hadapan kanan dan kiri) dari config.
     */
    private void loadCharacterImages() {
        String base = GameConfig.get("game.character");
        if (base == null || base.isBlank()) {
            base = "assets/image/Units/Blue Units/Warrior/";
        }

        // Jalur sprite hadap kanan
        String idleRightPath = GameConfig.get("game.characterIdleRight");
        if (idleRightPath == null || idleRightPath.isBlank()) idleRightPath = base + "Warrior_Idle.png";

        String runRightPath = GameConfig.get("game.characterRunRight");
        if (runRightPath == null || runRightPath.isBlank()) runRightPath = GameConfig.get("game.characterRun");
        if (runRightPath == null || runRightPath.isBlank()) runRightPath = base + "Warrior_Run.png";

        String attackRightPath = GameConfig.get("game.characterAttackRight");
        if (attackRightPath == null || attackRightPath.isBlank()) attackRightPath = GameConfig.get("game.characterAttack");
        if (attackRightPath == null || attackRightPath.isBlank()) attackRightPath = base + "Warrior_Attack1.png";

        // Jalur sprite hadap kiri (hasil mirror)
        String idleLeftPath = GameConfig.get("game.characterIdleLeft");
        if (idleLeftPath == null || idleLeftPath.isBlank()) idleLeftPath = base + "Warrior_IdleLeft.png";

        String runLeftPath = GameConfig.get("game.characterRunLeft");
        if (runLeftPath == null || runLeftPath.isBlank()) runLeftPath = base + "Warrior_RunLeft.png";

        String attackLeftPath = GameConfig.get("game.characterAttackLeft");
        if (attackLeftPath == null || attackLeftPath.isBlank()) attackLeftPath = base + "Warrior_Attack1Left.png";

        // Muat gambar ke memori
        characterIdleRight = loadImage(idleRightPath);
        characterIdleLeft = loadImage(idleLeftPath);
        characterRunRight = loadImage(runRightPath);
        characterRunLeft = loadImage(runLeftPath);
        characterAttackRight = loadImage(attackRightPath);
        characterAttackLeft = loadImage(attackLeftPath);

        // Petakan ke enum animasi
        characterImages.put(Character.Animation.IDLE, characterIdleRight);
        characterImages.put(Character.Animation.IDLE_LEFT, characterIdleLeft);
        characterImages.put(Character.Animation.RUN, characterRunRight);
        characterImages.put(Character.Animation.RUN_LEFT, characterRunLeft);
        characterImages.put(Character.Animation.ATTACK, characterAttackRight);
        characterImages.put(Character.Animation.ATTACK_LEFT, characterAttackLeft);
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
        if (map == null) return;

        List<Layer> layers = map.getLayers();

        // 1. Gambar layer dasar air
        if (!layers.isEmpty()) {
            drawTileLayer(g2d, layers.get(0));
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

        // 4. Gambar seluruh sprite pohon dan karakter secara terurut kedalamannya (z-order)
        boolean characterDrawn = (character == null);
        for (Tree tree : map.getTreeSprites()) {
            // Gambar karakter jika posisinya berada di belakang pohon saat ini
            if (!characterDrawn && (character.getY() + 64 <= tree.getY() + tree.getHeight())) {
                drawCharacter(g2d, character);
                characterDrawn = true;
            }
            SpriteRenderer.drawTree(g2d, tree, treeImages.get(tree.getTreeType()));
        }

        // Jika karakter berada di paling depan (atau belum digambar)
        if (!characterDrawn) {
            drawCharacter(g2d, character);
        }
    }

    /**
     * Menggambar karakter menggunakan CharacterRenderer.
     *
     * @param g2d       objek grafis tujuan
     * @param character state karakter yang akan digambar
     */
    public void drawCharacter(Graphics2D g2d, Character character) {
        if (character == null) return;

        BufferedImage sheet = characterImages.get(character.getAnimation());
        if (sheet == null) {
            sheet = characterImages.get(Character.Animation.IDLE);
        }
        CharacterRenderer.draw(g2d, character, sheet);
    }

    /**
     * Mengambil sprite sheet animasi karakter dari cache.
     *
     * @param animation jenis animasi
     * @return BufferedImage sprite sheet
     */
    public BufferedImage getCharacterImage(Character.Animation animation) {
        return characterImages.get(animation);
    }

    // Getter sprite sheet karakter idle kanan
    public BufferedImage getCharacterIdleRight() {
        return characterIdleRight;
    }

    // Getter sprite sheet karakter idle kiri
    public BufferedImage getCharacterIdleLeft() {
        return characterIdleLeft;
    }

    // Getter sprite sheet karakter lari kanan
    public BufferedImage getCharacterRunRight() {
        return characterRunRight;
    }

    // Getter sprite sheet karakter lari kiri
    public BufferedImage getCharacterRunLeft() {
        return characterRunLeft;
    }

    // Getter sprite sheet karakter serang kanan
    public BufferedImage getCharacterAttackRight() {
        return characterAttackRight;
    }

    // Getter sprite sheet karakter serang kiri
    public BufferedImage getCharacterAttackLeft() {
        return characterAttackLeft;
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
}
