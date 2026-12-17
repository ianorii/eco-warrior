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

import presenter.GameView;
import presenter.contract.GamePresenterContract;

import model.GameConfig;
import model.Sheep;
import model.SpawnButtonState;
import model.TiledMap;
import model.Unit;
import model.UnitRole;
import model.VisualEffect;

import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.InputMap;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.event.ActionEvent;
import java.awt.event.HierarchyEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.Collections;
import java.util.List;

/**
 * Panel utama arena permainan pada sisi view (strict view tanpa logika game).
 * Bertugas mendelegasikan penggambaran peta dan HUD ke {@link MapRenderer} dan
 * {@link GameHudRenderer}, mengelola tombol overlay/dock spawn beserta interaksi
 * drag-and-drop unit ke tile, serta meneruskan input mouse dan hotkey ke presenter.
 */
public class GamePanel extends JPanel implements GameView {
    private static final String UI_BASE = "assets/image/UI Elements/UI Elements/"; // Direktori dasar aset UI

    private GamePresenterContract presenter;  // Kontrak presenter pengatur logika & render
    private TiledMap tiledMap;                 // Referensi peta (fallback jika presenter belum diset)
    private MapRenderer mapRenderer;           // Renderer peta di sisi view
    private GameHudRenderer hudRenderer;       // Renderer HUD scoring, Pause, & Game Over

    private SpriteButton pauseButton;          // Tombol pause di pojok kanan atas
    private SpriteButton resumeButton;         // Tombol lanjut pada overlay Pause
    private SpriteButton pauseRestartButton;   // Tombol restart pada overlay Pause
    private SpriteButton pauseMenuButton;      // Tombol kembali ke menu pada overlay Pause
    private SpriteSlider pauseVolumeSlider;    // Slider volume pada overlay Pause
    private SpriteButton pauseBgmToggleBtn;    // Tombol toggle BGM ON/OFF pada overlay Pause
    private SpriteButton restartButton;        // Tombol restart pada layar Game Over
    private SpriteButton gameOverMenuButton;   // Tombol kembali ke menu pada layar Game Over
    private SpawnAvatarButton warriorSpawnBtn; // Tombol manual spawn Warrior
    private SpawnAvatarButton monkSpawnBtn;    // Tombol manual spawn Monk
    private Timer hudAnimTimer;                // Timer repaint halus efek getar/kilau tombol
    private BufferedImage playIcon;            // Ikon play untuk tombol Resume/Restart
    private BufferedImage smallRedSqReg;
    private BufferedImage smallRedSqPres;
    private BufferedImage smallBlueSqReg;
    private BufferedImage smallBlueSqPres;

    // Penghitung FPS opsional untuk HUD
    private long fpsLastSampleNs = System.nanoTime();
    private int fpsFrameCount = 0;
    private int currentFps = 0;

    // State drag-and-drop penempatan unit dari tombol spawn ke tile map
    private static final int DRAG_THRESHOLD_PX = 6; // Jarak minimum seret mouse sebelum mode drag aktif
    private UnitRole pendingDragRole;               // Role unit yang tombolnya sedang ditekan
    private Point dragPressPoint;                   // Titik awal mouse ditekan relatif terhadap GamePanel
    private boolean isDraggingUnit = false;         // Penanda mode drag-and-drop unit sedang berlangsung
    private int dragCursorX = -1;                   // Posisi X kursor terkini saat drag-and-drop
    private int dragCursorY = -1;                   // Posisi Y kursor terkini saat drag-and-drop
    private UnitRole suppressClickRole;             // Penahan ActionEvent klik setelah drop selesai

    // State kursor hover pada tile peta permainan
    private boolean isCursorOverMap = false;        // True jika kursor sedang mengarah di area map
    private int hoverCol = -1;                      // Kolom tile yang sedang disorot kursor
    private int hoverRow = -1;                      // Baris tile yang sedang disorot kursor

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

