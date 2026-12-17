/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : CharacterGuidePanel.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Class panel untuk menampilkan halaman penjelasan karakter
             (Units Roster, Preview animasi di atas platform Tilemap Tiny Swords,
             dan Character Attributes) menggunakan aset UI konsisten Eco Warrior.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package view;

import model.GameConfig;
import presenter.contract.CharacterGuidePresenterContract;
import view.contract.CharacterGuideViewContract;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.HierarchyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Panel halaman penjelasan karakter yang diakses dari Settings.
 * Menampilkan hamparan latar Tiny Swords beserta awan, daftar roster di kiri,
 * preview karakter di atas tebing rumput di tengah, dan atribut di kanan.
 */
public class CharacterGuidePanel extends JPanel implements CharacterGuideViewContract {
    private static final String UI_BASE = "assets/image/UI Elements/UI Elements/";
    private static final String TERRAIN_BASE = "assets/image/Terrain/";
    private static final int CARD_W = 940;
    private static final int CARD_H = 600;
    private static final int TILE_SIZE = 32;

    // Palet warna konsisten dengan SettingPanel & MenuPanel
    private static final Color CARD_INNER_BG = new Color(30, 40, 50, 232);
    private static final Color CARD_BORDER = new Color(18, 24, 32);
    private static final Color SLOT_BG = new Color(38, 52, 66, 236);
    private static final Color SLOT_EMPTY_BG = new Color(24, 32, 42, 200);
    private static final Color SLOT_BORDER = new Color(72, 92, 114);
    private static final Color LABEL_GOLD = new Color(242, 201, 76);
    private static final Color LABEL_CREAM = new Color(236, 241, 246);
    private static final Color LABEL_MUTED = new Color(186, 198, 210);
    private static final Color DIVIDER_COLOR = new Color(76, 94, 114);

    private static final Color FACTION_PLAYER = new Color(46, 118, 196);
    private static final Color FACTION_ENEMY = new Color(178, 56, 52);
    private static final Color FACTION_NEUTRAL = new Color(76, 138, 68);

    private CharacterGuidePresenterContract presenter;

    private MenuBackdropRenderer backdropRenderer;
    private Timer animTimer;
    private int animTick = 0;

    private BufferedImage woodTableSheet;
    private BufferedImage bigRibbonsSheet;
    private BufferedImage fontSetSheet;
    private BufferedImage smallRedSqReg;
    private BufferedImage smallRedSqPres;
    private BufferedImage smallBlueRdReg;
    private BufferedImage smallBlueRdPres;
    private BufferedImage cursorBorderSheet;
    private BufferedImage terrainTilemap;
    private BufferedImage shadowImg;

    private final List<CharacterEntry> entries = new ArrayList<>();
    private final Rectangle[] rosterCardBounds = new Rectangle[6];
    private int selectedIndex = 0;
    private int hoveredIndex = -1;

    private static final class CharacterEntry {
        final String shortName;
        final String fullName;
        final String roleSubtitle;
        final String factionLabel;
        final Color factionColor;
        final BufferedImage sheet;
        final int cols;
        final int rows;
        final int animRow;
        final int frameCount;
        final int previewDrawSize;
        final float footRatio;
        final int hpValue;
        final int hpMax;
        final String hpText;
        final int atkValue;
        final int atkMax;
        final String atkLabel;
        final String atkText;
        final int speedValue;
        final int speedMax;
        final String speedText;
        final String hitEffectText;
        final String description;

