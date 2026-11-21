/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : GamePanel.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Class panel untuk menampilkan dan menggambar peta
             permainan pada layar (strict view, tanpa logika)
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package view;

import presenter.GamePresenter;
import presenter.GameView;

import model.GameConfig;
import model.TiledMap;

import javax.imageio.ImageIO;
import javax.swing.JPanel;

import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.EnumMap;
import java.util.Map;

public class GamePanel extends JPanel implements GameView {
    private GamePresenter presenter;  // Presenter pengatur logika & render
    private TiledMap tiledMap;        // Referensi peta (fallback jika presenter belum diset)
    private MapRenderer mapRenderer;  // Renderer peta di sisi view
    private final Map<JenisCursor, Cursor> cursorCache = new EnumMap<>(JenisCursor.class); // Cache kursor per jenis

    /**
     * Constructor default.
     */
    public GamePanel() {
        // Strict view: inisialisasi awal panel kosong
    }

    /**
     * Constructor dengan TiledMap: mengatur ukuran panel sesuai peta.
     *
     * @param tiledMap peta permainan yang akan ditampilkan
     */
    public GamePanel(TiledMap tiledMap) {
        this.tiledMap = tiledMap;
        if (tiledMap != null) {
            setPreferredSize(new Dimension(tiledMap.getScreenWidth(), tiledMap.getScreenHeight()));
        }
    }

    // Getter presenter pengendali permainan
    public GamePresenter getPresenter() {
        return presenter;
    }

    // Setter presenter pengendali permainan
    @Override
    public void setPresenter(GamePresenter presenter) {
        this.presenter = presenter;
        this.mapRenderer = null;   // renderer dibuat ulang untuk model presenter terbaru
        if (presenter != null && presenter.getModel() != null) {
            TiledMap map = presenter.getModel();
            setPreferredSize(new Dimension(map.getScreenWidth(), map.getScreenHeight()));
        }
    }

    // Getter peta permainan TiledMap
    public TiledMap getTiledMap() {
        return tiledMap;
    }

    // Setter peta permainan TiledMap
    public void setTiledMap(TiledMap tiledMap) {
        this.tiledMap = tiledMap;
        this.mapRenderer = null;   // renderer dibuat ulang untuk model terbaru
        if (tiledMap != null) {
            setPreferredSize(new Dimension(tiledMap.getScreenWidth(), tiledMap.getScreenHeight()));
        }
    }

    /**
     * Memuat ulang kursor dari konfigurasi.
     * Cache dikosongkan agar perubahan config/gambar bisa diterapkan.
     */
    public void initCursor() {
        cursorCache.clear();
        getCursor(JenisCursor.NORMAL);
    }

    @Override
    public void refresh() {
        // Implementasi Swing dari permintaan render pada interface GameView
        repaint();
    }

    @Override
    public void changeCursor(JenisCursor jenis) {
        JenisCursor target = (jenis != null) ? jenis : JenisCursor.NORMAL;
        Cursor selected = getCursor(target);

        if (selected != null) {
            setCursor(selected);
        }
    }

    /**
     * Mengambil kursor dari cache, atau memuatnya dari file jika belum ada.
     */
    private Cursor getCursor(JenisCursor jenis) {
        if (!cursorCache.containsKey(jenis)) {
            Cursor loaded = loadCursor(jenis);
            if (loaded != null) {
                cursorCache.put(jenis, loaded);
            }
        }
        return cursorCache.get(jenis);
    }

    /**
     * Memuat gambar kursor sesuai jenisnya.
     * Key config opsional : game.cursor.normal / game.cursor.gali_ground / game.cursor.serang.
     * Jika key tersebut tidak ada, dipakai game.cursor sebagai default.
     */
    private Cursor loadCursor(JenisCursor jenis) {
        String path = GameConfig.get("game.cursor." + jenis.name().toLowerCase());
        if (path == null || path.isBlank()) {
            path = GameConfig.get("game.cursor");
        }

        if (path == null || path.isBlank()) {
            System.err.println("Path kursor belum diatur pada game.properties");
            return null;
        }

        try {
            BufferedImage img = ImageIO.read(new File(path));
            if (img == null) {
                System.err.println("Gambar kursor tidak ditemukan/tidak valid: " + path);
                return null;
            }

            Toolkit toolkit = Toolkit.getDefaultToolkit();

            // Platform bisa membatasi ukuran kursor, misalnya maksimal 32x32 / 64x64
            Dimension best = toolkit.getBestCursorSize(img.getWidth(), img.getHeight());
            if (best.width <= 0 || best.height <= 0) {
                System.err.println("Kursor kustom tidak didukung platform ini");
                return null;
            }

            // Perkecil gambar jika melebihi ukuran kursor yang didukung
            if (img.getWidth() > best.width || img.getHeight() > best.height) {
                BufferedImage scaled = new BufferedImage(best.width, best.height, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g2 = scaled.createGraphics();
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g2.drawImage(img, 0, 0, best.width, best.height, null);
                g2.dispose();
                img = scaled;
            }

            // Hotspot (0,0) = ujung panah kursor, bukan getLocation() panel
            return toolkit.createCustomCursor(img, new Point(0, 0), "EcoWarrior-" + jenis.name());
        } catch (Exception e) {
            System.err.println("Gagal memuat kursor '" + path + "' : " + e.getMessage());
            return null;
        }
    }

    /**
     * Method yang dipanggil otomatis saat panel digambar ulang.
     * View mengambil state model lalu mendelegasikan penggambaran ke MapRenderer.
     *
     * @param g objek grafis dari sistem
     */
    @Override
    protected void paintComponent(Graphics g) {
        // Membersihkan panel terlebih dahulu (standar Swing)
        super.paintComponent(g);

        TiledMap map = (presenter != null) ? presenter.getModel() : tiledMap;
        if (map == null) return;

        // Buat renderer sekali untuk model yang sedang ditampilkan
        if (mapRenderer == null || mapRenderer.getMap() != map) {
            mapRenderer = new MapRenderer(map);
        }

        Graphics2D g2d = (Graphics2D) g;
        mapRenderer.draw(g2d);
    }
}
