/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : GamePanel.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Class panel untuk menampilkan dan menggambar peta serta
             karakter permainan pada layar (strict view, tanpa logika permainan).
             Meneruskan input keyboard ke presenter.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package view;

import presenter.GameContract;
import presenter.GameView;

import model.Character;
import model.TiledMap;
import model.VisualEffect;

import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.InputMap;
import javax.swing.JPanel;
import javax.swing.KeyStroke;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.HierarchyEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Collections;
import java.util.List;

public class GamePanel extends JPanel implements GameView {
    private GameContract.Presenter presenter;  // Kontrak presenter pengatur logika & render
    private TiledMap tiledMap;        // Referensi peta (fallback jika presenter belum diset)
    private MapRenderer mapRenderer;  // Renderer peta di sisi view

    /**
     * Constructor default : inisialisasi panel dan event listener input.
     */
    public GamePanel() {
        initInputListener();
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
        initInputListener();
    }

    /**
     * Menyiapkan listener input keyboard pada panel.
     * Strict view: tidak memproses logika game, hanya meneruskan event ke presenter.
     */
    private void initInputListener() {
        setFocusable(true);

        // Minta fokus otomatis saat panel beralih tampil di layar (misal setelah klik Play dari Menu)
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing()) {
                requestFocusInWindow();
            }
        });

        // Minta fokus dan teruskan klik mouse ke presenter untuk pathfinding NPC
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                if (presenter != null) {
                    presenter.handleMouseClicked(e.getX(), e.getY());
                }
            }
        });

        // KeyListener standar saat panel memiliki fokus keyboard
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (presenter != null) {
                    presenter.handleKeyPressed(e.getKeyCode());
                }
            }

            @Override
            public void keyReleased(KeyEvent e) {
                if (presenter != null) {
                    presenter.handleKeyReleased(e.getKeyCode());
                }
            }
        });

        // Key Bindings (WHEN_IN_FOCUSED_WINDOW) sebagai jaminan agar kontrol SELALU merespons
        bindKey("MOVE_UP", KeyEvent.VK_UP, false);
        bindKey("MOVE_DOWN", KeyEvent.VK_DOWN, false);
        bindKey("MOVE_LEFT", KeyEvent.VK_LEFT, false);
        bindKey("MOVE_RIGHT", KeyEvent.VK_RIGHT, false);
        bindKey("MOVE_W", KeyEvent.VK_W, false);
        bindKey("MOVE_S", KeyEvent.VK_S, false);
        bindKey("MOVE_A", KeyEvent.VK_A, false);
        bindKey("MOVE_D", KeyEvent.VK_D, false);
        bindKey("ATTACK_SPACE", KeyEvent.VK_SPACE, false);
        bindKey("ATTACK_J", KeyEvent.VK_J, false);

        bindKey("RELEASE_UP", KeyEvent.VK_UP, true);
        bindKey("RELEASE_DOWN", KeyEvent.VK_DOWN, true);
        bindKey("RELEASE_LEFT", KeyEvent.VK_LEFT, true);
        bindKey("RELEASE_RIGHT", KeyEvent.VK_RIGHT, true);
        bindKey("RELEASE_W", KeyEvent.VK_W, true);
        bindKey("RELEASE_S", KeyEvent.VK_S, true);
        bindKey("RELEASE_A", KeyEvent.VK_A, true);
        bindKey("RELEASE_D", KeyEvent.VK_D, true);
        bindKey("RELEASE_SPACE", KeyEvent.VK_SPACE, true);
        bindKey("RELEASE_J", KeyEvent.VK_J, true);
    }

    /**
     * Mendaftarkan satu keybinding pada level window.
     */
    private void bindKey(String actionKey, int keyCode, boolean onKeyRelease) {
        InputMap inputMap = getInputMap(WHEN_IN_FOCUSED_WINDOW);
        ActionMap actionMap = getActionMap();

        inputMap.put(KeyStroke.getKeyStroke(keyCode, 0, onKeyRelease), actionKey);
        actionMap.put(actionKey, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (presenter != null && isShowing()) {
                    if (onKeyRelease) {
                        presenter.handleKeyReleased(keyCode);
                    } else {
                        presenter.handleKeyPressed(keyCode);
                    }
                }
            }
        });
    }

    // Getter presenter pengendali permainan
    public GameContract.Presenter getPresenter() {
        return presenter;
    }

    // Setter presenter pengendali permainan
    @Override
    public void setPresenter(GameContract.Presenter presenter) {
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

    @Override
    public void refresh() {
        // Implementasi Swing dari permintaan render pada interface GameView
        repaint();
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
        Character character = (presenter != null) ? presenter.getCharacter() : null;
        List<Character> npcs = (presenter != null) ? presenter.getNpcs() : Collections.emptyList();
        List<VisualEffect> effects = (presenter != null) ? presenter.getEffects() : Collections.emptyList();
        mapRenderer.draw(g2d, character, npcs, effects);
    }
}