        BufferedImage smallBlueReg   = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/SmallBlueRoundButton_Regular.png");
        BufferedImage smallBluePres  = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/SmallBlueRoundButton_Pressed.png");
        BufferedImage squareBlueReg  = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/SmallBlueSquareButton_Regular.png");
        BufferedImage squareBluePres = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/SmallBlueSquareButton_Pressed.png");
        BufferedImage blueReg        = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/BigBlueButton_Regular.png");
        BufferedImage bluePres       = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/BigBlueButton_Pressed.png");
        BufferedImage redReg         = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/BigRedButton_Regular.png");
        BufferedImage redPres        = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/BigRedButton_Pressed.png");
        smallBlueSqReg               = blueReg;
        smallBlueSqPres              = bluePres;
        smallRedSqReg                = redReg;
        smallRedSqPres               = redPres;
        BufferedImage barBase        = UiSpriteRenderer.loadImage(UI_BASE + "Bars/BigBar_Base.png");
        BufferedImage barFill        = UiSpriteRenderer.loadImage(UI_BASE + "Bars/BigBar_Fill.png");
        BufferedImage knobImg        = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/TinyRoundBlueButton.png");
        BufferedImage menuIcon       = UiSpriteRenderer.loadImage(UI_BASE + "Icons/Icon_09.png");
        playIcon                     = UiSpriteRenderer.loadImage(UI_BASE + "Icons/Icon_07.png");

        BufferedImage warriorAvatar  = UiSpriteRenderer.loadImage(
            GameConfig.get("game.warriorIcon", UI_BASE + "Human Avatars/Avatars_01.png")
        );
        BufferedImage monkAvatar     = UiSpriteRenderer.loadImage(
            GameConfig.get("game.monkIcon", UI_BASE + "Human Avatars/Avatars_04.png")
        );

        // Tombol Pause bulat di pojok kanan atas
        pauseButton = new SpriteButton(
            "", null, smallBlueReg, smallBluePres, true,
            GameHudRenderer.PAUSE_BTN_SIZE, GameHudRenderer.PAUSE_BTN_SIZE
        );
        pauseButton.setPauseSymbol(true);
        pauseButton.setToolTipText("Pause / Lanjut (SPACE)");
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
        pauseRestartButton = new SpriteButton("RESTART", null, blueReg, bluePres, false, 124, 46);
        pauseRestartButton.setFont(new Font("Monospaced", Font.BOLD, 14));
        pauseRestartButton.setFocusable(false);
        pauseRestartButton.setVisible(false);
        pauseRestartButton.addActionListener(e -> {
            if (presenter != null) {
                presenter.restartGame();
                requestFocusInWindow();
            }
        });
        add(pauseRestartButton);

        // Tombol Menu di layar Pause
        pauseMenuButton = new SpriteButton("MENU", menuIcon, redReg, redPres, false, 124, 46);
        pauseMenuButton.setFont(new Font("Monospaced", Font.BOLD, 14));
        pauseMenuButton.setFocusable(false);
        pauseMenuButton.setVisible(false);
        pauseMenuButton.addActionListener(e -> {
            if (presenter != null) {
                presenter.onBackToMenuClicked();
            }
        });
        add(pauseMenuButton);

        // Slider Volume di layar Pause
        pauseVolumeSlider = new SpriteSlider(barBase, barFill, knobImg, 210, 30);
        pauseVolumeSlider.setVisible(false);
        pauseVolumeSlider.setOnValueChanged(val -> {
            if (presenter != null) {
                presenter.onMasterVolumeChanged(val);
            }
        });
        add(pauseVolumeSlider);

        // Toggle BGM ON/OFF di layar Pause
        pauseBgmToggleBtn = new SpriteButton("ON", null, blueReg, bluePres, false, 92, 38);
        pauseBgmToggleBtn.setFont(new Font("Monospaced", Font.BOLD, 13));
        pauseBgmToggleBtn.setFocusable(false);
        pauseBgmToggleBtn.setVisible(false);
        pauseBgmToggleBtn.addActionListener(e -> {
            if (presenter != null) {
                presenter.onToggleBgmClicked();
                requestFocusInWindow();
            }
        });
        add(pauseBgmToggleBtn);

