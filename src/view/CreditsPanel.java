/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : CreditsPanel.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Class panel untuk menampilkan halaman kredit aset game
             (Tiny Swords, Pixabay Sound & Music, dan Font) sesuai tema Eco Warrior.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package view;

import model.GameConfig;
import presenter.contract.CreditsPresenterContract;
import view.contract.CreditsViewContract;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import java.awt.event.HierarchyEvent;
import java.awt.image.BufferedImage;

/**
 * Panel halaman kredit aset game (Game Assets, Sound/Pixabay, dan Font)
 * dengan gaya WoodTable & latar belakang Tiny Swords yang konsisten.
 */
public class CreditsPanel extends JPanel implements CreditsViewContract {
    private static final String UI_BASE = "assets/image/UI Elements/UI Elements/";
    private static final int CARD_W = 740;
    private static final int CARD_H = 548;

    private static final Color CARD_INNER_BG = new Color(30, 40, 50, 238);
    private static final Color CARD_BORDER = new Color(18, 24, 32);
    private static final Color DIVIDER_COLOR = new Color(76, 94, 114);
    private static final Color LABEL_GOLD = new Color(242, 201, 76);
    private static final Color LABEL_CREAM = new Color(236, 241, 246);
    private static final Color LABEL_MUTED = new Color(186, 198, 210);

    private CreditsPresenterContract presenter;

    private MenuBackdropRenderer backdropRenderer;
    private Timer animTimer;

    private BufferedImage woodTableSheet;
    private BufferedImage bigRibbonsSheet;
    private BufferedImage fontSetSheet;
    private BufferedImage smallRedSqReg;
    private BufferedImage smallRedSqPres;

    public CreditsPanel() {
        loadUiAssets();
        initBackdrop();
        initComponents();
    }

    @Override
    public void setPresenter(CreditsPresenterContract presenter) {
        this.presenter = presenter;
    }

    private void loadUiAssets() {
        woodTableSheet  = UiSpriteRenderer.loadImage(UI_BASE + "Wood Table/WoodTable.png");
        bigRibbonsSheet = UiSpriteRenderer.loadImage(UI_BASE + "Ribbons/BigRibbons.png");
        fontSetSheet    = UiSpriteRenderer.loadImage(UI_BASE + "FontSet/Gemini_Generated_Image_rhxcfjrhxcfjrhxc.png");
        smallRedSqReg   = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/SmallRedSquareButton_Regular.png");
        smallRedSqPres  = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/SmallRedSquareButton_Pressed.png");
    }

