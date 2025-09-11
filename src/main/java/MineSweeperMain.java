import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;

public class MineSweeperMain {
    public static void main(String[] args) {

        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                new GameManager();
            }
        });
    }
}