        // Tombol Restart di layar Game Over
        restartButton = new SpriteButton("RESTART", playIcon, blueReg, bluePres, false, 176, 54);
        restartButton.setFont(new Font("Monospaced", Font.BOLD, 16));
        restartButton.setFocusable(false);
        restartButton.setVisible(false);
        restartButton.addActionListener(e -> {
            if (presenter != null) {
                presenter.restartGame();
                requestFocusInWindow();
            }
        });
        add(restartButton);

        // Tombol Menu di layar Game Over
        gameOverMenuButton = new SpriteButton("MENU", menuIcon, redReg, redPres, false, 176, 54);
        gameOverMenuButton.setFont(new Font("Monospaced", Font.BOLD, 16));
        gameOverMenuButton.setFocusable(false);
        gameOverMenuButton.setVisible(false);
        gameOverMenuButton.addActionListener(e -> {
            if (presenter != null) {
                presenter.onBackToMenuClicked();
            }
        });
        add(gameOverMenuButton);

        // Dua tombol spawn manual (Warrior & Monk) di dock tengah bawah (klik atau drag & drop ke map)
        warriorSpawnBtn = new SpawnAvatarButton(
            "1", warriorAvatar, squareBlueReg, squareBluePres,
            hudRenderer.getNumberFontSheet(), GameHudRenderer.SPAWN_BTN_SIZE
        );
        warriorSpawnBtn.setFocusable(false);
        warriorSpawnBtn.addActionListener(e -> triggerSpawn(UnitRole.WARRIOR, false));
        attachSpawnDragHandler(warriorSpawnBtn, UnitRole.WARRIOR);
        add(warriorSpawnBtn);

        monkSpawnBtn = new SpawnAvatarButton(
            "2", monkAvatar, squareBlueReg, squareBluePres,
            hudRenderer.getNumberFontSheet(), GameHudRenderer.SPAWN_BTN_SIZE
        );
        monkSpawnBtn.setFocusable(false);
        monkSpawnBtn.addActionListener(e -> triggerSpawn(UnitRole.MONK, false));
        attachSpawnDragHandler(monkSpawnBtn, UnitRole.MONK);
        add(monkSpawnBtn);

