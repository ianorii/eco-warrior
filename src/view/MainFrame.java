package view;

import java.awt.CardLayout;
import javax.swing.JFrame;
import javax.swing.JPanel;

public class MainFrame extends JFrame {
    private CardLayout cardLayout;
    private JPanel container;

    // Constructor
    public MainFrame(String title, int width, int height) {
        setTitle(title);
        setSize(width, height);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        cardLayout = new CardLayout();
        container = new JPanel(cardLayout);
        setContentPane(container);
    }

    // Memasukan halaman (JPanel) ke dalam frame
    public void addPage(JPanel page, String name) {
        container.add(page, name);
    }

    // Berpindah/menampilkan halaman tertentu
    public void showPage(String name) {
        cardLayout.show(container, name);
    }
}
