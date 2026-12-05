/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : TiledMap.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Model peta permainan berformat Tiled (.tmj): layer, tileset,
             serta state sprite (busa air & pohon). Class ini hanya menyimpan
             data dan state animasi, tanpa detail rendering/Graphics2D.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package model;

import java.io.File;                    // Representasi file/folder
import java.nio.file.Files;             // Utilitas untuk membaca isi file .tmj
import java.nio.file.Paths;             // Membuat Path dari lokasi file .tmj
import java.util.ArrayList;             // Implementasi List
import java.util.Collections;           // Untuk sorting daftar pohon
import java.util.HashSet;               // Menghindari duplikasi posisi pohon
import java.util.List;                  // Interface kumpulan data
import java.util.Set;                   // Interface himpunan unik
import java.util.regex.Matcher;         // Untuk mencocokkan pola regex
import java.util.regex.Pattern;         // Untuk menyusun pola regex

/**
 * Class model peta permainan berformat Tiled (.tmj).
 * Memuat data ukuran peta, layer tile, metadata tileset, grid region navigasi
 * (walkable & connect), zona spawn Castle/Pemukiman, serta state sprite busa air dan pohon.
 */
public class TiledMap {
    // Ukuran peta dalam satuan tile
    public int mapWidth, mapHeight;

    // Ukuran satu tile dalam satuan piksel
    public int tileWidth, tileHeight;

    // Konstanta penanda region
    public static final int REGION_NONE = 0;
    public static final int REGION_CONNECT = 99;

    // Struktur penyimpanan layer dan tileset
    private List<Layer> layers = new ArrayList<>();
    private List<Tileset> tilesets = new ArrayList<>();

    // State layer navigasi/walkable (region 1 = Walkable1, 2 = Walkable2, 3 = Walkable3, 99 = Connect)
    private boolean hasWalkableLayer = false;
    private int[] regionGrid;

    // Kumpulan state sprite animasi (efek busa air & pohon)
    private List<WaterFoam> waterFoamSprites = new ArrayList<>();
    private List<Tree> treeSprites = new ArrayList<>();

    // Daftar koordinat tile {col, row} untuk navigasi & area spawn RTS
    private final List<int[]> walkableTiles = new ArrayList<>();
    private final List<int[]> castleSpawnTiles = new ArrayList<>();
    private final List<int[]> settlementSpawnTiles = new ArrayList<>();
    private int castleRegion = REGION_NONE;
    private int settlementRegion = REGION_NONE;

    // Path gambar sprite sheet busa air (dimuat oleh renderer di view)
    private String waterFoamImagePath;

    /**
     * Class inner untuk menyimpan data satu layer peta.
     */
    public static class Layer {
        public String name; // Nama layer sesuai editor Tiled
        public int id;      // ID unik layer pada file .tmj
        public int[] data;  // Array linear GID tile berukuran mapWidth * mapHeight

        /**
         * Constructor : membuat objek data layer peta.
         *
         * @param name nama layer
         * @param id   ID layer
         * @param data array GID tile pada layer
         */
        public Layer(String name, int id, int[] data) {
            this.name = name;
            this.id = id;
            this.data = data;
        }
    }

    /**
     * Class inner untuk menyimpan informasi satu tileset.
     */
    public static class Tileset {
        public int firstGid;               // GID pertama milik tileset ini
        public int columns;                // Jumlah kolom tile di dalam gambar tileset
        public String name;                // Nama tileset
        public String imagePath;           // Lokasi gambar tileset (dibaca renderer)
    }

