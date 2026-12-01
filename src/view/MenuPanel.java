/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : MenuPanel.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Class panel untuk menampilkan halaman menu utama beserta
             latar pemandangan beranimasi, tabel achievement berbingkai kayu,
             kolom username, dan tombol navigasi bergambar.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package view;

import model.GameConfig;
import model.Tachievement;
import presenter.MenuContract;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableColumnModel;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.HierarchyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.image.BufferedImage;
import java.util.List;

public class MenuPanel extends JPanel implements MenuContract.View {
    private static final String UI_BASE = "assets/image/UI Elements/UI Elements/";

    // Warna tema tampilan menu agar serasi dengan bingkai kayu dan latar pemandangan
    private static final Color TABLE_INNER_BG      = new Color(34, 46, 58, 232);
    private static final Color TABLE_ROW_ALT       = new Color(18, 26, 34, 85);
    private static final Color TABLE_ROW_HOVER     = new Color(255, 255, 255, 22);
    private static final Color TABLE_ROW_SELECTED  = new Color(148, 162, 54, 215);
    private static final Color TEXT_HEADER_GOLD    = new Color(242, 201, 76);
    private static final Color TEXT_PRIMARY        = new Color(236, 241, 246);
    private static final Color TEXT_SELECTED       = new Color(255, 247, 178);

    private JTextField usernameField;           // Input username
    private JTable achievementTable;            // Tabel achievement
    private JButton playButton;                 // Tombol mulai bermain
    private JButton settingButton;              // Tombol membuka pengaturan
    private JButton exitButton;                 // Tombol keluar aplikasi

    private MenuContract.Presenter presenter;   // Kontrak presenter sebagai pengatur logika

    // Aset gambar UI
    private BufferedImage fontSetSheet;
    private BufferedImage woodTableSheet;
    private BufferedImage usernameBarSheet;
    private BufferedImage bigBlueRegular;
    private BufferedImage bigBluePressed;
    private BufferedImage bigRedRegular;
    private BufferedImage bigRedPressed;
    private BufferedImage smallBlueRegular;
    private BufferedImage smallBluePressed;
    private BufferedImage playIcon;
    private BufferedImage settingIcon;
    private BufferedImage exitIcon;

    // Latar pemandangan khusus halaman menu (bukan peta gameplay)
    private MenuBackdropRenderer backdropRenderer;
    private Timer backdropTimer;

    // Indeks baris tabel yang sedang disentuh kursor
    private int hoveredRow = -1;

    /**
     * Constructor : memuat aset UI, menyiapkan latar pemandangan beranimasi,
     * serta membangun komponen dan listener pada halaman menu.
     */
    public MenuPanel() {
        loadUiAssets();
        initBackdrop();
        initComponent();
        initListener();
    }

    public JTextField getUsernameField() {
        return usernameField;
    }

    /**
     * Mengisi teks pada kolom input username melalui kontrak View.
     *
     * @param username teks username yang akan ditampilkan
     */
    @Override
    public void setUsernameText(String username) {
        usernameField.setText(username);
    }

    /**
     * Setter presenter agar view dapat memanggil logika pada presenter.
     *
     * @param presenter kontrak presenter halaman menu
     */
    @Override
    public void setPresenter(MenuContract.Presenter presenter) {
        this.presenter = presenter;
    }

    /**
     * Method menampilkan table ke dalam komponen achievementTable.
     *
     * @param cols nama-nama kolom tabel
     * @param list data achievement yang akan ditampilkan
     */
    @Override
    public void setTable(Object[] cols, List<Tachievement> list) {
        DefaultTableModel table = new DefaultTableModel(null, cols) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        for (Tachievement t : list) {
            Object[] row = new Object[4];
            row[0] = t.getUsername();
            row[1] = t.getDestroyer();
            row[2] = t.getFire();
            row[3] = t.getAchievement();
            table.addRow(row);
        }

        achievementTable.setModel(table);
        configureTableColumns();
    }

