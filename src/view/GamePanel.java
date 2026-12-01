/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : GamePanel.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Class panel untuk menampilkan dan menggambar peta serta
             karakter permainan pada layar (strict view, tanpa logika permainan).
             Meneruskan input keyboard, tap, dan kontrol jeda ke presenter.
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
import javax.swing.SwingUtilities;

import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.HierarchyEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.Collections;
import java.util.List;

public class GamePanel extends JPanel implements GameView {
    private static final String UI_BASE = "assets/image/UI Elements/UI Elements/";

    private GameContract.Presenter presenter;  // Kontrak presenter pengatur logika & render
    private TiledMap tiledMap;                 // Referensi peta (fallback jika presenter belum diset)
    private MapRenderer mapRenderer;           // Renderer peta di sisi view
    private GameHudRenderer hudRenderer;       // Renderer HUD scoring, Pause, & Game Over

    private SpriteButton pauseButton;          // Tombol pause di pojok kanan atas
    private SpriteButton resumeButton;         // Tombol lanjut pada overlay Pause
    private SpriteButton pauseRestartButton;   // Tombol restart pada overlay Pause
    private SpriteButton restartButton;        // Tombol restart pada layar Game Over
    private BufferedImage playIcon;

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
     * Menyiapkan HUD renderer dan tombol bergambar sprite (Pause, Resume, dan Restart).
     */
    private void initUiOverlay() {
        setLayout(null);
        hudRenderer = new GameHudRenderer();

        BufferedImage smallBlueReg  = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/SmallBlueRoundButton_Regular.png");
        BufferedImage smallBluePres = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/SmallBlueRoundButton_Pressed.png");
        BufferedImage blueReg       = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/BigBlueButton_Regular.png");
        BufferedImage bluePres      = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/BigBlueButton_Pressed.png");
        BufferedImage redReg        = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/BigRedButton_Regular.png");
        BufferedImage redPres       = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/BigRedButton_Pressed.png");
        playIcon                    = UiSpriteRenderer.loadImage(UI_BASE + "Icons/Icon_07.png");

        // Tombol Pause bulat di pojok kanan atas
        pauseButton = new SpriteButton(
            "", null, smallBlueReg, smallBluePres, true,
            GameHudRenderer.PAUSE_BTN_SIZE, GameHudRenderer.PAUSE_BTN_SIZE
        );
        pauseButton.setPauseSymbol(true);
        pauseButton.setToolTipText("Pause / Lanjut (P atau ESC)");
        pauseButton.setFocusable(false);
        pauseButton.addActionListener(e -> {
            if (presenter != null) {
                presenter.togglePause();
                requestFocusInWindow();
            }
        });
        add(pauseButton);

        // Tombol Resume di layar Pause
        resumeButton = new SpriteButton("RESUME", playIcon, blueReg, bluePres, false, 152, 48);
        resumeButton.setFont(new Font("Monospaced", Font.BOLD, 16));
        resumeButton.setFocusable(false);
        resumeButton.setVisible(false);
        resumeButton.addActionListener(e -> {
            if (presenter != null) {
                presenter.resumeGame();
                requestFocusInWindow();
            }
        });
        add(resumeButton);

        // Tombol Restart di layar Pause
        pauseRestartButton = new SpriteButton("RESTART", null, redReg, redPres, false, 152, 48);
        pauseRestartButton.setFont(new Font("Monospaced", Font.BOLD, 16));
        pauseRestartButton.setFocusable(false);
        pauseRestartButton.setVisible(false);
        pauseRestartButton.addActionListener(e -> {
            if (presenter != null) {
                presenter.restartGame();
                requestFocusInWindow();
            }
        });
        add(pauseRestartButton);

        // Tombol Restart di layar Game Over
        restartButton = new SpriteButton("RESTART", playIcon, blueReg, bluePres, false, 184, 56);
        restartButton.setFocusable(false);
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
        bindKey("PAUSE_P", KeyEvent.VK_P, false);
        bindKey("PAUSE_ESC", KeyEvent.VK_ESCAPE, false);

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
        this.mapRenderer = null;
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
        this.mapRenderer = null;
        if (tiledMap != null) {
            setPreferredSize(new Dimension(tiledMap.getScreenWidth(), tiledMap.getScreenHeight()));
        }
    }

    @Override
    public void refresh() {
        repaint();
    }