    /**
     * Constructor : membaca file peta Tiled (.tmj) dan seluruh metadata tileset,
     * lalu membangun state efek air pinggiran dan pohon.
     * Lokasi peta dan folder aset dibaca langsung dari GameConfig.
     */
    public TiledMap() {
        String tmjPath = GameConfig.get("game.map");
        String assetsBaseFolder = GameConfig.get("game.assets");

        try {
            // Membaca seluruh isi file .tmj sebagai teks
            String content = new String(Files.readAllBytes(Paths.get(tmjPath)));

            // Folder tempat file .tmj berada
            File tmjDir = new File(tmjPath).getParentFile();

            // 1. Ambil ukuran map & ukuran kotak
            mapWidth   = extractLastInt(content, "\"width\"\\s*:\\s*(\\d+)");
            mapHeight  = extractInt(content, "\"height\"\\s*:\\s*(\\d+)");
            tileWidth  = extractLastInt(content, "\"tilewidth\"\\s*:\\s*(\\d+)");
            tileHeight = extractLastInt(content, "\"tileheight\"\\s*:\\s*(\\d+)");

            // 2. Baca semua tileset
            String tilesetsBlock = extractBlock(content, "\"tilesets\"\\s*:\\s*\\[", "\\]");
            Matcher tsMatcher = Pattern.compile("\\{([^}]+)\\}").matcher(tilesetsBlock);

            while (tsMatcher.find()) {
                String obj = tsMatcher.group(1);
                Tileset ts = new Tileset();

                ts.firstGid = extractInt(obj, "\"firstgid\"\\s*:\\s*(\\d+)");
                ts.columns  = extractInt(obj, "\"columns\"\\s*:\\s*(\\d+)");
                ts.name     = extractString(obj, "\"name\"\\s*:\\s*\"([^\"]+)\"");

                Matcher imgM = Pattern.compile("\"image\"\\s*:\\s*\"([^\"]+)\"").matcher(obj);
                if (imgM.find()) {
                    String relPath = imgM.group(1).replace("\\/", "/");
                    File imgFile = resolveImageFile(tmjDir, assetsBaseFolder, relPath);

                    if (imgFile.exists()) {
                        // Model hanya menyimpan lokasi gambar; pemuatan gambar dilakukan view
                        ts.imagePath = imgFile.getPath();
                    } else {
                        System.err.println("Gambar tileset tidak ditemukan: " + imgFile.getPath());
                    }
                }

                tilesets.add(ts);
            }

            // 3. Tentukan path sprite sheet busa air (Water Foam.png)
            Tileset foamTs = findTilesetByName("Water Foam");
            if (foamTs != null && foamTs.imagePath != null) {
                waterFoamImagePath = foamTs.imagePath;
            } else {
                File foamFile = resolveWaterFoamFile(tmjDir, assetsBaseFolder);
                if (foamFile.exists()) {
                    waterFoamImagePath = foamFile.getPath();
                } else {
                    System.err.println("Water Foam sprite tidak ditemukan: " + foamFile.getPath());
                }
            }

            // 4. Baca semua layer secara berurutan beserta nama dan datanya
            String layersBlock = extractArrayBlock(content, "\"layers\"");
            if (layersBlock.isEmpty()) {
                layersBlock = extractBlock(content, "\"layers\"\\s*:\\s*\\[", "\\]\\s*,\\s*\"next");
            }
            if (layersBlock.isEmpty()) {
                layersBlock = extractBlock(content, "\"layers\"\\s*:\\s*\\[", "\\]");
            }

            List<String> layerBlocks = extractObjectsFromBlock(layersBlock);
            if (!layerBlocks.isEmpty()) {
                for (String lBlock : layerBlocks) {
                    String lName = extractString(lBlock, "\"name\"\\s*:\\s*\"([^\"]+)\"");
                    int lId = extractInt(lBlock, "\"id\"\\s*:\\s*(\\d+)");

                    String dataStr = extractBlock(lBlock, "\"data\"\\s*:\\s*\\[", "\\]");
                    if (!dataStr.isEmpty()) {
                        String[] nums = dataStr.split(",");
                        int[] layerData = new int[nums.length];
                        for (int i = 0; i < nums.length; i++) {
                            layerData[i] = Integer.parseInt(nums[i].trim());
                        }
                        layers.add(new Layer(lName, lId, layerData));

                        // Identifikasi layer walkable (Walkable1, Walkabel2, Walkable3) atau Connect
                        int regionId = parseNavigationLayerRegion(lName);
                        if (regionId > 0) {
                            initNavigationGrid(layerData, regionId);
                        }
                    }
                }
            } else {
                // Fallback menggunakan regex matcher
                Matcher layerObjMatcher = Pattern.compile("\\{([\\s\\S]*?)\\}(?=\\s*,\\s*\\{|\\s*$)").matcher(layersBlock);
                while (layerObjMatcher.find()) {
                    String lBlock = layerObjMatcher.group(1);
                    String lName = extractString(lBlock, "\"name\"\\s*:\\s*\"([^\"]+)\"");
                    int lId = extractInt(lBlock, "\"id\"\\s*:\\s*(\\d+)");

                    String dataStr = extractBlock(lBlock, "\"data\"\\s*:\\s*\\[", "\\]");
                    if (!dataStr.isEmpty()) {
                        String[] nums = dataStr.split(",");
                        int[] layerData = new int[nums.length];
                        for (int i = 0; i < nums.length; i++) {
                            layerData[i] = Integer.parseInt(nums[i].trim());
                        }
                        layers.add(new Layer(lName, lId, layerData));

                        // Identifikasi layer walkable (Walkable1, Walkabel2, Walkable3) atau Connect
                        int regionId = parseNavigationLayerRegion(lName);
                        if (regionId > 0) {
                            initNavigationGrid(layerData, regionId);
                        }
                    }
                }
            }

            // 5. Inisialisasi state efek busa air berdasarkan layer "water foam"
            initWaterFoamSprites();

            // 6. Inisialisasi state sprite pohon
            initTreeSprites();

            // 7. Identifikasi daftar tile walkable serta area spawn Castle & Pemukiman
            initSpawnZones();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Mencari file gambar tileset secara relatif terhadap file .tmj,
     * dengan beberapa fallback ke folder aset.
     */
    private File resolveImageFile(File tmjDir, String assetsBaseFolder, String relPath) {
        File imgFile = new File(tmjDir, relPath);
        if (!imgFile.exists()) {
            imgFile = new File(assetsBaseFolder, relPath);
        }
        if (!imgFile.exists()) {
            imgFile = new File(assetsBaseFolder, "image/" + relPath);
        }
        return imgFile;
    }

    /**
     * Mencari file sprite sheet busa air dengan beberapa kemungkinan lokasi.
     */
    private File resolveWaterFoamFile(File tmjDir, String assetsBaseFolder) {
        File foamFile = new File(tmjDir, "Terrain/Tileset/Water Foam.png");
        if (!foamFile.exists()) {
            foamFile = new File(assetsBaseFolder, "image/Terrain/Tileset/Water Foam.png");
        }
        if (!foamFile.exists()) {
            foamFile = new File(assetsBaseFolder, "Terrain/Tileset/Water Foam.png");
        }
        return foamFile;
    }

    /**
     * Menginisialisasi state busa air berdasarkan layer "water foam".
     * Efek diletakkan pada setiap baris dan kolom yang memiliki value (> 0).
     * Jika value 0, maka tidak diletakkan efek water foam.
     */
    private void initWaterFoamSprites() {
        if (waterFoamImagePath == null) return;

        // Cari layer yang bernama "water foam" (case-insensitive)
        Layer foamLayer = findLayerByName("water foam");

        if (foamLayer != null) {
            // Telusuri setiap baris dan kolom pada layer "water foam"
            for (int r = 0; r < mapHeight; r++) {
                for (int c = 0; c < mapWidth; c++) {
                    int val = foamLayer.data[r * mapWidth + c] & 0x1FFFFFFF;

                    // Letakkan efek hanya pada baris dan kolom yang memiliki value (bukan 0)
                    if (val > 0) {
                        // Posisi sprite 96x96 di layar berpusat pada tile 32x32 (offset -32)
                        int screenX = c * tileWidth - 32;
                        int screenY = r * tileHeight - 32;

                        // Variasi frame awal agar gelombang bergerak dinamis
                        int initialFrameIdx = (c * 3 + r * 5) % WaterFoam.TOTAL_FRAMES;
                        waterFoamSprites.add(new WaterFoam(screenX, screenY, initialFrameIdx));
                    }
                }
            }
        }
    }

    /**
     * Membaca posisi pohon dari layer Tree, Tile Layer 10, Tile Layer 11,
     * lalu membuat state Tree untuk setiap pohon di peta.
     */
    private void initTreeSprites() {
        // Ambil metadata tileset untuk Tree1, Tree2, Tree3, Tree4
        Tileset tsTree1 = findTilesetByName("Tree1");
        Tileset tsTree2 = findTilesetByName("Tree2");
        Tileset tsTree3 = findTilesetByName("Tree3");
        Tileset tsTree4 = findTilesetByName("Tree4");

        Set<String> registeredTrees = new HashSet<>();

        // Telusuri layer yang memuat pohon
        for (Layer layer : layers) {
            if (layer.name != null && (layer.name.equals("Tree") || layer.name.equals("Tile Layer 10") || layer.name.equals("Tile Layer 11"))) {
                for (int r = 0; r < mapHeight; r++) {
                    for (int c = 0; c < mapWidth; c++) {
                        int gid = layer.data[r * mapWidth + c] & 0x1FFFFFFF;

                        // Deteksi titik awal (top-left) setiap jenis pohon
                        String treeType = null;
                        int width = 96;
                        int height = 128;

                        if (isTreeStart(tsTree1, gid)) {
                            treeType = "Tree1";
                            height = 128;
                        } else if (isTreeStart(tsTree2, gid)) {
                            treeType = "Tree2";
                            height = 128;
                        } else if (isTreeStart(tsTree3, gid)) {
                            treeType = "Tree3";
                            height = 96;
                        } else if (isTreeStart(tsTree4, gid)) {
                            treeType = "Tree4";
                            height = 96;
                        }

                        if (treeType != null) {
                            String key = treeType + "_" + c + "_" + r;
                            if (!registeredTrees.contains(key)) {
                                registeredTrees.add(key);

                                int screenX = c * tileWidth;
                                int screenY = r * tileHeight;
                                int initialFrameIdx = (c + r) % Tree.TOTAL_FRAMES;

                                treeSprites.add(new Tree(treeType, screenX, screenY, width, height, initialFrameIdx));
                            }
                        }
                    }
                }
            }
        }

        // Urutkan pohon berdasarkan koordinat Y (depth sorting)
        Collections.sort(treeSprites);
    }

    /**
     * Mengecek apakah GID tertentu adalah tile awal dari sebuah tileset pohon.
     */
    private boolean isTreeStart(Tileset tileset, int gid) {
        return tileset != null && tileset.imagePath != null && gid == tileset.firstGid;
    }

    /**
     * Memperbarui frame animasi untuk sprite air dan pohon.
     * Dipanggil setiap tick oleh GamePresenter (10 FPS / 100 ms),
     * sehingga seluruh animasi berjalan pada 10 frame per detik.
     */
    public void updateAnimation() {
        // Efek busa air dan pohon diperbarui setiap tick (10 FPS)
        for (WaterFoam foam : waterFoamSprites) {
            foam.update();
        }

        for (Tree tree : treeSprites) {
            tree.update();
        }
    }

    /**
     * Mencari layer berdasarkan namanya (case-insensitive).
     */
    private Layer findLayerByName(String name) {
        for (Layer layer : layers) {
            if (layer.name != null && layer.name.trim().equalsIgnoreCase(name.trim())) {
                return layer;
            }
        }
        return null;
    }

    /**
     * Mencari tileset berdasarkan namanya (misal "Tree1", "Tree2", "Water Foam", dll).
     */
    private Tileset findTilesetByName(String name) {
        for (Tileset ts : tilesets) {
            if (ts.name != null && ts.name.equalsIgnoreCase(name)) {
                return ts;
            }
        }
        return null;
    }

    /**
     * Mengekstrak nilai integer pertama yang cocok dengan pola regex pada teks JSON.
     */
    private int extractInt(String text, String regex) {
        Matcher m = Pattern.compile(regex).matcher(text);
        return m.find() ? Integer.parseInt(m.group(1)) : 0;
    }

    /**
     * Mengekstrak nilai integer terakhir yang cocok dengan pola regex pada teks JSON
     * (berguna untuk atribut root peta yang muncul setelah blok layer).
     */
    private int extractLastInt(String text, String regex) {
        Matcher m = Pattern.compile(regex).matcher(text);
        int val = 0;
        while (m.find()) val = Integer.parseInt(m.group(1));
        return val;
    }

    /**
     * Mengekstrak nilai string pertama yang cocok dengan pola regex pada teks JSON.
     */
    private String extractString(String text, String regex) {
        Matcher m = Pattern.compile(regex).matcher(text);
        return m.find() ? m.group(1) : "";
    }

    /**
     * Mengekstrak potongan teks di antara pembatas awal dan pembatas akhir regex.
     */
    private String extractBlock(String text, String startRegex, String endRegex) {
        Matcher m = Pattern.compile(startRegex + "([\\s\\S]*?)" + endRegex).matcher(text);
        return m.find() ? m.group(1) : "";
    }

    /**
     * Mengekstrak blok isi array [...] dari suatu key JSON dengan menghitung kedalaman tanda kurung.
     */
    private String extractArrayBlock(String text, String key) {
        int keyIdx = text.indexOf(key);
        if (keyIdx == -1) return "";
        int startBracket = text.indexOf('[', keyIdx);
        if (startBracket == -1) return "";
        int depth = 0;
        int endBracket = -1;
        for (int i = startBracket; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '[') depth++;
            else if (c == ']') {
                depth--;
                if (depth == 0) {
                    endBracket = i;
                    break;
                }
            }
        }
        if (endBracket != -1) {
            return text.substring(startBracket + 1, endBracket);
        }
        return "";
    }

    /**
     * Memisahkan objek-objek {...} tingkat pertama di dalam suatu blok array.
     */
    private List<String> extractObjectsFromBlock(String block) {
        List<String> objects = new ArrayList<>();
        int depth = 0;
        int startObj = -1;
        for (int i = 0; i < block.length(); i++) {
            char c = block.charAt(i);
            if (c == '{') {
                if (depth == 0) startObj = i;
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0 && startObj != -1) {
                    objects.add(block.substring(startObj + 1, i));
                    startObj = -1;
                }
            }
        }
        return objects;
    }