        // Timer ringan (~30 FPS) untuk merefresh animasi tombol spawn (shake, hotkey press, ready flash)
        hudAnimTimer = new Timer(33, e -> {
            boolean animActive = (warriorSpawnBtn != null && warriorSpawnBtn.needsAnimationRepaint())
                || (monkSpawnBtn != null && monkSpawnBtn.needsAnimationRepaint());
            if (animActive) {
                repaint();
            }
        });
    }

    /**
     * Menyiapkan listener input keyboard & tap tile pada panel.
     * Strict view: tidak memproses logika game, hanya meneruskan event ke presenter.
     */
    private void initInputListener() {
        setFocusable(true);

        // Minta fokus & beri tahu presenter saat panel beralih tampil di layar (klik Play dari Menu)
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) {
                if (isShowing()) {
                    requestFocusInWindow();
                    if (hudAnimTimer != null && !hudAnimTimer.isRunning()) {
                        hudAnimTimer.start();
                    }
                    if (presenter != null) {
                        presenter.onViewShown();
                    }
                } else {
                    if (hudAnimTimer != null && hudAnimTimer.isRunning()) {
                        hudAnimTimer.stop();
                    }
                    if (presenter != null) {
                        presenter.onViewHidden();
                    }
                }
            }
        });

        // Minta fokus dan teruskan koordinat tile tap ke Presenter (konsumsi klik pada dock spawn)
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                if (presenter == null) return;
                if (!presenter.isPaused() && !presenter.isGameOver()
                        && hudRenderer != null
                        && hudRenderer.isPointInsideSpawnDock(e.getX(), e.getY(), getWidth(), getHeight())) {
                    return;
                }
                TiledMap map = (presenter.getModel() != null) ? presenter.getModel() : tiledMap;
                int tw = (map != null && map.getTileWidth() > 0) ? map.getTileWidth() : 32;
                int th = (map != null && map.getTileHeight() > 0) ? map.getTileHeight() : 32;
                int tileCol = Math.floorDiv(e.getX(), tw);
                int tileRow = Math.floorDiv(e.getY(), th);
                presenter.handleTileTap(tileCol, tileRow);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (isCursorOverMap || hoverCol >= 0 || hoverRow >= 0) {
                    isCursorOverMap = false;
                    hoverCol = -1;
                    hoverRow = -1;
                    repaint();
                }
            }
        });

        // Lacak pergerakan kursor di atas area map untuk menampilkan border panel (Cursor_04)
        addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                if (presenter == null || presenter.isPaused() || presenter.isGameOver()) {
                    if (isCursorOverMap) {
                        isCursorOverMap = false;
                        hoverCol = -1;
                        hoverRow = -1;
                        repaint();
                    }
                    return;
                }
                if (hudRenderer != null
                        && (hudRenderer.isPointInsideSpawnDock(e.getX(), e.getY(), getWidth(), getHeight())
                            || hudRenderer.isPointInsideHud(e.getX(), e.getY(), getWidth())
                            || hudRenderer.isPointInsideWaveHud(e.getX(), e.getY()))) {
                    if (isCursorOverMap) {
                        isCursorOverMap = false;
                        hoverCol = -1;
                        hoverRow = -1;
                        repaint();
                    }
                    return;
                }
                TiledMap map = (presenter.getModel() != null) ? presenter.getModel() : tiledMap;
                int tw = (map != null && map.getTileWidth() > 0) ? map.getTileWidth() : 32;
                int th = (map != null && map.getTileHeight() > 0) ? map.getTileHeight() : 32;
                int nextCol = Math.floorDiv(e.getX(), tw);
                int nextRow = Math.floorDiv(e.getY(), th);
                if (!isCursorOverMap || nextCol != hoverCol || nextRow != hoverRow) {
                    isCursorOverMap = true;
                    hoverCol = nextCol;
                    hoverRow = nextRow;
                    repaint();
                }
            }
        });

        // Key Bindings level window (Pause + Hotkey Spawn)
        bindKey("PAUSE_SPACE", KeyEvent.VK_SPACE);
        bindKey("PAUSE_ESC", KeyEvent.VK_ESCAPE);

        bindSpawnKey("SPAWN_WARRIOR_1", KeyEvent.VK_1, UnitRole.WARRIOR);
        bindSpawnKey("SPAWN_WARRIOR_NUM1", KeyEvent.VK_NUMPAD1, UnitRole.WARRIOR);
        bindSpawnKey("SPAWN_MONK_2", KeyEvent.VK_2, UnitRole.MONK);
        bindSpawnKey("SPAWN_MONK_NUM2", KeyEvent.VK_NUMPAD2, UnitRole.MONK);
    }

    /**
     * Mendaftarkan hotkey spawn unit (1 &amp; 2, termasuk numpad) pada InputMap/ActionMap level window.
     *
     * @param actionKey nama aksi unik pada InputMap dan ActionMap
     * @param keyCode   kode tombol keyboard (VK_1, VK_NUMPAD1, VK_2, VK_NUMPAD2)
     * @param role      peran unit yang akan di-spawn saat hotkey ditekan
     */
    private void bindSpawnKey(String actionKey, int keyCode, UnitRole role) {
        InputMap inputMap = getInputMap(WHEN_IN_FOCUSED_WINDOW);
        ActionMap actionMap = getActionMap();

        inputMap.put(KeyStroke.getKeyStroke(keyCode, 0, false), actionKey);
        actionMap.put(actionKey, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (presenter != null && isShowing() && !presenter.isPaused() && !presenter.isGameOver()) {
                    triggerSpawn(role, true);
                }
            }
        });
    }

    /**
     * Memasang listener mouse press/drag/release pada tombol spawn agar unit dapat
     * ditarik (drag and drop) langsung ke tile tertentu di map.
     *
     * @param btn  tombol spawn target (Warrior atau Monk)
     * @param role peran unit yang terkait dengan tombol tersebut
     */
    private void attachSpawnDragHandler(SpawnAvatarButton btn, UnitRole role) {
        MouseAdapter dragAdapter = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e)) return;
                pendingDragRole = role;
                dragPressPoint = SwingUtilities.convertPoint(btn, e.getPoint(), GamePanel.this);
                dragCursorX = dragPressPoint.x;
                dragCursorY = dragPressPoint.y;
                isDraggingUnit = false;
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (pendingDragRole != role || presenter == null || presenter.isPaused() || presenter.isGameOver()) {
                    return;
                }
                Point pt = SwingUtilities.convertPoint(btn, e.getPoint(), GamePanel.this);
                dragCursorX = pt.x;
                dragCursorY = pt.y;

                // Aktifkan mode drag hanya jika tombol siap dan kursor melewati ambang batas atau keluar area tombol
                if (!isDraggingUnit && isSpawnButtonReady(role)
                        && (pt.distance(dragPressPoint) >= DRAG_THRESHOLD_PX || !btn.contains(e.getPoint()))) {
                    isDraggingUnit = true;
                    setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                }
                if (isDraggingUnit) {
                    repaint();
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (pendingDragRole != role || !SwingUtilities.isLeftMouseButton(e)) return;
                boolean wasDragging = isDraggingUnit;
                Point releasePt = SwingUtilities.convertPoint(btn, e.getPoint(), GamePanel.this);
                clearDragState();

                if (wasDragging) {
                    // Cegah ActionListener klik biasa ikut terpanggil setelah aksi drag-and-drop dilepas
                    suppressClickRole = role;
                    SwingUtilities.invokeLater(() -> {
                        if (suppressClickRole == role) {
                            suppressClickRole = null;
                        }
                    });
                    if (presenter != null && !presenter.isPaused() && !presenter.isGameOver()) {
                        boolean insideDock = (hudRenderer != null)
                            && hudRenderer.isPointInsideSpawnDock(releasePt.x, releasePt.y, getWidth(), getHeight());
                        if (!insideDock) {
                            TiledMap map = (presenter.getModel() != null) ? presenter.getModel() : tiledMap;
                            int tw = (map != null && map.getTileWidth() > 0) ? map.getTileWidth() : 32;
                            int th = (map != null && map.getTileHeight() > 0) ? map.getTileHeight() : 32;
                            int tileCol = Math.floorDiv(releasePt.x, tw);
                            int tileRow = Math.floorDiv(releasePt.y, th);
                            boolean spawned = presenter.onSpawnPlayerAtTile(role, tileCol, tileRow);
                            if (!spawned) {
                                btn.triggerRejectShake();
                            }
                        }
                    }
                    requestFocusInWindow();
                    repaint();
                }
            }
        };
        btn.addMouseListener(dragAdapter);
        btn.addMouseMotionListener(dragAdapter);
    }

    /**
     * Memeriksa apakah tombol spawn untuk peran unit tertentu sedang aktif dan siap digunakan.
     *
     * @param role peran unit yang diperiksa
     * @return true jika status tombol dari presenter tersedia dan enabled
     */
    private boolean isSpawnButtonReady(UnitRole role) {
        if (presenter == null) return false;
        SpawnButtonState state = (role == UnitRole.MONK)
            ? presenter.getMonkSpawnState()
            : presenter.getWarriorSpawnState();
        return state != null && state.isEnabled();
    }

    /**
     * Mereset seluruh state drag-and-drop spawn unit dan mengembalikan kursor default.
     */
    private void clearDragState() {
        pendingDragRole = null;
        dragPressPoint = null;
        isDraggingUnit = false;
        setCursor(Cursor.getDefaultCursor());
    }

    /**
     * Memicu aksi spawn default melalui klik tombol atau hotkey, sekaligus memberi
     * feedback animasi tekan/tolak pada tombol terkait.
     *
     * @param role       peran unit yang akan di-spawn
     * @param fromHotkey true jika dipicu dari penekanan hotkey keyboard
     */
    private void triggerSpawn(UnitRole role, boolean fromHotkey) {
        if (presenter == null) return;
        if (!fromHotkey && suppressClickRole == role) {
            suppressClickRole = null;
            return;
        }
        SpawnAvatarButton btn = (role == UnitRole.MONK) ? monkSpawnBtn : warriorSpawnBtn;
        if (fromHotkey && btn != null) {
            btn.triggerHotkeyPress();
        }
        boolean spawned = (role == UnitRole.MONK)
            ? presenter.onSpawnMonkClicked()
            : presenter.onSpawnWarriorClicked();
        if (!spawned && btn != null) {
            btn.triggerRejectShake();
        }
        requestFocusInWindow();
    }

    /**
     * Mendaftarkan binding tombol keyboard umum (misalnya P / ESC) pada level window.
     *
     * @param actionKey nama aksi unik pada InputMap dan ActionMap
     * @param keyCode   kode tombol keyboard yang didaftarkan
     */
    private void bindKey(String actionKey, int keyCode) {
        InputMap inputMap = getInputMap(WHEN_IN_FOCUSED_WINDOW);
        ActionMap actionMap = getActionMap();

        inputMap.put(KeyStroke.getKeyStroke(keyCode, 0, false), actionKey);
        actionMap.put(actionKey, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                // Tombol ESC membatalkan drag-and-drop unit yang sedang berjalan sebelum meneruskan ke pause
                if (keyCode == KeyEvent.VK_ESCAPE && isDraggingUnit) {
                    clearDragState();
                    repaint();
                    return;
                }
                if (presenter != null && isShowing()) {
                    presenter.handleKeyPressed(keyCode);
                }
            }
        });
    }

    /**
     * Menyambungkan presenter ke view serta menyesuaikan ukuran panel dengan ukuran peta model.
     *
     * @param presenter kontrak presenter permainan
     */
    @Override
    public void setPresenter(GamePresenterContract presenter) {
        this.presenter = presenter;
        this.mapRenderer = null;
        if (presenter != null && presenter.getModel() != null) {
            TiledMap map = presenter.getModel();
            setPreferredSize(new Dimension(map.getScreenWidth(), map.getScreenHeight()));
        }
    }

    /**
     * Meminta penjadwalan gambar ulang panel untuk menampilkan frame permainan terbaru.
     */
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
        List<VisualEffect> effects = (presenter != null) ? presenter.getEffects() : Collections.emptyList();
        List<Sheep> sheep = (presenter != null) ? presenter.getSheep() : Collections.emptyList();
        List<Unit> units = (presenter != null) ? presenter.getUnits() : Collections.emptyList();

        mapRenderer.draw(g2d, units, sheep, effects);

        if (presenter != null) {
            boolean paused = presenter.isPaused();
            boolean gameOver = presenter.isGameOver();
            if (paused || gameOver) {
                if (isDraggingUnit || pendingDragRole != null) {
                    clearDragState();
                }
            } else if (isDraggingUnit && pendingDragRole != null && hudRenderer != null) {
                int tw = (map.getTileWidth() > 0) ? map.getTileWidth() : 32;
                int th = (map.getTileHeight() > 0) ? map.getTileHeight() : 32;
                int hoverCol = Math.floorDiv(dragCursorX, tw);
                int hoverRow = Math.floorDiv(dragCursorY, th);
                boolean insideDock = hudRenderer.isPointInsideSpawnDock(dragCursorX, dragCursorY, getWidth(), getHeight());
                boolean validDrop = !insideDock && presenter.canDropPlayerAt(pendingDragRole, hoverCol, hoverRow);
                hudRenderer.drawDragSpawnPreview(g2d, pendingDragRole, hoverCol, hoverRow, tw, th, validDrop);
            } else if (isCursorOverMap && hoverCol >= 0 && hoverRow >= 0 && hudRenderer != null) {
                int tw = (map.getTileWidth() > 0) ? map.getTileWidth() : 32;
                int th = (map.getTileHeight() > 0) ? map.getTileHeight() : 32;
                boolean interactive = presenter.isTappableTile(hoverCol, hoverRow);
                hudRenderer.drawTileCursorBorder(g2d, hoverCol, hoverRow, tw, th, interactive);
            }
            syncSpawnButtonsState();
            drawHud(g2d);
            if (!paused && !gameOver && hudRenderer != null) {
                hudRenderer.drawSpawnDock(
                    g2d, getWidth(), getHeight(),
                    presenter.getPlayerUnitCount(),
                    presenter.getPlayerMaxCount()
                );
            }
            syncOverlayButtons(paused, gameOver);

            if (gameOver) {
                drawGameOverOverlay(g2d);
            } else if (paused) {
                drawPauseOverlay(g2d);
            }

            if (presenter.isShowFps()) {
                drawFpsCounter(g2d);
            }
        }
    }

    private void drawFpsCounter(Graphics2D g2d) {
        fpsFrameCount++;
        long now = System.nanoTime();
        if (now - fpsLastSampleNs >= 1_000_000_000L) {
            currentFps = fpsFrameCount;
            fpsFrameCount = 0;
            fpsLastSampleNs = now;
        }
        g2d.setFont(new Font("Monospaced", Font.BOLD, 13));
        g2d.setColor(new java.awt.Color(242, 201, 76));
        g2d.drawString("FPS: " + currentFps, 14, 22);
    }

    /**
     * Menyelaraskan snapshot state tombol spawn Warrior dan Monk dari presenter.
     */
    private void syncSpawnButtonsState() {
        if (presenter == null) return;
        boolean atCap = presenter.getPlayerUnitCount() >= presenter.getPlayerMaxCount();
        if (warriorSpawnBtn != null) {
            warriorSpawnBtn.syncState(presenter.getWarriorSpawnState(), atCap);
        }
        if (monkSpawnBtn != null) {
            monkSpawnBtn.syncState(presenter.getMonkSpawnState(), atCap);
        }
    }

    /**
     * Menggambar panel HUD ringkas (skor, jumlah domba, dan status kubu).
     *
     * @param g2d objek grafis tujuan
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
        hudRenderer.drawWaveHud(g2d, presenter.getCurrentWave(), presenter.getWaveProgress());
        if (presenter.isWaveBannerActive() && !presenter.isPaused() && !presenter.isGameOver()) {
            hudRenderer.drawWaveBanner(g2d, getWidth(), presenter.getCurrentWave());
        }
    }

    /**
     * Menggambar layar jeda permainan (Pause) di tengah layar.
     *
     * @param g2d objek grafis tujuan
     */
    private void drawPauseOverlay(Graphics2D g2d) {
        if (hudRenderer == null || presenter == null) return;
        hudRenderer.drawPauseOverlay(g2d, getWidth(), getHeight(), presenter.getScore(), presenter.getMasterVolume());
    }

    /**
     * Menggambar layar Game Over beserta skor akhir ketika semua domba habis.
     *
     * @param g2d objek grafis tujuan
     */
    private void drawGameOverOverlay(Graphics2D g2d) {
        if (hudRenderer == null || presenter == null) return;
        hudRenderer.drawGameOverOverlay(
            g2d, getWidth(), getHeight(),
            presenter.getScore(),
            presenter.getGameOverReason(),
            presenter.getFireCount(),
            presenter.getDestroyerCount(),
            presenter.getSessionAchievement()
        );
    }

    /**
     * Menyelaraskan posisi dan visibilitas tombol overlay Pause, dock spawn, dan Game Over.
     *
     * @param paused   true jika permainan sedang dijeda
     * @param gameOver true jika permainan sudah berakhir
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

        // Dua tombol spawn di tengah bawah (tampil hanya saat permainan aktif berjalan)
        if (hudRenderer != null) {
            int spawnY = hudRenderer.getSpawnButtonY(panelH);
            int btnSz = GameHudRenderer.SPAWN_BTN_SIZE;
            boolean showDock = !paused && !gameOver;
            syncButtonBoundsAndVisibility(warriorSpawnBtn, hudRenderer.getWarriorButtonX(panelW), spawnY, btnSz, btnSz, showDock);
            syncButtonBoundsAndVisibility(monkSpawnBtn, hudRenderer.getMonkButtonX(panelW), spawnY, btnSz, btnSz, showDock);
        }

        // Kontrol & Tombol pada overlay Pause
        int pauseCx = (panelW - GameHudRenderer.PAUSE_CARD_W) / 2;
        int pauseCy = (panelH - GameHudRenderer.PAUSE_CARD_H) / 2 - 6;
        boolean showPauseControls = paused && !gameOver;

        if (pauseVolumeSlider != null) {
            if (presenter != null && showPauseControls) {
                pauseVolumeSlider.setValue(presenter.getMasterVolume());
            }
            int sliderX = Math.max(0, pauseCx + GameHudRenderer.PAUSE_CARD_W - 242);
            int sliderY = Math.max(0, pauseCy + 130);
            syncComponentBoundsAndVisibility(pauseVolumeSlider, sliderX, sliderY, 210, 30, showPauseControls);
        }

        if (pauseBgmToggleBtn != null) {
            if (presenter != null && showPauseControls) {
                boolean bgmOn = presenter.isBgmEnabled();
                pauseBgmToggleBtn.setText(bgmOn ? "ON" : "OFF");
                pauseBgmToggleBtn.setBackgroundSprites(
                    bgmOn ? smallBlueSqReg : smallRedSqReg,
                    bgmOn ? smallBlueSqPres : smallRedSqPres
                );
            }
            int bgmX = Math.max(0, pauseCx + GameHudRenderer.PAUSE_CARD_W - 126);
            int bgmY = Math.max(0, pauseCy + 174);
            syncButtonBoundsAndVisibility(pauseBgmToggleBtn, bgmX, bgmY, 92, 38, showPauseControls);
        }

        int pauseBtnY = Math.max(0, pauseCy + 242);
        int gap = 10;
        int pauseBtnW = 124;
        int pauseBtnH = 46;
        int startX = (panelW - (pauseBtnW * 3 + gap * 2)) / 2;
        syncButtonBoundsAndVisibility(resumeButton, Math.max(0, startX), pauseBtnY, pauseBtnW, pauseBtnH, showPauseControls);
        syncButtonBoundsAndVisibility(pauseRestartButton, Math.max(0, startX + pauseBtnW + gap), pauseBtnY, pauseBtnW, pauseBtnH, showPauseControls);
        syncButtonBoundsAndVisibility(pauseMenuButton, Math.max(0, startX + (pauseBtnW + gap) * 2), pauseBtnY, pauseBtnW, pauseBtnH, showPauseControls);

        // Tombol Restart & Menu pada overlay Game Over
        int goBtnW = 176;
        int goBtnH = 54;
        int goGap = 18;
        int goStartX = Math.max(0, (panelW - (goBtnW * 2 + goGap)) / 2);
        int goCy = (panelH - GameHudRenderer.GAMEOVER_CARD_H) / 2 - 6;
        int goBy = Math.max(0, goCy + 242);
        syncButtonBoundsAndVisibility(restartButton, goStartX, goBy, goBtnW, goBtnH, gameOver);
        syncButtonBoundsAndVisibility(gameOverMenuButton, goStartX + goBtnW + goGap, goBy, goBtnW, goBtnH, gameOver);
    }

    private void syncComponentBoundsAndVisibility(java.awt.Component comp, int x, int y, int w, int h, boolean visible) {
        if (comp == null) return;
        if (comp.getX() != x || comp.getY() != y || comp.getWidth() != w || comp.getHeight() != h) {
            SwingUtilities.invokeLater(() -> comp.setBounds(x, y, w, h));
        }
        if (comp.isVisible() != visible) {
            SwingUtilities.invokeLater(() -> comp.setVisible(visible));
        }
    }

    /**
     * Memperbarui bounds dan visibilitas tombol secara aman di EDT hanya saat nilai berubah
     * agar tidak memicu siklus layout/paint berulang selama {@code paintComponent}.
     *
     * @param btn     komponen tombol target
     * @param x       posisi X baru
     * @param y       posisi Y baru
     * @param w       lebar baru
     * @param h       tinggi baru
     * @param visible status visibilitas target
     */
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