    /**
     * Memuat seluruh gambar komponen UI dari folder assets.
     */
    private void loadUiAssets() {
        fontSetSheet     = UiSpriteRenderer.loadImage(UI_BASE + "FontSet/Gemini_Generated_Image_rhxcfjrhxcfjrhxc.png");
        woodTableSheet   = UiSpriteRenderer.loadImage(UI_BASE + "Wood Table/WoodTable.png");
        usernameBarSheet = UiSpriteRenderer.loadImage(UI_BASE + "Bars/BigBar_Base.png");

        bigBlueRegular   = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/BigBlueButton_Regular.png");
        bigBluePressed   = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/BigBlueButton_Pressed.png");
        bigRedRegular    = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/BigRedButton_Regular.png");
        bigRedPressed    = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/BigRedButton_Pressed.png");
        smallBlueRegular = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/SmallBlueRoundButton_Regular.png");
        smallBluePressed = UiSpriteRenderer.loadImage(UI_BASE + "Buttons/SmallBlueRoundButton_Pressed.png");

        playIcon         = UiSpriteRenderer.loadImage(UI_BASE + "Icons/Icon_07.png");
        exitIcon         = UiSpriteRenderer.loadImage(UI_BASE + "Icons/Icon_09.png");
        settingIcon      = UiSpriteRenderer.loadImage(UI_BASE + "Icons/Icon_10.png");
    }

