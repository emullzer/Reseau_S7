import controller.GameController;
import view.SwingView;

import javax.swing.SwingUtilities;

public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            SwingView view = new SwingView();
            view.setListener(new GameController(view));
            view.show();
        });
    }
}