/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : SettingPanel.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Class panel untuk menampilkan halaman pengaturan (setting)
             dengan aset UI Eco Warrior (WoodTable, BigRibbons, SpriteSlider, SpriteButton).
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package view;

import model.GameConfig;
import presenter.contract.SettingPresenterContract;
import view.contract.SettingViewContract;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import java.awt.event.HierarchyEvent;
import java.awt.image.BufferedImage;

/**
 * Panel halaman pengaturan (Setting) pada sisi view (strict passive view).
 */
public class SettingPanel extends JPanel implements SettingViewContract {
    private static final String UI_BASE = "assets/image/UI Elements/UI Elements/";
    private static final Color CARD_INNER_BG = new Color(30, 40, 50, 238);
    private static final Color CARD_BORDER = new Color(18, 24, 32);
    private static final Color LABEL_GOLD = new Color(242, 201, 76);
    private static final Color LABEL_CREAM = new Color(236, 241, 246);

    private SettingPresenterContract presenter;

    private MenuBackdropRenderer backdropRenderer;
    private Timer backdropTimer;

    private BufferedImage woodTableSheet;
    private BufferedImage bigRibbonsSheet;
    private BufferedImage fontSetSheet;
    private BufferedImage barBaseSheet;
    private BufferedImage barFillSheet;
    private BufferedImage knobSheet;
    private BufferedImage bigBlueReg;
    private BufferedImage bigBluePres;
    private BufferedImage bigRedReg;
    private BufferedImage bigRedPres;
    private BufferedImage smallBlueSqReg;
    private BufferedImage smallBlueSqPres;
    private BufferedImage smallRedSqReg;
    private BufferedImage smallRedSqPres;
    private BufferedImage backIcon;

    private SpriteSlider masterSlider;
    private SpriteSlider bgmSlider;
    private SpriteSlider sfxSlider;
    private JLabel masterValLabel;
    private JLabel bgmValLabel;
    private JLabel sfxValLabel;

    private SpriteButton bgmToggleBtn;
    private SpriteButton sfxToggleBtn;
    private SpriteButton fpsToggleBtn;
    private SpriteButton resetScoreBtn;
    private SpriteButton charactersBtn;
    private SpriteButton backBtn;
    private JLabel statusLabel;

    public SettingPanel() {
        loadUiAssets();
        initBackdrop();
        initComponents();
    }

    @Override
    public void setPresenter(SettingPresenterContract presenter) {
        this.presenter = presenter;
    }

    @Override
    public void renderSettings(int masterVol, int bgmVol, int sfxVol,
                               boolean bgmOn, boolean sfxOn, boolean showFps) {
        if (masterSlider != null) masterSlider.setValue(masterVol);
        if (bgmSlider != null) bgmSlider.setValue(bgmVol);
        if (sfxSlider != null) sfxSlider.setValue(sfxVol);

        if (masterValLabel != null) masterValLabel.setText(masterVol + "%");
        if (bgmValLabel != null) bgmValLabel.setText(bgmVol + "%");
        if (sfxValLabel != null) sfxValLabel.setText(sfxVol + "%");

        updateToggleVisual(bgmToggleBtn, bgmOn);
        updateToggleVisual(sfxToggleBtn, sfxOn);
        updateToggleVisual(fpsToggleBtn, showFps);
        repaint();
    }

    @Override
    public void showStatusMessage(String message) {
        if (statusLabel != null) {
            statusLabel.setText(message != null ? message : "");
        }
    }

    private void updateToggleVisual(SpriteButton btn, boolean enabled) {
        if (btn == null) return;
        btn.setText(enabled ? "ON" : "OFF");
        btn.setBackgroundSprites(
            enabled ? bigBlueReg : bigRedReg,
            enabled ? bigBluePres : bigRedPres
        );
    }

    private void loadUiAssets() {
        woodTableSheet  = UiSpriteRenderer.loadImage(UI_BASE + "Wood Table/WoodTable.png");
        bigRibbonsSheet = UiSpriteRenderer.loadImage(UI_BASE + "Ribbons/BigRibbons.png");
        fontSetSheet    = UiSpriteRenderer.loadImage(UI_BASE + "FontSet/Gemini_Generated_Image_rhxcfjrhxcfjrhxc.png");
        barBaseSheet    = UiSpriteRenderer.loadImage(UI_BASE + "Bars/BigBar_Base.png");
        barFillSheet    = UiSpriteRenderer.loadImage(UI_BASE + "Bars/BigBar_Fill.png");
        knobSheet       = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/TinyRoundBlueButton.png");

        bigBlueReg      = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/BigBlueButton_Regular.png");
        bigBluePres     = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/BigBlueButton_Pressed.png");
        bigRedReg       = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/BigRedButton_Regular.png");
        bigRedPres      = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/BigRedButton_Pressed.png");
        smallBlueSqReg  = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/SmallBlueSquareButton_Regular.png");
        smallBlueSqPres = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/SmallBlueSquareButton_Pressed.png");
        smallRedSqReg   = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/SmallRedSquareButton_Regular.png");
        smallRedSqPres  = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/SmallRedSquareButton_Pressed.png");
        backIcon        = UiSpriteRenderer.loadImage(UI_BASE + "Icons/Icon_09.png");
    }