    /**
     * Memeriksa dan mengembalikan ID region layer navigasi:
     * - REGION_CONNECT (99) untuk layer "connect"
     * - ID numerik (1, 2, 3...) untuk layer "walkable" / "walkabel" (misal Walkable1 -> 1, Walkabel2 -> 2)
     * - REGION_NONE (0) jika bukan layer navigasi
     */
    public static int parseNavigationLayerRegion(String name) {
        if (name == null) return REGION_NONE;
        String s = name.trim().toLowerCase();
        if (s.equals("connect") || s.startsWith("connect")) {
            return REGION_CONNECT;
        }
        Matcher m = Pattern.compile("^walkab(?:le|el)(\\d*).*$").matcher(s);
        if (m.matches()) {
            String numStr = m.group(1);
            if (numStr != null && !numStr.isEmpty()) {
                try {
                    return Integer.parseInt(numStr);
                } catch (NumberFormatException e) {
                    return 1;
                }
            }
            return 1;
        }
        return REGION_NONE;
    }

    /**
     * Menginisialisasi/memperbarui grid region navigasi dari data layer.
     */
    private void initNavigationGrid(int[] layerData, int regionId) {
        hasWalkableLayer = true;
        if (regionGrid == null) {
            regionGrid = new int[mapWidth * mapHeight];
        }
        for (int i = 0; i < layerData.length && i < regionGrid.length; i++) {
            if ((layerData[i] & 0x1FFFFFFF) > 0) {
                regionGrid[i] = regionId;
            }
        }
    }