    /**
     * Menyiapkan latar pemandangan beranimasi (awan, tebing, bangunan, dan unit)
     * beserta timer yang hanya berjalan ketika halaman menu sedang tampil.
     */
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
                } else {
                    backdropTimer.stop();
                }
            }
        });
    }

    /**
     * Inisialisasi komponen UI dan menata tata letak halaman menu di tengah layar.
     */
    private void initComponent() {
        int width = GameConfig.getInt("game.width");
        int height = GameConfig.getInt("game.height");
        setPreferredSize(new Dimension(width, height));
        setLayout(new GridBagLayout());
        setBackground(new Color(18, 34, 48));

        // Container vertikal utama di tengah panel
        JPanel contentStack = new JPanel();
        contentStack.setOpaque(false);
        contentStack.setLayout(new BoxLayout(contentStack, BoxLayout.Y_AXIS));
        contentStack.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        // 1. Logo judul "ECO WARRIOR" menggunakan FontSet
        JPanel logoPanel = createLogoPanel();
        logoPanel.setAlignmentX(Component.CENTER_ALIGNMENT);
        contentStack.add(logoPanel);
        contentStack.add(Box.createRigidArea(new Dimension(0, 14)));

        // 2. Kolom input username berbingkai bar kayu
        JPanel usernameWrapper = createUsernameBar();
        usernameWrapper.setAlignmentX(Component.CENTER_ALIGNMENT);
        contentStack.add(usernameWrapper);
        contentStack.add(Box.createRigidArea(new Dimension(0, 18)));

        // 3. Tabel achievement berbingkai WoodTable 9-slice dengan interior slate gelap
        JPanel tableWrapper = createTablePanel();
        tableWrapper.setAlignmentX(Component.CENTER_ALIGNMENT);
        contentStack.add(tableWrapper);
        contentStack.add(Box.createRigidArea(new Dimension(0, 22)));

        // 4. Barisan tombol navigasi: PLAY, SETTING (ikon bulat), EXIT
        JPanel buttonBar = createButtonBar();
        buttonBar.setAlignmentX(Component.CENTER_ALIGNMENT);
        contentStack.add(buttonBar);

        add(contentStack);
    }

    /**
     * Membuat panel judul "ECO WARRIOR" dari sprite sheet FontSet.
     */
    private JPanel createLogoPanel() {
        JPanel panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g;
                if (fontSetSheet != null) {
                    UiSpriteRenderer.drawBitmapText(
                        g2d, fontSetSheet, "ECO WARRIOR",
                        getWidth() / 2, 4, 70, 3
                    );
                } else {
                    g2d.setFont(new Font("SansSerif", Font.BOLD, 48));
                    g2d.setColor(TEXT_HEADER_GOLD);
                    FontMetrics fm = g2d.getFontMetrics();
                    String title = "ECO WARRIOR";
                    g2d.drawString(title, (getWidth() - fm.stringWidth(title)) / 2, 56);
                }
            }
        };
        panel.setOpaque(false);
        panel.setPreferredSize(new Dimension(740, 82));
        panel.setMaximumSize(new Dimension(740, 82));
        return panel;
    }

    /**
     * Membuat panel input username dengan latar bar kayu 3-slice yang dipanggang ke satu gambar utuh.
     */
    private JPanel createUsernameBar() {
        JPanel barPanel = new JPanel(new BorderLayout()) {
            private BufferedImage bakedBar;

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (bakedBar == null || bakedBar.getWidth() != getWidth() || bakedBar.getHeight() != getHeight()) {
                    bakedBar = UiSpriteRenderer.buildThreeSliceBarImage(usernameBarSheet, getWidth(), getHeight());
                }
                if (bakedBar != null) {
                    g.drawImage(bakedBar, 0, 0, null);
                }
            }
        };
        barPanel.setOpaque(false);
        barPanel.setPreferredSize(new Dimension(420, 52));
        barPanel.setMaximumSize(new Dimension(420, 52));
        barPanel.setBorder(BorderFactory.createEmptyBorder(6, 26, 8, 26));

        usernameField = new JTextField() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                // Tampilkan petunjuk halus saat kolom username masih kosong dan tidak fokus
                if (getText().isEmpty() && !isFocusOwner()) {
                    Graphics2D g2d = (Graphics2D) g.create();
                    g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    g2d.setFont(getFont().deriveFont(Font.ITALIC, 15f));
                    g2d.setColor(new Color(235, 222, 195, 130));
                    FontMetrics fm = g2d.getFontMetrics();
                    String hint = "Masukkan username...";
                    int tx = (getWidth() - fm.stringWidth(hint)) / 2;
                    int ty = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                    g2d.drawString(hint, tx, ty);
                    g2d.dispose();
                }
            }
        };
        usernameField.setOpaque(false);
        usernameField.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
        usernameField.setHorizontalAlignment(SwingConstants.CENTER);
        usernameField.setFont(new Font("Monospaced", Font.BOLD, 18));
        usernameField.setForeground(new Color(255, 246, 224));
        usernameField.setCaretColor(TEXT_HEADER_GOLD);

        barPanel.add(usernameField, BorderLayout.CENTER);
        return barPanel;
    }

    /**
     * Membuat panel tabel achievement dengan bingkai WoodTable dan interior slate gelap.
     */
    private JPanel createTablePanel() {
        JPanel tableFrame = new JPanel(new BorderLayout()) {
            private BufferedImage bakedFrame;

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g;

                if (bakedFrame == null || bakedFrame.getWidth() != getWidth() || bakedFrame.getHeight() != getHeight()) {
                    bakedFrame = UiSpriteRenderer.buildNineSlice7x7Image(
                        woodTableSheet, getWidth(), getHeight(), 0.48f
                    );
                }
                if (bakedFrame != null) {
                    g2d.drawImage(bakedFrame, 0, 0, null);
                }

                // Gambar area isi dark slate di dalam bingkai agar teks tabel tajam
                int insetL = 16;
                int insetT = 16;
                int insetR = 16;
                int insetB = 24;
                int innerW = getWidth() - insetL - insetR;
                int innerH = getHeight() - insetT - insetB;
                if (innerW > 0 && innerH > 0) {
                    g2d.setColor(TABLE_INNER_BG);
                    g2d.fillRoundRect(insetL, insetT, innerW, innerH, 8, 8);
                    g2d.setColor(new Color(18, 24, 32));
                    g2d.drawRoundRect(insetL, insetT, innerW - 1, innerH - 1, 8, 8);
                }
            }
        };
        tableFrame.setOpaque(false);
        tableFrame.setPreferredSize(new Dimension(720, 350));
        tableFrame.setMaximumSize(new Dimension(720, 350));
        tableFrame.setBorder(BorderFactory.createEmptyBorder(22, 24, 30, 24));

        achievementTable = new JTable();
        styleTable(achievementTable);

        JScrollPane scrollPane = new JScrollPane(achievementTable);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.setColumnHeaderView(achievementTable.getTableHeader());
        if (scrollPane.getColumnHeader() != null) {
            scrollPane.getColumnHeader().setOpaque(false);
        }
        styleScrollBar(scrollPane.getVerticalScrollBar());

        tableFrame.add(scrollPane, BorderLayout.CENTER);
        return tableFrame;
    }

    /**
     * Mengatur tampilan visual JTable (transparan, header emas, dan highlight baris aktif).
     */
    private void styleTable(JTable table) {
        table.setOpaque(false);
        table.setBackground(new Color(0, 0, 0, 0));
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 2));
        table.setRowHeight(34);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setFocusable(false);
        table.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JTableHeader header = table.getTableHeader();
        header.setOpaque(false);
        header.setReorderingAllowed(false);
        header.setResizingAllowed(false);
        header.setPreferredSize(new Dimension(0, 38));
        header.setDefaultRenderer(new HeaderCellRenderer());

        table.setDefaultRenderer(Object.class, new RowCellRenderer());
    }

    /**
     * Menyesuaikan lebar kolom tabel agar proporsional.
     */
    private void configureTableColumns() {
        TableColumnModel colModel = achievementTable.getColumnModel();
        if (colModel.getColumnCount() >= 4) {
            colModel.getColumn(0).setPreferredWidth(250);
            colModel.getColumn(1).setPreferredWidth(140);
            colModel.getColumn(2).setPreferredWidth(140);
            colModel.getColumn(3).setPreferredWidth(140);
        }
    }

    /**
     * Menyesuaikan tampilan scrollbar vertikal agar menyatu dengan latar tabel gelap.
     */
    private void styleScrollBar(JScrollBar scrollBar) {
        if (scrollBar == null) return;
        scrollBar.setOpaque(false);
        scrollBar.setPreferredSize(new Dimension(10, 0));
        scrollBar.setUI(new BasicScrollBarUI() {
            @Override
            protected void configureScrollBarColors() {
                this.thumbColor = new Color(165, 130, 88, 180);
                this.trackColor = new Color(20, 28, 36, 120);
            }

            @Override
            protected JButton createDecreaseButton(int orientation) {
                return createEmptyScrollButton();
            }

            @Override
            protected JButton createIncreaseButton(int orientation) {
                return createEmptyScrollButton();
            }

            @Override
            protected void paintTrack(Graphics g, JComponent c, Rectangle trackBounds) {
                g.setColor(trackColor);
                g.fillRoundRect(trackBounds.x + 2, trackBounds.y, trackBounds.width - 4, trackBounds.height, 6, 6);
            }

            @Override
            protected void paintThumb(Graphics g, JComponent c, Rectangle thumbBounds) {
                if (thumbBounds.isEmpty() || !scrollbar.isEnabled()) return;
                g.setColor(thumbColor);
                g.fillRoundRect(thumbBounds.x + 2, thumbBounds.y + 2, thumbBounds.width - 4, thumbBounds.height - 4, 6, 6);
            }
        });
    }

    private JButton createEmptyScrollButton() {
        JButton btn = new JButton();
        btn.setPreferredSize(new Dimension(0, 0));
        btn.setMinimumSize(new Dimension(0, 0));
        btn.setMaximumSize(new Dimension(0, 0));
        return btn;
    }

    /**
     * Membuat barisan tombol aksi di bagian bawah: PLAY, SETTING, dan EXIT.
     */
    private JPanel createButtonBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.CENTER, 24, 0));
        bar.setOpaque(false);

        playButton = new SpriteButton(
            "PLAY", playIcon,
            bigBlueRegular, bigBluePressed,
            false, 196, 64
        );

        settingButton = new SpriteButton(
            "", settingIcon,
            smallBlueRegular, smallBluePressed,
            true, 64, 64
        );
        settingButton.setToolTipText("Pengaturan");

        exitButton = new SpriteButton(
            "EXIT", exitIcon,
            bigRedRegular, bigRedPressed,
            false, 196, 64
        );

        bar.add(playButton);
        bar.add(settingButton);
        bar.add(exitButton);
        return bar;
    }

    /**
     * Listener untuk tombol, kolom input username, dan interaksi tabel.
     */
    private void initListener() {
        // Listener ketika play di-klik : kirim username (spasi dirapikan) ke presenter
        playButton.addActionListener(e -> {
            if (presenter != null) {
                presenter.onPlayClicked(usernameField.getText().trim());
            }
        });

        // Tekan Enter pada kolom username untuk langsung mulai bermain
        usernameField.addActionListener(e -> {
            if (presenter != null) {
                presenter.onPlayClicked(usernameField.getText().trim());
            }
        });

        // Repaint saat fokus username berubah agar placeholder langsung tampil/hilang
        usernameField.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                usernameField.repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                usernameField.repaint();
            }
        });

        // Listener ketika setting di-klik : minta presenter pindah halaman
        settingButton.addActionListener(e -> {
            if (presenter != null) {
                presenter.onSettingClicked();
            }
        });

        // Listener ketika exit di-klik : minta presenter menutup aplikasi
        exitButton.addActionListener(e -> {
            if (presenter != null) {
                presenter.onExitClicked();
            }
        });

        // Listener klik baris tabel untuk mengisi username otomatis
        achievementTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int selectedIdx = achievementTable.getSelectedRow();
                if (selectedIdx >= 0 && presenter != null) {
                    Object val = achievementTable.getModel().getValueAt(selectedIdx, 0);
                    if (val != null) {
                        presenter.onMouseClicked(val.toString());
                    }
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (hoveredRow != -1) {
                    hoveredRow = -1;
                    achievementTable.repaint();
                }
            }
        });

        // Efek sorot halus saat kursor melintasi baris tabel
        achievementTable.addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int row = achievementTable.rowAtPoint(e.getPoint());
                if (row != hoveredRow) {
                    hoveredRow = row;
                    achievementTable.repaint();
                }
            }
        });
    }

    /**
     * Menggambar latar belakang pemandangan menu (awan, laut, tebing, kastil, dan unit).
     */
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (backdropRenderer != null) {
            Graphics2D g2d = (Graphics2D) g.create();
            backdropRenderer.draw(g2d, getWidth(), getHeight());
            g2d.dispose();
        }
    }

    /**
     * Renderer header kolom tabel dengan teks emas dan garis pembatas tipis.
     */
    private static class HeaderCellRenderer extends DefaultTableCellRenderer {
        private HeaderCellRenderer() {
            setOpaque(false);
            setFont(new Font("Monospaced", Font.BOLD, 14));
            setForeground(TEXT_HEADER_GOLD);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                table, formatColumnTitle(value), isSelected, hasFocus, row, column
            );
            lbl.setHorizontalAlignment(column == 0 ? SwingConstants.LEFT : SwingConstants.CENTER);
            lbl.setBorder(column == 0
                ? BorderFactory.createEmptyBorder(0, 16, 4, 8)
                : BorderFactory.createEmptyBorder(0, 8, 4, 8));
            return lbl;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2d = (Graphics2D) g;
            g2d.setColor(new Color(16, 24, 32, 180));
            g2d.fillRect(0, 0, getWidth(), getHeight());
            g2d.setColor(new Color(242, 201, 76, 90));
            g2d.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
            super.paintComponent(g);
        }

        private String formatColumnTitle(Object value) {
            if (value == null) return "";
            String s = value.toString().trim();
            if (s.isEmpty()) return "";
            return Character.toUpperCase(s.charAt(0)) + s.substring(1);
        }
    }

    /**
     * Renderer sel data tabel dengan warna selang-seling, efek hover, dan highlight baris terpilih.
     */
    private class RowCellRenderer extends DefaultTableCellRenderer {
        private boolean selectedRow;
        private boolean hovered;
        private boolean alternate;

        private RowCellRenderer() {
            setOpaque(false);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                table, value, isSelected, hasFocus, row, column
            );
            this.selectedRow = isSelected;
            this.hovered = (!isSelected && row == hoveredRow);
            this.alternate = (!isSelected && row % 2 == 1);

            lbl.setFont(new Font("Monospaced", isSelected ? Font.BOLD : Font.PLAIN, 15));
            lbl.setForeground(isSelected ? TEXT_SELECTED : TEXT_PRIMARY);
            lbl.setHorizontalAlignment(column == 0 ? SwingConstants.LEFT : SwingConstants.CENTER);
            lbl.setBorder(column == 0
                ? BorderFactory.createEmptyBorder(0, 16, 0, 8)
                : BorderFactory.createEmptyBorder(0, 8, 0, 8));
            return lbl;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2d = (Graphics2D) g;
            if (selectedRow) {
                g2d.setColor(TABLE_ROW_SELECTED);
                g2d.fillRect(0, 0, getWidth(), getHeight());
            } else if (hovered) {
                g2d.setColor(TABLE_ROW_HOVER);
                g2d.fillRect(0, 0, getWidth(), getHeight());
            } else if (alternate) {
                g2d.setColor(TABLE_ROW_ALT);
                g2d.fillRect(0, 0, getWidth(), getHeight());
            }
            super.paintComponent(g);
        }
    }
}