        CharacterEntry(String shortName, String fullName, String roleSubtitle,
                       String factionLabel, Color factionColor,
                       BufferedImage sheet, int cols, int rows, int animRow, int frameCount,
                       int previewDrawSize, float footRatio,
                       int hpValue, int hpMax, String hpText,
                       int atkValue, int atkMax, String atkLabel, String atkText,
                       int speedValue, int speedMax, String speedText,
                       String hitEffectText, String description) {
            this.shortName = shortName;
            this.fullName = fullName;
            this.roleSubtitle = roleSubtitle;
            this.factionLabel = factionLabel;
            this.factionColor = factionColor;
            this.sheet = sheet;
            this.cols = cols;
            this.rows = rows;
            this.animRow = animRow;
            this.frameCount = frameCount;
            this.previewDrawSize = previewDrawSize;
            this.footRatio = footRatio;
            this.hpValue = hpValue;
            this.hpMax = hpMax;
            this.hpText = hpText;
            this.atkValue = atkValue;
            this.atkMax = atkMax;
            this.atkLabel = atkLabel;
            this.atkText = atkText;
            this.speedValue = speedValue;
            this.speedMax = speedMax;
            this.speedText = speedText;
            this.hitEffectText = hitEffectText;
            this.description = description;
        }
    }

    public CharacterGuidePanel() {
        loadUiAssets();
        initEntries();
        initBackdrop();
        initComponents();
    }

    @Override
    public void setPresenter(CharacterGuidePresenterContract presenter) {
        this.presenter = presenter;
    }

    @Override
    public void selectCharacter(int index) {
        if (index >= 0 && index < entries.size()) {
            this.selectedIndex = index;
            repaint();
        }
    }

    private void loadUiAssets() {
        woodTableSheet    = UiSpriteRenderer.loadImage(UI_BASE + "Wood Table/WoodTable.png");
        bigRibbonsSheet   = UiSpriteRenderer.loadImage(UI_BASE + "Ribbons/BigRibbons.png");
        fontSetSheet      = UiSpriteRenderer.loadImage(UI_BASE + "FontSet/Gemini_Generated_Image_rhxcfjrhxcfjrhxc.png");
        smallRedSqReg     = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/SmallRedSquareButton_Regular.png");
        smallRedSqPres    = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/SmallRedSquareButton_Pressed.png");
        smallBlueRdReg    = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/SmallBlueRoundButton_Regular.png");
        smallBlueRdPres   = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/SmallBlueRoundButton_Pressed.png");
        cursorBorderSheet = UiSpriteRenderer.getCursorBorderImage();
        terrainTilemap    = UiSpriteRenderer.loadImage(TERRAIN_BASE + "Tileset/Tilemap_color1.png");
        shadowImg         = UiSpriteRenderer.loadImage(TERRAIN_BASE + "Tileset/Shadow.png");
    }