    /**
     * Method yang dipanggil otomatis saat panel digambar ulang.
     * View mengambil state model lalu mendelegasikan penggambaran ke MapRenderer dan GameHudRenderer.
     *
     * @param g objek grafis dari sistem
     */
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        TiledMap map = (presenter != null) ? presenter.getModel() : tiledMap;
        if (map == null) return;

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
            boolean paused = presenter.isPaused();
            boolean gameOver = presenter.isGameOver();
            syncOverlayButtons(paused, gameOver);

            if (gameOver) {
                drawGameOverOverlay(g2d);
            } else if (paused) {
                drawPauseOverlay(g2d);
            }
        }
    }

    /**
     * Menggambar panel HUD ringkas (skor, jumlah domba, dan status kubu).
     */
    private void drawHud(Graphics2D g2d) {
        if (hudRenderer == null || presenter == null) return;
        hudRenderer.drawHud(
            g2d,
            getWidth(),
            presenter.getScore(),
            presenter.getActiveSheepCount(),
            presenter.getBurningSheepCount(),
            presenter.getPlayerUnitCount(),
            presenter.getEnemyCount()
        );
    }

    /**
     * Menggambar layar jeda permainan (Pause) di tengah layar.
     */
    private void drawPauseOverlay(Graphics2D g2d) {
        if (hudRenderer == null || presenter == null) return;
        hudRenderer.drawPauseOverlay(g2d, getWidth(), getHeight(), presenter.getScore());
    }

    /**
     * Menggambar layar Game Over beserta skor akhir ketika semua domba habis.
     */
    private void drawGameOverOverlay(Graphics2D g2d) {
        if (hudRenderer == null || presenter == null) return;
        hudRenderer.drawGameOverOverlay(g2d, getWidth(), getHeight(), presenter.getScore());
    }

    /**
     * Menyelaraskan posisi dan visibilitas tombol overlay Pause dan Game Over.
     */
    private void syncOverlayButtons(boolean paused, boolean gameOver) {
        int panelW = getWidth();
        int panelH = getHeight();

        // Tombol Pause bulat di pojok kanan atas
        if (pauseButton != null) {
            int px = Math.max(0, panelW - GameHudRenderer.HUD_MARGIN - GameHudRenderer.PAUSE_BTN_SIZE);
            int py = GameHudRenderer.HUD_Y + 4;
            int pSize = GameHudRenderer.PAUSE_BTN_SIZE;
            boolean showPauseBtn = !gameOver;

            pauseButton.setPauseSymbol(!paused);
            pauseButton.setIconImg(paused ? playIcon : null);
            syncButtonBoundsAndVisibility(pauseButton, px, py, pSize, pSize, showPauseBtn);
        }

        // Tombol Resume & Restart pada overlay Pause
        int pauseCy = (panelH - GameHudRenderer.PAUSE_CARD_H) / 2 - 6;
        int pauseBtnY = Math.max(0, pauseCy + 144);
        int gap = 16;
        int pauseBtnW = 152;
        int pauseBtnH = 48;
        int startX = (panelW - (pauseBtnW * 2 + gap)) / 2;
        syncButtonBoundsAndVisibility(resumeButton, Math.max(0, startX), pauseBtnY, pauseBtnW, pauseBtnH, paused && !gameOver);
        syncButtonBoundsAndVisibility(pauseRestartButton, Math.max(0, startX + pauseBtnW + gap), pauseBtnY, pauseBtnW, pauseBtnH, paused && !gameOver);

        // Tombol Restart pada overlay Game Over
        int goBtnW = 184;
        int goBtnH = 56;
        int goBx = Math.max(0, (panelW - goBtnW) / 2);
        int goCy = (panelH - GameHudRenderer.GAMEOVER_CARD_H) / 2 - 6;
        int goBy = Math.max(0, goCy + 178);
        syncButtonBoundsAndVisibility(restartButton, goBx, goBy, goBtnW, goBtnH, gameOver);
    }

    private void syncButtonBoundsAndVisibility(JButton btn, int x, int y, int w, int h, boolean visible) {
        if (btn == null) return;
        if (btn.getX() != x || btn.getY() != y || btn.getWidth() != w || btn.getHeight() != h) {
            SwingUtilities.invokeLater(() -> btn.setBounds(x, y, w, h));
        }
        if (btn.isVisible() != visible) {
            SwingUtilities.invokeLater(() -> btn.setVisible(visible));
        }
    }
}