    private void initBackdrop() {
        backdropRenderer = new MenuBackdropRenderer();
        animTimer = new Timer(100, e -> {
            if (isShowing()) {
                if (backdropRenderer != null) {
                    backdropRenderer.updateAnimation();
                }
                repaint();
            }
        });
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) {
                if (isShowing()) {
                    animTimer.start();
                } else {
                    animTimer.stop();
                }
            }
        });
    }

    private void initComponents() {
        int width = GameConfig.getInt("game.width", 1024);
        int height = GameConfig.getInt("game.height", 768);
        setPreferredSize(new Dimension(width, height));
        setLayout(new GridBagLayout());

        BufferedImage bakedTopRibbon = UiSpriteRenderer.buildThreeSliceRibbonImage(bigRibbonsSheet, 0, 340, 56);

        JPanel cardPanel = new JPanel(null) {
            private BufferedImage bakedFrame;

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();
                if (woodTableSheet != null && (bakedFrame == null || bakedFrame.getWidth() != w || bakedFrame.getHeight() != h - 22)) {
                    bakedFrame = UiSpriteRenderer.buildNineSlice7x7Image(woodTableSheet, w, h - 22, 0.45f);
                }
                if (bakedFrame != null) {
                    g2d.drawImage(bakedFrame, 0, 22, null);
                }

                g2d.setColor(CARD_INNER_BG);
                g2d.fillRoundRect(18, 40, w - 36, h - 60, 8, 8);
                g2d.setColor(CARD_BORDER);
                g2d.drawRoundRect(18, 40, w - 37, h - 61, 8, 8);

                if (bakedTopRibbon != null) {
                    int rx = (w - bakedTopRibbon.getWidth()) / 2;
                    g2d.drawImage(bakedTopRibbon, rx, 2, null);
                }
                if (fontSetSheet != null) {
                    UiSpriteRenderer.drawBitmapText(g2d, fontSetSheet, "CREDITS", w / 2, 11, 26, 2);
                }

                int leftX = 46;
                int rightX = w - 46;
                int y = 92;

                // Section 1: Game Assets
                drawSectionHeader(g2d, "GAME ASSETS", w / 2, y);
                y += 26;
                drawCreditRow(g2d, "Tiny Sword (itch.io)", "https://pixelfrog-assets.itch.io/tiny-swords", leftX, rightX, y);
                y += 24;

                g2d.setColor(DIVIDER_COLOR);
                g2d.drawLine(leftX, y, rightX, y);
                y += 28;

                // Section 2: Sound (Pixabay)
                drawSectionHeader(g2d, "SOUND (PIXABAY)", w / 2, y);
                y += 26;
                drawCreditRow(g2d, "bom", "Bom Explosion 1 (u_xg7ssi08yr)", leftX, rightX, y);
                y += 24;
                drawCreditRow(g2d, "fire", "Fire Sound Effect (Alice_soundz)", leftX, rightX, y);
                y += 24;
                drawCreditRow(g2d, "fireSlice", "FireBreath (freesound_community)", leftX, rightX, y);
                y += 24;
                drawCreditRow(g2d, "gameloop", "Game Music Loop 1 (XtremeFreddy)", leftX, rightX, y);
                y += 24;
                drawCreditRow(g2d, "heal", "Fantasy Healing Spell Soft Magic Chime #1 (Vadim_Makes_Sound)", leftX, rightX, y);
                y += 24;
                drawCreditRow(g2d, "swordSlice1", "Sword Slice (DRAGON-STUDIO)", leftX, rightX, y);
                y += 24;
                drawCreditRow(g2d, "swordSlice2", "Sword Slice 2 (DRAGON-STUDIO)", leftX, rightX, y);
                y += 24;

                g2d.setColor(DIVIDER_COLOR);
                g2d.drawLine(leftX, y, rightX, y);
                y += 28;

                // Section 3: Font
                drawSectionHeader(g2d, "FONT", w / 2, y);
                y += 26;
                drawCreditRow(g2d, "Font", "ianorii", leftX, rightX, y);

                g2d.dispose();
            }
        };

        cardPanel.setOpaque(false);
        cardPanel.setPreferredSize(new Dimension(CARD_W, CARD_H));

        JButton closeBtn = createSquareCloseButton(44);
        closeBtn.setBounds(CARD_W - 56, 12, 44, 44);
        closeBtn.addActionListener(e -> {
            if (presenter != null) {
                presenter.onCloseClicked();
            }
        });
        cardPanel.add(closeBtn);

        add(cardPanel);
    }

    private void drawSectionHeader(Graphics2D g2d, String title, int centerX, int y) {
        g2d.setFont(new Font("Monospaced", Font.BOLD, 16));
        g2d.setColor(LABEL_GOLD);
        FontMetrics fm = g2d.getFontMetrics();
        g2d.drawString(title, centerX - fm.stringWidth(title) / 2, y);
    }

    private void drawCreditRow(Graphics2D g2d, String key, String value, int leftX, int rightX, int y) {
        g2d.setFont(new Font("Monospaced", Font.BOLD, 13));
        g2d.setColor(LABEL_CREAM);
        g2d.drawString(key, leftX, y);

        g2d.setFont(new Font("Monospaced", Font.PLAIN, 12));
        g2d.setColor(LABEL_MUTED);
        FontMetrics fm = g2d.getFontMetrics();
        g2d.drawString(value, rightX - fm.stringWidth(value), y);
    }

    private JButton createSquareCloseButton(int size) {
        JButton btn = new JButton("X") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                boolean pressed = getModel().isPressed();
                int w = getWidth();
                int h = getHeight();
                int yOffset = pressed ? 1 : 0;
                if (smallRedSqReg != null) {
                    g2d.drawImage(smallRedSqReg, 0, yOffset, w, h + yOffset, 18, 18,
                        smallRedSqReg.getWidth() - 18, smallRedSqReg.getHeight() - 18, null);
                }
                if (pressed) {
                    g2d.setColor(new Color(0, 0, 0, 35));
                    g2d.fillRoundRect(4, 4 + yOffset, w - 8, h - 8, 8, 8);
                }

                g2d.setFont(new Font("Monospaced", Font.BOLD, 20));
                FontMetrics fm = g2d.getFontMetrics();
                String txt = "X";
                int tx = (w - fm.stringWidth(txt)) / 2;
                int ty = (h - fm.getHeight()) / 2 + fm.getAscent() + yOffset;
                g2d.setColor(new Color(24, 16, 18));
                g2d.drawString(txt, tx + 1, ty + 1);
                g2d.setColor(new Color(255, 248, 228));
                g2d.drawString(txt, tx, ty);
                g2d.dispose();
            }
        };
        btn.setPreferredSize(new Dimension(size, size));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setOpaque(false);
        return btn;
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