    /**
     * Mengecek apakah layer walkable/connect aktif terdeteksi pada peta.
     */
    public boolean hasWalkableLayer() {
        return hasWalkableLayer;
    }

    /**
     * Mengambil ID region tile pada koordinat (col, row).
     */
    public int getTileRegion(int col, int row) {
        if (!hasWalkableLayer) {
            return 1;
        }
        if (col < 0 || col >= mapWidth || row < 0 || row >= mapHeight) {
            return REGION_NONE;
        }
        if (regionGrid == null || (row * mapWidth + col) >= regionGrid.length) {
            return REGION_NONE;
        }
        return regionGrid[row * mapWidth + col];
    }

    /**
     * Mengambil ID region tile pada posisi piksel (pixelX, pixelY).
     */
    public int getPixelRegion(int pixelX, int pixelY) {
        if (!hasWalkableLayer) {
            return 1;
        }
        if (pixelX < 0 || pixelY < 0 || pixelX >= getScreenWidth() || pixelY >= getScreenHeight()) {
            return REGION_NONE;
        }
        return getTileRegion(pixelX / tileWidth, pixelY / tileHeight);
    }

    /**
     * Mengecek apakah tile pada koordinat (col, row) dapat dilalui (region > 0).
     */
    public boolean isTileWalkable(int col, int row) {
        if (!hasWalkableLayer) {
            return true;
        }
        return getTileRegion(col, row) > REGION_NONE;
    }

