/*~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
Project    : Eco Warrior
Filename   : MainFrame.java
Programmer : Muhammad Rian Anugrah
Email      : rian22anugrah@student.upi.edu
Description: Frame utama aplikasi dengan navigasi halaman CardLayout.
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~*/

package view;

import java.awt.CardLayout;
import java.awt.Dimension;
import javax.swing.JFrame;
import javax.swing.JPanel;

import model.GameConfig;
import presenter.PageNavigator;

public class MainFrame extends JFrame implements PageNavigator {
    private final CardLayout cardLayout;
    private final JPanel container;

    public MainFrame() {
        setTitle(GameConfig.get("game.title"));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        cardLayout = new CardLayout();
        container = new JPanel(cardLayout);

        // Ukuran dari config adalah ukuran area konten (peta) agar tidak terpotong oleh title bar/border.
        container.setPreferredSize(new Dimension(
            GameConfig.getInt("game.width"),
            GameConfig.getInt("game.height")
        ));
        setContentPane(container);

        pack();
        setLocationRelativeTo(null);
    }

    public void addPage(JPanel page, String name) {
        container.add(page, name);
    }

    @Override
    public void showPage(String name) {
        cardLayout.show(container, name);
    }
}