    private void initEntries() {
        int unitMaxHp = GameConfig.getInt("rts.unit.maxHp", 3);
        int unitDmg = GameConfig.getInt("rts.unit.damagePerHit", 1);
        int baseUnitSpeed = Math.max(1, GameConfig.getInt("rts.unit.moveSpeedPx", 6) / 2);
        int warriorSpeed = baseUnitSpeed + 1;
        int sheepSpeed = Math.max(1, GameConfig.getInt("rts.sheep.moveSpeedPx", 3) / 2);
        int burnSec = Math.max(1, GameConfig.getInt("rts.sheep.burnDurationMs", 10000) / 1000);

        BufferedImage warriorSheet = UiSpriteRenderer.loadImage(
            GameConfig.get("game.warriorIdle", "assets/image/Units/Blue Units/Warrior/Warrior_Idle.png"));
        BufferedImage monkSheet = UiSpriteRenderer.loadImage(
            GameConfig.get("game.monkIdle", "assets/image/Units/Blue Units/Monk/Idle.png"));
        BufferedImage tntSheet = UiSpriteRenderer.loadImage(
            GameConfig.get("game.tnt", "assets/image/Units/Enemy/TNT_Purple.png"));
        BufferedImage torchSheet = UiSpriteRenderer.loadImage(
            GameConfig.get("game.torch", "assets/image/Units/Enemy/Torch_Red.png"));
        BufferedImage sheepSheet = UiSpriteRenderer.loadImage(
            GameConfig.get("game.sheepIdle", "assets/image/Terrain/Resources/Meat/Sheep/Sheep_Idle.png"));

        entries.add(new CharacterEntry(
            "WARRIOR",
            "BLUE WARRIOR",
            "Frontline Melee / Defender",
            "PLAYER", FACTION_PLAYER,
            warriorSheet, 8, 1, 0, 8, 192, 0.67f,
            unitMaxHp, 3, unitMaxHp + " / " + unitMaxHp,
            unitDmg, 3, "ATK", unitDmg + " DMG (3-Hit)",
            warriorSpeed, 4, warriorSpeed + " px/tick",
            "Slow 2s saat kena hit",
            "Ksatria jarak dekat milik Player. Dapat diperintahkan untuk mengejar dan menghabisi musuh (TNT maupun Torch) dalam 3 kali serangan."
        ));

        entries.add(new CharacterEntry(
            "MONK",
            "BLUE MONK",
            "Support / Healer",
            "PLAYER", FACTION_PLAYER,
            monkSheet, 6, 1, 0, 6, 192, 0.67f,
            unitMaxHp, 3, unitMaxHp + " / " + unitMaxHp,
            1, 3, "HEAL", "Padamkan Api",
            baseUnitSpeed, 4, baseUnitSpeed + " px/tick",
            "Slow 2s saat kena hit",
            "Unit penyembuh milik Player. Tidak menyerang musuh, tetapi bertugas memadamkan domba yang terbakar oleh dinamit TNT dan memberi skor."
        ));

        entries.add(new CharacterEntry(
            "TNT",
            "PURPLE TNT",
            "Ranged Arsonist / Archer",
            "ENEMY", FACTION_ENEMY,
            tntSheet, 7, 3, 0, 6, 192, 0.67f,
            unitMaxHp, 3, unitMaxHp + " / " + unitMaxHp,
            2, 3, "ATK", "Lempar Dinamit",
            baseUnitSpeed, 4, baseUnitSpeed + " px/tick",
            "Slow 2s saat kena hit",
            "Penyerang jarak jauh milik Enemy. Mengincar domba normal dan melempar dinamit parabola untuk membakar domba dari kejauhan."
        ));

        entries.add(new CharacterEntry(
            "TORCH",
            "RED TORCH",
            "Melee Hunter / Aggressor",
            "ENEMY", FACTION_ENEMY,
            torchSheet, 7, 5, 0, 7, 192, 0.67f,
            unitMaxHp, 3, unitMaxHp + " / " + unitMaxHp,
            unitDmg, 3, "ATK", unitDmg + " DMG (3-Hit)",
            baseUnitSpeed, 4, baseUnitSpeed + " px/tick",
            "Slow 2s saat kena hit",
            "Petarung jarak dekat milik Enemy. Memburu Monk milik Player agar domba terbakar tidak terselamatkan, dan membalas Warrior yang menyerangnya."
        ));

        entries.add(new CharacterEntry(
            "SHEEP",
            "WILD SHEEP",
            "Objective / Protected Herd",
            "NEUTRAL", FACTION_NEUTRAL,
            sheepSheet, 6, 1, 0, 6, 136, 0.64f,
            1, 3, "Burn " + burnSec + "s",
            0, 3, "ATK", "Tidak Menyerang",
            sheepSpeed, 4, sheepSpeed + " px/tick",
            "Tidak terkena slow",
            "Hewan ternak yang harus dilindungi. Jika terkena dinamit TNT, domba akan panik berlari mencari Monk sebelum waktu terbakar habis."
        ));
    }