    /**
     * Mengecek apakah piksel koordinat (pixelX, pixelY) berada pada tile yang dapat dilalui.
     */
    public boolean isPixelWalkable(int pixelX, int pixelY) {
        if (!hasWalkableLayer) {
            return true;
        }
        return getPixelRegion(pixelX, pixelY) > REGION_NONE;
    }

    /**
     * Mengecek apakah karakter dapat berdiri pada posisi layar (charX, charY).
     */
    public boolean isCharacterWalkable(int charX, int charY) {
        if (!hasWalkableLayer) {
            return true;
        }

        int footLeft   = charX + 40;
        int footRight  = charX + 56;
        int footTop    = charY + 60;
        int footBottom = charY + 66;

        return isPixelWalkable(footLeft, footTop) &&
               isPixelWalkable(footRight, footTop) &&
               isPixelWalkable(footLeft, footBottom) &&
               isPixelWalkable(footRight, footBottom);
    }

    /**
     * Mengecek apakah langkah karakter ke posisi (nextX, nextY) diperbolehkan dengan activeRegion saat ini.
     * Aturan:
     * 1. Semua sudut kaki harus berada pada tile yang valid (> 0).
     * 2. Karakter tidak bisa langsung berpindah dari satu walkable ke walkable lain.
     * 3. Perpindahan antar-walkable harus melewati tile Connect.
     */
    public boolean isCharacterMoveAllowed(int nextX, int nextY, int activeRegion) {
        if (!hasWalkableLayer) {
            return true;
        }

        int footLeft   = nextX + 40;
        int footRight  = nextX + 56;
        int footTop    = nextY + 60;
        int footBottom = nextY + 66;

        int r1 = getPixelRegion(footLeft, footTop);
        int r2 = getPixelRegion(footRight, footTop);
        int r3 = getPixelRegion(footLeft, footBottom);
        int r4 = getPixelRegion(footRight, footBottom);

        if (r1 == REGION_NONE || r2 == REGION_NONE || r3 == REGION_NONE || r4 == REGION_NONE) {
            return false;
        }

        Set<Integer> touched = new HashSet<>(4);
        touched.add(r1);
        touched.add(r2);
        touched.add(r3);
        touched.add(r4);

        if (touched.size() > 2) {
            return false;
        }

        if (touched.size() == 2) {
            if (!touched.contains(REGION_CONNECT)) {
                return false; // Transisi langsung antar dua walkable dilarang
            }

            int other = REGION_NONE;
            for (int t : touched) {
                if (t != REGION_CONNECT) {
                    other = t;
                    break;
                }
            }

            if (activeRegion != REGION_CONNECT && activeRegion != other) {
                return false;
            }
            return true;
        }

        int singleRegion = touched.iterator().next();
        if (singleRegion == REGION_CONNECT || activeRegion == REGION_CONNECT) {
            return true;
        }
        return singleRegion == activeRegion;
    }

