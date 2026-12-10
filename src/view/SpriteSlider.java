package view;

import javax.swing.JComponent;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.function.IntConsumer;

/**
 * Komponen slider berbasis aset sprite (track {@code BigBar_Base}, fill {@code BigBar_Fill},
 * dan knob {@code TinyRoundBlueButton}). Bersifat pasif dan meneruskan perubahan nilai ke listener.
 */
public class SpriteSlider extends JComponent {
    private static final int TRACK_PADDING_X = 12;

    private final BufferedImage bakedTrackBase;
    private final BufferedImage bakedTrackFill;
    private final BufferedImage knobImage;
    private final int trackHeight;
    private final int knobSize;

    private int value = 80;
    private IntConsumer changeListener;

    /**
     * Membuat slider sprite dengan ukuran tertentu.
     *
     * @param trackBaseImg sprite dasar bar
     * @param trackFillImg sprite isi bar
     * @param knobImg      sprite tombol knob
     * @param width        lebar total komponen
     * @param height       tinggi total komponen
     */
    public SpriteSlider(BufferedImage trackBaseImg, BufferedImage trackFillImg,
                        BufferedImage knobImg, int width, int height) {
        this.knobImage = knobImg;
        this.trackHeight = Math.max(18, height - 10);
        this.knobSize = Math.max(22, height - 2);

        int trackW = Math.max(40, width - TRACK_PADDING_X * 2);
        this.bakedTrackBase = UiSpriteRenderer.buildThreeSliceBarImage(trackBaseImg, trackW, trackHeight);
        this.bakedTrackFill = UiSpriteRenderer.buildThreeSliceBarImage(trackFillImg, trackW, trackHeight);

        setOpaque(false);
        setFocusable(false);
        setPreferredSize(new Dimension(width, height));
        setMinimumSize(new Dimension(width, height));
        setMaximumSize(new Dimension(width, height));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        MouseAdapter mouseHandler = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                updateFromMouseX(e.getX());
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                updateFromMouseX(e.getX());
            }
        };
        addMouseListener(mouseHandler);
        addMouseMotionListener(mouseHandler);
    }

    public int getValue() {
        return value;
    }

    public void setValue(int value) {
        int clamped = Math.max(0, Math.min(100, value));
        if (this.value != clamped) {
            this.value = clamped;
            repaint();
        }
    }

    public void setOnValueChanged(IntConsumer listener) {
        this.changeListener = listener;
    }

    private void updateFromMouseX(int mouseX) {
        int trackW = Math.max(1, getWidth() - TRACK_PADDING_X * 2);
        double ratio = (mouseX - TRACK_PADDING_X) / (double) trackW;
        int newValue = (int) Math.round(Math.max(0.0, Math.min(1.0, ratio)) * 100.0);
        if (newValue != this.value) {
            this.value = newValue;
            repaint();
            if (changeListener != null) {
                changeListener.accept(this.value);
            }
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g.create();
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        int w = getWidth();
        int h = getHeight();
        int trackX = TRACK_PADDING_X;
        int trackW = Math.max(1, w - TRACK_PADDING_X * 2);
        int trackY = (h - trackHeight) / 2;

        if (bakedTrackBase != null) {
            g2d.drawImage(bakedTrackBase, trackX, trackY, trackW, trackHeight, null);
        }

        if (bakedTrackFill != null && value > 0) {
            int fillW = (int) Math.round(trackW * (value / 100.0));
            if (fillW > 0) {
                g2d.drawImage(
                    bakedTrackFill,
                    trackX, trackY, trackX + fillW, trackY + trackHeight,
                    0, 0, Math.min(bakedTrackFill.getWidth(), fillW), bakedTrackFill.getHeight(),
                    null
                );
            }
        }

        if (knobImage != null) {
            int knobX = trackX + (int) Math.round(trackW * (value / 100.0)) - (knobSize / 2);
            knobX = Math.max(0, Math.min(w - knobSize, knobX));
            int knobY = (h - knobSize) / 2;
            g2d.drawImage(knobImage, knobX, knobY, knobSize, knobSize, null);
        }

        g2d.dispose();
    }
}