    private void initBackdrop() {
        backdropRenderer = new MenuBackdropRenderer();
        animTimer = new Timer(100, e -> {
            if (isShowing()) {
                animTick++;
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
        setLayout(null);

        BufferedImage bakedTopRibbon = UiSpriteRenderer.buildThreeSliceRibbonImage(bigRibbonsSheet, 0, 380, 56);

        JPanel cardPanel = new JPanel(null) {
            private BufferedImage bakedRosterWood;
            private BufferedImage bakedAttrWood;

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth();

                // 1. Ribbon Judul Atas
                if (bakedTopRibbon != null) {
                    int rx = (w - bakedTopRibbon.getWidth()) / 2;
                    g2d.drawImage(bakedTopRibbon, rx, 6, null);
                }
                if (fontSetSheet != null) {
                    UiSpriteRenderer.drawBitmapText(g2d, fontSetSheet, "UNITS GUIDE", w / 2, 15, 26, 2);
                }

                // 2. Panel Kiri: UNITS ROSTER (gaya konsisten WoodTable + CARD_INNER_BG)
                int rosterX = 14;
                int rosterY = 78;
                int rosterW = 282;
                int rosterH = 498;
                if (woodTableSheet != null && (bakedRosterWood == null || bakedRosterWood.getWidth() != rosterW || bakedRosterWood.getHeight() != rosterH)) {
                    bakedRosterWood = UiSpriteRenderer.buildNineSlice7x7Image(woodTableSheet, rosterW, rosterH, 0.42f);
                }
                if (bakedRosterWood != null) {
                    g2d.drawImage(bakedRosterWood, rosterX, rosterY, null);
                }
                g2d.setColor(CARD_INNER_BG);
                g2d.fillRoundRect(rosterX + 16, rosterY + 18, rosterW - 32, rosterH - 36, 8, 8);
                g2d.setColor(CARD_BORDER);
                g2d.drawRoundRect(rosterX + 16, rosterY + 18, rosterW - 33, rosterH - 37, 8, 8);

                g2d.setFont(new Font("Monospaced", Font.BOLD, 16));
                drawCenteredString(g2d, "UNITS ROSTER", rosterX + rosterW / 2, rosterY + 42, LABEL_GOLD);

                // Grid 2x3 kartu karakter
                int slotCols = 2;
                int slotW = 108;
                int slotH = 122;
                int gapX = 12;
                int gapY = 12;
                int gridStartX = rosterX + (rosterW - (slotCols * slotW + gapX)) / 2;
                int gridStartY = rosterY + 56;

                for (int i = 0; i < 6; i++) {
                    int col = i % slotCols;
                    int row = i / slotCols;
                    int cx = gridStartX + col * (slotW + gapX);
                    int cy = gridStartY + row * (slotH + gapY);
                    rosterCardBounds[i] = new Rectangle(cx, cy, slotW, slotH);

                    if (i < entries.size()) {
                        CharacterEntry entry = entries.get(i);
                        boolean isSelected = (i == selectedIndex);
                        boolean isHovered = (i == hoveredIndex);

                        g2d.setColor(SLOT_BG);
                        g2d.fillRoundRect(cx, cy, slotW, slotH, 8, 8);
                        g2d.setColor(isSelected ? LABEL_GOLD : SLOT_BORDER);
                        g2d.setStroke(new BasicStroke(isSelected ? 2.2f : 1.2f));
                        g2d.drawRoundRect(cx, cy, slotW - 1, slotH - 1, 8, 8);
                        g2d.setStroke(new BasicStroke(1f));

                        drawSpriteFrame(g2d, entry, 0, cx + (slotW - 84) / 2, cy + 6, 84, 84);

                        g2d.setFont(new Font("Monospaced", Font.BOLD, 13));
                        drawCenteredString(g2d, entry.shortName, cx + slotW / 2, cy + slotH - 12,
                            isSelected ? LABEL_GOLD : LABEL_CREAM);

                        if (isSelected && cursorBorderSheet != null) {
                            UiSpriteRenderer.drawCornerBorder(g2d, cursorBorderSheet, cx - 2, cy - 2, slotW + 4, slotH + 4, 0.7f, 1.0f);
                        } else if (isHovered && cursorBorderSheet != null) {
                            UiSpriteRenderer.drawCornerBorder(g2d, cursorBorderSheet, cx - 1, cy - 1, slotW + 2, slotH + 2, 0.6f, 0.75f);
                        }
                    } else {
                        g2d.setColor(SLOT_EMPTY_BG);
                        g2d.fillRoundRect(cx, cy, slotW, slotH, 8, 8);
                        g2d.setColor(CARD_BORDER);
                        g2d.drawRoundRect(cx, cy, slotW - 1, slotH - 1, 8, 8);

                        if (fontSetSheet != null) {
                            Composite oldComp = g2d.getComposite();
                            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.72f));
                            UiSpriteRenderer.drawBitmapText(g2d, fontSetSheet, "SOON", cx + slotW / 2, cy + (slotH - 18) / 2, 18, 2);
                            g2d.setComposite(oldComp);
                        } else {
                            g2d.setFont(new Font("Monospaced", Font.BOLD, 16));
                            drawCenteredString(g2d, "SOON", cx + slotW / 2, cy + slotH / 2 + 6, LABEL_MUTED);
                        }
                    }
                }

                g2d.setFont(new Font("Monospaced", Font.BOLD, 11));
                drawCenteredString(g2d, "[KLIK UNTUK DETAIL]", rosterX + rosterW / 2, rosterY + rosterH - 26, LABEL_MUTED);

                // 3. Kolom Tengah: Preview Karakter di atas Tebing Rumput Tiny Swords
                CharacterEntry active = entries.get(selectedIndex);
                int centerX = 458;
                int platCols = 6;
                int platW = platCols * TILE_SIZE;
                int platX = centerX - platW / 2;
                int platY = 368;
                drawCliffPlatform(g2d, platX, platY, platCols, 2);

                // Bayangan karakter tepat di atas rumput
                int groundSurfaceY = platY + 26;
                if (shadowImg != null) {
                    int shW = 84;
                    int shH = 26;
                    g2d.drawImage(shadowImg, centerX - shW / 2, groundSurfaceY - shH / 2 + 2, shW, shH, null);
                }

                // Sprite animasi karakter menapak tepat di groundSurfaceY
                int frameIdx = active.frameCount > 0 ? (animTick % active.frameCount) : 0;
                int drawSize = active.previewDrawSize;
                int spriteX = centerX - drawSize / 2;
                int spriteY = groundSurfaceY - Math.round(drawSize * active.footRatio);
                drawSpriteFrame(g2d, active, frameIdx, spriteX, spriteY, drawSize, drawSize);

                // Label nama & faksi di bawah platform (dengan pill gelap agar kontras terhadap latar)
                int nameBoxW = 180;
                int nameBoxH = 68;
                int nameBoxX = centerX - nameBoxW / 2;
                int nameBoxY = platY + 106;
                g2d.setColor(new Color(24, 32, 42, 215));
                g2d.fillRoundRect(nameBoxX, nameBoxY, nameBoxW, nameBoxH, 10, 10);
                g2d.setColor(SLOT_BORDER);
                g2d.drawRoundRect(nameBoxX, nameBoxY, nameBoxW - 1, nameBoxH - 1, 10, 10);

                if (fontSetSheet != null) {
                    UiSpriteRenderer.drawBitmapText(g2d, fontSetSheet, active.shortName, centerX, nameBoxY + 9, 22, 2);
                } else {
                    g2d.setFont(new Font("Monospaced", Font.BOLD, 22));
                    drawCenteredString(g2d, active.shortName, centerX, nameBoxY + 28, LABEL_GOLD);
                }

                int badgeW = 112;
                int badgeH = 24;
                int badgeX = centerX - badgeW / 2;
                int badgeY = nameBoxY + 38;
                g2d.setColor(active.factionColor);
                g2d.fillRoundRect(badgeX, badgeY, badgeW, badgeH, 10, 10);
                if (fontSetSheet != null) {
                    UiSpriteRenderer.drawBitmapText(g2d, fontSetSheet, active.factionLabel, centerX, badgeY + 6, 12, 1);
                } else {
                    g2d.setFont(new Font("Monospaced", Font.BOLD, 12));
                    drawCenteredString(g2d, active.factionLabel, centerX, badgeY + 15, Color.WHITE);
                }

                // 4. Panel Kanan: CHARACTER ATTRIBUTES (gaya konsisten WoodTable + CARD_INNER_BG)
                int attrX = 620;
                int attrY = 78;
                int attrW = 306;
                int attrH = 498;
                if (woodTableSheet != null && (bakedAttrWood == null || bakedAttrWood.getWidth() != attrW || bakedAttrWood.getHeight() != attrH)) {
                    bakedAttrWood = UiSpriteRenderer.buildNineSlice7x7Image(woodTableSheet, attrW, attrH, 0.42f);
                }
                if (bakedAttrWood != null) {
                    g2d.drawImage(bakedAttrWood, attrX, attrY, null);
                }
                g2d.setColor(CARD_INNER_BG);
                g2d.fillRoundRect(attrX + 16, attrY + 18, attrW - 32, attrH - 36, 8, 8);
                g2d.setColor(CARD_BORDER);
                g2d.drawRoundRect(attrX + 16, attrY + 18, attrW - 33, attrH - 37, 8, 8);

                int attrCenterX = attrX + attrW / 2;
                g2d.setFont(new Font("Monospaced", Font.BOLD, 15));
                drawCenteredString(g2d, "CHARACTER ATTRIBUTES", attrCenterX, attrY + 42, LABEL_GOLD);

                g2d.setColor(DIVIDER_COLOR);
                g2d.drawLine(attrX + 28, attrY + 54, attrX + attrW - 28, attrY + 54);

                g2d.setFont(new Font("Monospaced", Font.BOLD, 20));
                drawCenteredString(g2d, active.fullName, attrCenterX, attrY + 84, LABEL_CREAM);
                g2d.setFont(new Font("Monospaced", Font.PLAIN, 13));
                drawCenteredString(g2d, active.roleSubtitle, attrCenterX, attrY + 104, LABEL_MUTED);

                g2d.setColor(DIVIDER_COLOR);
                g2d.drawLine(attrX + 28, attrY + 118, attrX + attrW - 28, attrY + 118);

                int rowX = attrX + 28;
                int rowW = attrW - 56;
                drawStatRow(g2d, "HP", active.hpValue, active.hpMax, active.hpText, new Color(220, 72, 66), rowX, attrY + 148, rowW);
                drawStatRow(g2d, active.atkLabel, active.atkValue, active.atkMax, active.atkText, new Color(235, 158, 52), rowX, attrY + 188, rowW);
                drawStatRow(g2d, "SPD", active.speedValue, active.speedMax, active.speedText, new Color(76, 158, 226), rowX, attrY + 228, rowW);

                g2d.setFont(new Font("Monospaced", Font.BOLD, 13));
                g2d.setColor(LABEL_GOLD);
                g2d.drawString("HIT :", rowX, attrY + 268);
                g2d.setFont(new Font("Monospaced", Font.PLAIN, 13));
                g2d.setColor(LABEL_CREAM);
                g2d.drawString(active.hitEffectText, rowX + 48, attrY + 268);

                g2d.setColor(DIVIDER_COLOR);
                g2d.drawLine(attrX + 28, attrY + 286, attrX + attrW - 28, attrY + 286);

                g2d.setFont(new Font("Monospaced", Font.BOLD, 14));
                g2d.setColor(LABEL_GOLD);
                g2d.drawString("DESKRIPSI", rowX, attrY + 312);

                g2d.setFont(new Font("Monospaced", Font.PLAIN, 13));
                g2d.setColor(LABEL_CREAM);
                drawWrappedText(g2d, active.description, rowX, attrY + 336, rowW, 20);

                g2d.dispose();
            }
        };

        cardPanel.setOpaque(false);
        cardPanel.setPreferredSize(new Dimension(CARD_W, CARD_H));

        // Tombol Close (X) di pojok kanan atas — render full 128x128 tanpa terpotong
        JButton closeBtn = createSquareCloseButton(46);
        closeBtn.setBounds(CARD_W - 60, 14, 46, 46);
        closeBtn.addActionListener(e -> {
            if (presenter != null) {
                presenter.onCloseClicked();
            }
        });
        cardPanel.add(closeBtn);

        MouseAdapter rosterMouse = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                for (int i = 0; i < entries.size(); i++) {
                    Rectangle r = rosterCardBounds[i];
                    if (r != null && r.contains(e.getPoint())) {
                        if (presenter != null) {
                            presenter.onCharacterSelected(i);
                        }
                        return;
                    }
                }
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                int newHover = -1;
                for (int i = 0; i < entries.size(); i++) {
                    Rectangle r = rosterCardBounds[i];
                    if (r != null && r.contains(e.getPoint())) {
                        newHover = i;
                        break;
                    }
                }
                if (newHover != hoveredIndex) {
                    hoveredIndex = newHover;
                    cardPanel.setCursor(hoveredIndex >= 0
                        ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                        : Cursor.getDefaultCursor());
                    cardPanel.repaint();
                }
            }
        };
        cardPanel.addMouseListener(rosterMouse);
        cardPanel.addMouseMotionListener(rosterMouse);

        int cardX = Math.max(0, (width - CARD_W) / 2);
        int cardY = Math.max(0, (height - CARD_H) / 2);
        cardPanel.setBounds(cardX, cardY, CARD_W, CARD_H);
        add(cardPanel);

        // Tombol bulat info ("i") di pojok kiri bawah halaman untuk membuka halaman Kredit
        JButton infoBtn = createRoundInfoButton(48);
        infoBtn.setBounds(22, height - 70, 48, 48);
        infoBtn.addActionListener(e -> {
            if (presenter != null) {
                presenter.onInfoClicked();
            }
        });
        add(infoBtn);
    }

    /**
     * Membuat tombol bulat info ("i") menggunakan sprite SmallBlueRoundButton (128x128) secara utuh.
     */
    private JButton createRoundInfoButton(int size) {
        JButton btn = new JButton("i") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                boolean pressed = getModel().isPressed();
                int w = getWidth();
                int h = getHeight();
                int yOffset = pressed ? 1 : 0;
                if (smallBlueRdReg != null) {
                    g2d.drawImage(smallBlueRdReg, 0, yOffset, w, h + yOffset, 18, 18,
                        smallBlueRdReg.getWidth() - 18, smallBlueRdReg.getHeight() - 18, null);
                }
                if (pressed) {
                    g2d.setColor(new Color(0, 0, 0, 35));
                    g2d.fillOval(5, 5 + yOffset, w - 10, h - 10);
                }

                g2d.setFont(new Font("Monospaced", Font.BOLD, 22));
                FontMetrics fm = g2d.getFontMetrics();
                String txt = "i";
                int tx = (w - fm.stringWidth(txt)) / 2;
                int ty = (h - fm.getHeight()) / 2 + fm.getAscent() + yOffset;
                g2d.setColor(new Color(18, 24, 34));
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

    /**
     * Membuat tombol tutup (X) menggunakan sprite SmallRedSquareButton (128x128) secara utuh.
     */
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

    /**
     * Menggambar pijakan tebing rumput asli dari aset Tilemap_color1.png.
     */
    private void drawCliffPlatform(Graphics2D g2d, int startX, int startY, int cols, int grassRows) {
        if (terrainTilemap == null) return;
        Object oldHint = g2d.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        for (int r = 0; r < grassRows; r++) {
            int tileRow = (r == 0) ? 0 : 2;
            for (int c = 0; c < cols; c++) {
                int tileCol = (c == 0) ? 5 : (c == cols - 1 ? 7 : 6);
                drawTerrainTile(g2d, tileCol, tileRow, startX + c * TILE_SIZE, startY + r * TILE_SIZE);
            }
        }
        for (int c = 0; c < cols; c++) {
            int tileCol = (c == 0) ? 5 : (c == cols - 1 ? 7 : 6);
            drawTerrainTile(g2d, tileCol, 4, startX + c * TILE_SIZE, startY + grassRows * TILE_SIZE);
        }

        if (oldHint != null) {
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldHint);
        }
    }

    private void drawTerrainTile(Graphics2D g2d, int tileCol, int tileRow, int destX, int destY) {
        int sx = tileCol * TILE_SIZE;
        int sy = tileRow * TILE_SIZE;
        g2d.drawImage(
            terrainTilemap,
            destX, destY, destX + TILE_SIZE, destY + TILE_SIZE,
            sx, sy, sx + TILE_SIZE, sy + TILE_SIZE,
            null
        );
    }

    private void drawSpriteFrame(Graphics2D g2d, CharacterEntry entry, int frameIdx,
                                 int dx, int dy, int dw, int dh) {
        if (entry.sheet == null || entry.cols <= 0 || entry.rows <= 0) return;
        int fw = entry.sheet.getWidth() / entry.cols;
        int fh = entry.sheet.getHeight() / entry.rows;
        int col = frameIdx % entry.cols;
        int sx = col * fw;
        int sy = entry.animRow * fh;

        Graphics2D sg = (Graphics2D) g2d.create();
        sg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        sg.drawImage(entry.sheet, dx, dy, dx + dw, dy + dh, sx, sy, sx + fw, sy + fh, null);
        sg.dispose();
    }

    private void drawStatRow(Graphics2D g2d, String label, int value, int max, String valueText,
                             Color pipColor, int x, int y, int width) {
        g2d.setFont(new Font("Monospaced", Font.BOLD, 13));
        g2d.setColor(LABEL_GOLD);
        g2d.drawString(label, x, y);

        int pipStartX = x + 46;
        int pipW = 14;
        int pipH = 10;
        int pipGap = 4;
        for (int i = 0; i < max; i++) {
            int px = pipStartX + i * (pipW + pipGap);
            g2d.setColor(i < value ? pipColor : new Color(56, 70, 84));
            g2d.fillRoundRect(px, y - 9, pipW, pipH, 4, 4);
            g2d.setColor(CARD_BORDER);
            g2d.drawRoundRect(px, y - 9, pipW, pipH, 4, 4);
        }

        g2d.setFont(new Font("Monospaced", Font.BOLD, 12));
        g2d.setColor(LABEL_CREAM);
        FontMetrics fm = g2d.getFontMetrics();
        int textW = fm.stringWidth(valueText);
        g2d.drawString(valueText, x + width - textW, y);
    }

    private void drawCenteredString(Graphics2D g2d, String text, int centerX, int baselineY, Color color) {
        if (text == null) return;
        g2d.setColor(color);
        FontMetrics fm = g2d.getFontMetrics();
        g2d.drawString(text, centerX - fm.stringWidth(text) / 2, baselineY);
    }

    private void drawWrappedText(Graphics2D g2d, String text, int x, int y, int maxWidth, int lineHeight) {
        if (text == null || text.isEmpty()) return;
        FontMetrics fm = g2d.getFontMetrics();
        String[] words = text.split("\\s+");
        StringBuilder line = new StringBuilder();
        int curY = y;

        for (String word : words) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (fm.stringWidth(candidate) > maxWidth && line.length() > 0) {
                g2d.drawString(line.toString(), x, curY);
                line.setLength(0);
                line.append(word);
                curY += lineHeight;
            } else {
                line.setLength(0);
                line.append(candidate);
            }
        }
        if (line.length() > 0) {
            g2d.drawString(line.toString(), x, curY);
        }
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