    /**
     * Memperbarui activeRegion karakter berdasarkan koordinat tumpuan kaki di (charX, charY).
     */
    public int resolveActiveRegion(int charX, int charY, int currentActiveRegion) {
        if (!hasWalkableLayer) {
            return currentActiveRegion;
        }

        int footCenterX = charX + 48;
        int footCenterY = charY + 63;
        int centerRegion = getPixelRegion(footCenterX, footCenterY);

        if (centerRegion == REGION_CONNECT) {
            return REGION_CONNECT;
        } else if (centerRegion > 0) {
            return centerRegion;
        }
        return currentActiveRegion;
    }

    /**
     * Mencari posisi berdiri terdekat yang valid jika karakter awalnya berada di area tidak walkable.
     */
    public int[] findNearestWalkablePosition(int targetX, int targetY) {
        if (!hasWalkableLayer || isCharacterWalkable(targetX, targetY)) {
            return new int[]{targetX, targetY};
        }

        int bestX = targetX;
        int bestY = targetY;
        double minDistance = Double.MAX_VALUE;

        for (int r = 0; r < mapHeight; r++) {
            for (int c = 0; c < mapWidth; c++) {
                if (regionGrid != null && regionGrid[r * mapWidth + c] > 0) {
                    int testX = c * tileWidth + (tileWidth / 2) - 48;
                    int testY = r * tileHeight + (tileHeight / 2) - 64;

                    if (isCharacterWalkable(testX, testY)) {
                        double dist = Math.hypot(testX - targetX, testY - targetY);
                        if (dist < minDistance) {
                            minDistance = dist;
                            bestX = testX;
                            bestY = testY;
                        }
                    }
                }
            }
        }
        return new int[]{bestX, bestY};
    }