    private void initBackdrop() {
        backdropRenderer = new MenuBackdropRenderer();
        backdropTimer = new Timer(100, e -> {
            if (backdropRenderer != null && isShowing()) {
                backdropRenderer.updateAnimation();
                repaint();
            }
        });
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) {
                if (isShowing()) {
                    backdropTimer.start();
                    if (presenter != null) {
                        presenter.onViewShown();
                    }
                } else {
                    backdropTimer.stop();
                }
            }
        });
    }

    private void initComponents() {
        int width = GameConfig.getInt("game.width", 1024);
        int height = GameConfig.getInt("game.height", 768);
        setPreferredSize(new Dimension(width, height));
        setLayout(new GridBagLayout());

        BufferedImage bakedRibbon = UiSpriteRenderer.buildThreeSliceRibbonImage(bigRibbonsSheet, 0, 340, 56);

        JPanel cardPanel = new JPanel() {
            private BufferedImage bakedFrame;

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();
                if (woodTableSheet != null && (bakedFrame == null || bakedFrame.getWidth() != w || bakedFrame.getHeight() != h)) {
                    bakedFrame = UiSpriteRenderer.buildNineSlice7x7Image(woodTableSheet, w, h, 0.45f);
                }
                if (bakedFrame != null) {
                    g2d.drawImage(bakedFrame, 0, 22, w, h - 22, null);
                }
                g2d.setColor(CARD_INNER_BG);
                g2d.fillRoundRect(16, 38, w - 32, h - 78, 8, 8);
                g2d.setColor(CARD_BORDER);
                g2d.drawRoundRect(16, 38, w - 33, h - 79, 8, 8);

                if (bakedRibbon != null) {
                    int rx = (w - bakedRibbon.getWidth()) / 2;
                    g2d.drawImage(bakedRibbon, rx, 2, null);
                }
                if (fontSetSheet != null) {
                    UiSpriteRenderer.drawBitmapText(g2d, fontSetSheet, "SETTINGS", w / 2, 11, 26, 2);
                }
                g2d.dispose();
            }
        };
        cardPanel.setOpaque(false);
        cardPanel.setPreferredSize(new Dimension(620, 520));
        cardPanel.setLayout(new BoxLayout(cardPanel, BoxLayout.Y_AXIS));
        cardPanel.setBorder(BorderFactory.createEmptyBorder(72, 42, 34, 42));

        // Sliders
        masterValLabel = createValueLabel();
        masterSlider = new SpriteSlider(barBaseSheet, barFillSheet, knobSheet, 260, 32);
        masterSlider.setOnValueChanged(val -> {
            if (presenter != null) presenter.onMasterVolumeChanged(val);
        });
        cardPanel.add(createSliderRow("Master Volume", masterSlider, masterValLabel));
        cardPanel.add(Box.createRigidArea(new Dimension(0, 12)));

        bgmValLabel = createValueLabel();
        bgmSlider = new SpriteSlider(barBaseSheet, barFillSheet, knobSheet, 260, 32);
        bgmSlider.setOnValueChanged(val -> {
            if (presenter != null) presenter.onBgmVolumeChanged(val);
        });
        cardPanel.add(createSliderRow("BGM Volume", bgmSlider, bgmValLabel));
        cardPanel.add(Box.createRigidArea(new Dimension(0, 12)));

        sfxValLabel = createValueLabel();
        sfxSlider = new SpriteSlider(barBaseSheet, barFillSheet, knobSheet, 260, 32);
        sfxSlider.setOnValueChanged(val -> {
            if (presenter != null) presenter.onSfxVolumeChanged(val);
        });
        cardPanel.add(createSliderRow("SFX Volume", sfxSlider, sfxValLabel));
        cardPanel.add(Box.createRigidArea(new Dimension(0, 18)));

        // Toggles
        bgmToggleBtn = new SpriteButton("ON", null, bigBlueReg, bigBluePres, false, 96, 42);
        bgmToggleBtn.setFont(new Font("Monospaced", Font.BOLD, 14));
        bgmToggleBtn.addActionListener(e -> {
            if (presenter != null) presenter.onToggleBgm();
        });
        cardPanel.add(createToggleRow("Backsound (BGM)", bgmToggleBtn));
        cardPanel.add(Box.createRigidArea(new Dimension(0, 10)));

        sfxToggleBtn = new SpriteButton("ON", null, bigBlueReg, bigBluePres, false, 96, 42);
        sfxToggleBtn.setFont(new Font("Monospaced", Font.BOLD, 14));
        sfxToggleBtn.addActionListener(e -> {
            if (presenter != null) presenter.onToggleSfx();
        });
        cardPanel.add(createToggleRow("Sound Effect (SFX)", sfxToggleBtn));
        cardPanel.add(Box.createRigidArea(new Dimension(0, 10)));

        fpsToggleBtn = new SpriteButton("OFF", null, bigRedReg, bigRedPres, false, 96, 42);
        fpsToggleBtn.setFont(new Font("Monospaced", Font.BOLD, 14));
        fpsToggleBtn.addActionListener(e -> {
            if (presenter != null) presenter.onToggleShowFps();
        });
        cardPanel.add(createToggleRow("Tampilkan FPS", fpsToggleBtn));
        cardPanel.add(Box.createRigidArea(new Dimension(0, 14)));

        statusLabel = new JLabel("", SwingConstants.CENTER);
        statusLabel.setForeground(LABEL_GOLD);
        statusLabel.setFont(new Font("Monospaced", Font.BOLD, 13));
        statusLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        cardPanel.add(statusLabel);
        cardPanel.add(Box.createVerticalGlue());

        // Bottom Buttons: RESET SCORE, KARAKTER & BACK
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        btnRow.setOpaque(false);
        btnRow.setAlignmentX(Component.CENTER_ALIGNMENT);

        resetScoreBtn = new SpriteButton("RESET SCORE", null, bigRedReg, bigRedPres, false, 176, 54);
        resetScoreBtn.setFont(new Font("Monospaced", Font.BOLD, 14));
        resetScoreBtn.addActionListener(e -> {
            int res = JOptionPane.showConfirmDialog(
                SettingPanel.this,
                "Hapus seluruh data skor di database?",
                "Konfirmasi Reset Score",
                JOptionPane.YES_NO_OPTION
            );
            if (res == JOptionPane.YES_OPTION && presenter != null) {
                presenter.onResetScoresClicked();
            }
        });

        charactersBtn = new SpriteButton("KARAKTER", null, bigBlueReg, bigBluePres, false, 156, 54);
        charactersBtn.setFont(new Font("Monospaced", Font.BOLD, 15));
        charactersBtn.addActionListener(e -> {
            if (presenter != null) presenter.onCharactersClicked();
        });

        backBtn = new SpriteButton("BACK", backIcon, bigBlueReg, bigBluePres, false, 156, 54);
        backBtn.setFont(new Font("Monospaced", Font.BOLD, 15));
        backBtn.addActionListener(e -> {
            if (presenter != null) presenter.onBackClicked();
        });

        btnRow.add(resetScoreBtn);
        btnRow.add(charactersBtn);
        btnRow.add(backBtn);
        cardPanel.add(btnRow);

        add(cardPanel);
    }

    private JLabel createValueLabel() {
        JLabel lbl = new JLabel("80%", SwingConstants.RIGHT);
        lbl.setForeground(LABEL_GOLD);
        lbl.setFont(new Font("Monospaced", Font.BOLD, 14));
        lbl.setPreferredSize(new Dimension(48, 28));
        return lbl;
    }

    private JPanel createSliderRow(String title, SpriteSlider slider, JLabel valLabel) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(540, 38));

        JLabel titleLbl = new JLabel(title);
        titleLbl.setForeground(LABEL_CREAM);
        titleLbl.setFont(new Font("Monospaced", Font.BOLD, 15));
        titleLbl.setPreferredSize(new Dimension(180, 32));

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        right.setOpaque(false);
        right.add(slider);
        right.add(valLabel);

        row.add(titleLbl, BorderLayout.WEST);
        row.add(right, BorderLayout.EAST);
        return row;
    }

    private JPanel createToggleRow(String title, SpriteButton toggleBtn) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(540, 44));

        JLabel titleLbl = new JLabel(title);
        titleLbl.setForeground(LABEL_CREAM);
        titleLbl.setFont(new Font("Monospaced", Font.BOLD, 15));

        row.add(titleLbl, BorderLayout.WEST);
        row.add(toggleBtn, BorderLayout.EAST);
        return row;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (backdropRenderer != null) {
            Graphics2D g2d = (Graphics2D) g.create();
            backdropRenderer.draw(g2d, getWidth(), getHeight());
            g2d.dispose();
        }
    }
}
