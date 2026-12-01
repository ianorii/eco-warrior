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
import model.Sheep;
import model.TiledMap;
import model.Unit;
import model.VisualEffect;

import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.InputMap;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.KeyStroke;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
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
    private TiledMap tiledMap;                 // Referensi peta (fallback jika presenter belum diset)
    private MapRenderer mapRenderer;           // Renderer peta di sisi view
    private JButton restartButton;             // Tombol restart pada layar Game Over

    /**
     * Constructor default : inisialisasi panel dan event listener input.
     */
    public GamePanel() {
        initUiOverlay();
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
        initUiOverlay();
        initInputListener();
    }

    /**
     * Menyiapkan tombol Restart untuk overlay Game Over (tampilan dikendalikan state Presenter).
     */
    private void initUiOverlay() {
        setLayout(null);
        restartButton = new JButton("Restart");
        restartButton.setFocusable(false);
        restartButton.setFont(new Font("SansSerif", Font.BOLD, 15));
        restartButton.setBackground(new Color(46, 125, 50));
        restartButton.setForeground(Color.WHITE);
        restartButton.setVisible(false);
        restartButton.addActionListener(e -> {
            if (presenter != null) {
                presenter.restartGame();
                requestFocusInWindow();
            }
        });
        add(restartButton);
    }

    /**
     * Menyiapkan listener input keyboard & tap tile pada panel.
     * Strict view: tidak memproses logika game, hanya meneruskan event ke presenter.
     */
    private void initInputListener() {
        setFocusable(true);

        // Minta fokus & beri tahu presenter saat panel beralih tampil di layar (klik Play dari Menu)
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing()) {
                requestFocusInWindow();
                if (presenter != null) {
                    presenter.onViewShown();
                }
            }
        });

        // Minta fokus dan teruskan koordinat tile tap ke Presenter
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                if (presenter != null) {
                    TiledMap map = (presenter.getModel() != null) ? presenter.getModel() : tiledMap;
                    int tw = (map != null && map.getTileWidth() > 0) ? map.getTileWidth() : 32;
                    int th = (map != null && map.getTileHeight() > 0) ? map.getTileHeight() : 32;
                    int tileCol = Math.floorDiv(e.getX(), tw);
                    int tileRow = Math.floorDiv(e.getY(), th);
                    presenter.handleTileTap(tileCol, tileRow);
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
        List<Sheep> sheep = (presenter != null) ? presenter.getSheep() : Collections.emptyList();
        List<Unit> units = (presenter != null) ? presenter.getUnits() : Collections.emptyList();

        mapRenderer.draw(g2d, character, npcs, effects, sheep, units);

        if (presenter != null) {
            drawHud(g2d);
            boolean gameOver = presenter.isGameOver();
            syncRestartButton(gameOver);
            if (gameOver) {
                drawGameOverOverlay(g2d);
            }
        }
    }

    /**
     * Menggambar panel HUD ringkas (skor, jumlah domba, dan status kubu).
     */
    private void drawHud(Graphics2D g2d) {
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        g2d.setColor(new Color(18, 24, 30, 185));
        g2d.fillRoundRect(14, 12, 340, 60, 12, 12);
        g2d.setColor(new Color(255, 255, 255, 65));
        g2d.drawRoundRect(14, 12, 340, 60, 12, 12);

        g2d.setFont(new Font("SansSerif", Font.BOLD, 16));
        g2d.setColor(new Color(255, 224, 102));
        g2d.drawString("Skor: " + presenter.getScore(), 26, 35);

        g2d.setFont(new Font("SansSerif", Font.PLAIN, 13));
        g2d.setColor(Color.WHITE);
        String statusLine = String.format(
            "Domba: %d (Terbakar: %d)  |  Player: %d  Musuh: %d",
            presenter.getActiveSheepCount(),
            presenter.getBurningSheepCount(),
            presenter.getPlayerUnitCount(),
            presenter.getEnemyCount()
        );
        g2d.drawString(statusLine, 26, 57);
    }

    /**
     * Menggambar layar Game Over beserta skor akhir ketika semua domba habis.
     */
    private void drawGameOverOverlay(Graphics2D g2d) {
        int w = getWidth();
        int h = getHeight();

        g2d.setColor(new Color(0, 0, 0, 165));
        g2d.fillRect(0, 0, w, h);

        int cardW = 340;
        int cardH = 200;
        int cx = (w - cardW) / 2;
        int cy = (h - cardH) / 2 - 10;

        g2d.setColor(new Color(28, 32, 38, 235));
        g2d.fillRoundRect(cx, cy, cardW, cardH, 16, 16);
        g2d.setColor(new Color(229, 83, 75));
        g2d.drawRoundRect(cx, cy, cardW, cardH, 16, 16);

        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2d.setFont(new Font("SansSerif", Font.BOLD, 28));
        g2d.setColor(new Color(255, 99, 92));
        String title = "GAME OVER";
        int titleW = g2d.getFontMetrics().stringWidth(title);
        g2d.drawString(title, cx + (cardW - titleW) / 2, cy + 52);

        g2d.setFont(new Font("SansSerif", Font.PLAIN, 14));
        g2d.setColor(new Color(220, 224, 230));
        String sub = "Semua domba telah habis!";
        int subW = g2d.getFontMetrics().stringWidth(sub);
        g2d.drawString(sub, cx + (cardW - subW) / 2, cy + 80);

        g2d.setFont(new Font("SansSerif", Font.BOLD, 18));
        g2d.setColor(new Color(255, 224, 102));
        String scoreText = "Skor Akhir: " + presenter.getScore();
        int scoreW = g2d.getFontMetrics().stringWidth(scoreText);
        g2d.drawString(scoreText, cx + (cardW - scoreW) / 2, cy + 112);
    }

    private void syncRestartButton(boolean visible) {
        if (restartButton == null) return;
        int btnW = 140;
        int btnH = 38;
        int bx = Math.max(0, (getWidth() - btnW) / 2);
        int by = Math.max(0, (getHeight() - 200) / 2 + 124);
        if (restartButton.getX() != bx || restartButton.getY() != by
                || restartButton.getWidth() != btnW || restartButton.getHeight() != btnH) {
            javax.swing.SwingUtilities.invokeLater(() -> restartButton.setBounds(bx, by, btnW, btnH));
        }
        if (restartButton.isVisible() != visible) {
            javax.swing.SwingUtilities.invokeLater(() -> restartButton.setVisible(visible));
        }
    }
}