    // Getter array grid region navigasi
    public int[] getRegionGrid() {
        return regionGrid;
    }

    // Getter lebar total area layar peta dalam satuan piksel
    public int getScreenWidth() {
        return mapWidth * tileWidth;
    }

    // Getter tinggi total area layar peta dalam satuan piksel
    public int getScreenHeight() {
        return mapHeight * tileHeight;
    }

    // Getter lebar peta dalam satuan tile
    public int getMapWidth() {
        return mapWidth;
    }

    // Getter tinggi peta dalam satuan tile
    public int getMapHeight() {
        return mapHeight;
    }

    // Getter ukuran satu tile (piksel)
    public int getTileWidth() {
        return tileWidth;
    }

    // Getter ukuran satu tile (piksel)
    public int getTileHeight() {
        return tileHeight;
    }

    // Getter daftar layer peta
    public List<Layer> getLayers() {
        return layers;
    }

    // Getter daftar tileset (metadata + path gambar)
    public List<Tileset> getTilesets() {
        return tilesets;
    }

    // Getter path sprite sheet busa air
    public String getWaterFoamImagePath() {
        return waterFoamImagePath;
    }

    // Getter daftar state sprite busa air yang aktif
    public List<WaterFoam> getWaterFoamSprites() {
        return waterFoamSprites;
    }

    // Setter daftar state sprite busa air
    public void setWaterFoamSprites(List<WaterFoam> waterFoamSprites) {
        this.waterFoamSprites = waterFoamSprites;
    }

    /**
     * Membangun daftar tile walkable serta mengidentifikasi area spawn Castle (musuh)
     * dan area spawn Pemukiman / House (player) dari layer peta .tmj.
     */
    private void initSpawnZones() {
        walkableTiles.clear();
        castleSpawnTiles.clear();
        settlementSpawnTiles.clear();

        // Kumpulkan semua koordinat tile yang dapat dilalui dari grid navigasi
        for (int r = 0; r < mapHeight; r++) {
            for (int c = 0; c < mapWidth; c++) {
                if (getTileRegion(c, r) > REGION_NONE) {
                    walkableTiles.add(new int[]{c, r});
                }
            }
        }

        List<int[]> castleBuildingTiles = new ArrayList<>();
        List<int[]> houseBuildingTiles = new ArrayList<>();
        Set<Long> castleFootprint = new HashSet<>();
        Set<Long> houseFootprint = new HashSet<>();

        Tileset tsCastle = findTilesetByName("Castle");
        Tileset tsHouse1 = findTilesetByName("House1");
        Tileset tsHouse2 = findTilesetByName("House2");
        Tileset tsHouse3 = findTilesetByName("House3");

        // Pindai seluruh layer untuk mendeteksi footprint bangunan Castle dan House1..House3
        for (Layer layer : layers) {
            if (layer.data == null) continue;
            for (int r = 0; r < mapHeight; r++) {
                for (int c = 0; c < mapWidth; c++) {
                    int idx = r * mapWidth + c;
                    if (idx >= layer.data.length) continue;
                    int gid = layer.data[idx] & 0x1FFFFFFF;
                    if (gid <= 0) continue;

                    if (isGidInTileset(gid, tsCastle, 20)) {
                        castleBuildingTiles.add(new int[]{c, r});
                        castleFootprint.add(tileKey(c, r));
                    } else if (isGidInTileset(gid, tsHouse1, 6)
                            || isGidInTileset(gid, tsHouse2, 6)
                            || isGidInTileset(gid, tsHouse3, 6)) {
                        houseBuildingTiles.add(new int[]{c, r});
                        houseFootprint.add(tileKey(c, r));
                    }
                }
            }
        }

        // Tentukan region elevasi utama sekitar bangunan agar unit spawn di dataran yang tepat
        this.castleRegion = findDominantAdjacentRegion(castleBuildingTiles, castleFootprint);
        this.settlementRegion = findDominantAdjacentRegion(houseBuildingTiles, houseFootprint);
        int castleRadius = GameConfig.getInt("rts.spawn.castleRadiusTiles", 2);
        int settlementRadius = GameConfig.getInt("rts.spawn.settlementRadiusTiles", 1);

        // Saring tile walkable di sekitar bangunan (di luar footprint dan bukan jembatan connect)
        for (int[] tile : walkableTiles) {
            int c = tile[0];
            int r = tile[1];
            int region = getTileRegion(c, r);
            if (region == REGION_CONNECT) continue;
            long key = tileKey(c, r);

            if (!castleFootprint.contains(key)
                    && (castleRegion == REGION_NONE || region == castleRegion)
                    && isNearAny(c, r, castleBuildingTiles, castleRadius)) {
                castleSpawnTiles.add(tile);
            }
            if (!houseFootprint.contains(key)
                    && (settlementRegion == REGION_NONE || region == settlementRegion)
                    && isNearAny(c, r, houseBuildingTiles, settlementRadius)) {
                settlementSpawnTiles.add(tile);
            }
        }
    }

    /**
     * Mengemas pasangan koordinat (col, row) menjadi satu kunci long 64-bit untuk HashSet.
     */
    private long tileKey(int col, int row) {
        return (((long) row) << 32) | (col & 0xFFFFFFFFL);
    }

    /**
     * Menentukan region elevasi utama tepat di sekeliling bangunan (misal teras Castle/House)
     * agar unit tidak spawn di balik tebing pada region yang berbeda.
     */
    private int findDominantAdjacentRegion(List<int[]> buildingTiles, Set<Long> footprint) {
        java.util.Map<Integer, Integer> counts = new java.util.HashMap<>();
        for (int[] b : buildingTiles) {
            for (int dr = -1; dr <= 1; dr++) {
                for (int dc = -1; dc <= 1; dc++) {
                    int nc = b[0] + dc;
                    int nr = b[1] + dr;
                    if (footprint.contains(tileKey(nc, nr))) continue;
                    int reg = getTileRegion(nc, nr);
                    if (reg > REGION_NONE && reg != REGION_CONNECT) {
                        counts.put(reg, counts.getOrDefault(reg, 0) + 1);
                    }
                }
            }
        }
        int bestReg = REGION_NONE;
        int bestCount = 0;
        for (java.util.Map.Entry<Integer, Integer> e : counts.entrySet()) {
            if (e.getValue() > bestCount) {
                bestCount = e.getValue();
                bestReg = e.getKey();
            }
        }
        return bestReg;
    }

    /**
     * Mengecek apakah GID berada dalam rentang tile milik suatu tileset tertentu.
     */
    private boolean isGidInTileset(int gid, Tileset ts, int maxTilesCount) {
        return ts != null && ts.firstGid > 0 && gid >= ts.firstGid && gid < ts.firstGid + maxTilesCount;
    }

    /**
     * Mengecek apakah koordinat tile (col, row) berada dalam jarak Chebyshev <= maxDistTiles
     * terhadap minimal satu tile jangkar.
     */
    private boolean isNearAny(int col, int row, List<int[]> anchors, int maxDistTiles) {
        for (int[] a : anchors) {
            if (Math.abs(col - a[0]) <= maxDistTiles && Math.abs(row - a[1]) <= maxDistTiles) {
                return true;
            }
        }
        return false;
    }

    // Getter daftar seluruh tile walkable {col, row} (read-only)
    public List<int[]> getWalkableTiles() {
        return Collections.unmodifiableList(walkableTiles);
    }

    // Getter daftar tile area spawn musuh di sekitar Castle (read-only)
    public List<int[]> getCastleSpawnTiles() {
        return Collections.unmodifiableList(castleSpawnTiles);
    }

    // Getter daftar tile area spawn unit player di sekitar Pemukiman (read-only)
    public List<int[]> getSettlementSpawnTiles() {
        return Collections.unmodifiableList(settlementSpawnTiles);
    }

    // Getter ID region dominan di area Castle
    public int getCastleRegion() {
        return castleRegion;
    }

    // Getter ID region dominan di area Pemukiman
    public int getSettlementRegion() {
        return settlementRegion;
    }

    // Getter daftar state sprite pohon yang aktif
    public List<Tree> getTreeSprites() {
        return treeSprites;
    }

    // Setter daftar state sprite pohon
    public void setTreeSprites(List<Tree> treeSprites) {
        this.treeSprites = treeSprites;
    }
}
