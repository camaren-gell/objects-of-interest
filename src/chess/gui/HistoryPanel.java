package chess.gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

/** Side panel with the move history, captured pieces, and an Undo button. */
public class HistoryPanel extends JPanel {

    private final JTextArea moves = new JTextArea();
    private final JLabel whiteCaptured = new JLabel(" ");
    private final JLabel blackCaptured = new JLabel(" ");
    private final JButton undo = new JButton("Undo");

    /** Builds the panel; onUndo runs when the Undo button is clicked. */
    public HistoryPanel(Runnable onUndo) {
        setLayout(new BorderLayout(5, 5));
        setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        setPreferredSize(new Dimension(210, 0));

        JLabel title = new JLabel("Move History", JLabel.CENTER);
        title.setFont(new Font("Arial", Font.BOLD, 16));
        add(title, BorderLayout.NORTH);

        moves.setEditable(false);
        moves.setFont(new Font("Monospaced", Font.PLAIN, 13));
        add(new JScrollPane(moves), BorderLayout.CENTER);

        whiteCaptured.setFont(new Font("Serif", Font.PLAIN, 22));
        blackCaptured.setFont(new Font("Serif", Font.PLAIN, 22));

        JPanel south = new JPanel();
        south.setLayout(new BoxLayout(south, BoxLayout.Y_AXIS));
        south.add(new JLabel("Captured by White:"));
        south.add(whiteCaptured);
        south.add(new JLabel("Captured by Black:"));
        south.add(blackCaptured);
        south.add(undo);
        add(south, BorderLayout.SOUTH);

        undo.addActionListener(e -> onUndo.run());
    }

    /** Refreshes the move list, captured pieces, and Undo button state. */
    public void update(List<String> lines, String byWhite, String byBlack, boolean canUndo) {
        moves.setText(String.join("\n", lines));
        moves.setCaretPosition(moves.getDocument().getLength());
        whiteCaptured.setText(byWhite.isEmpty() ? " " : byWhite);
        blackCaptured.setText(byBlack.isEmpty() ? " " : byBlack);
        undo.setEnabled(canUndo);
    }
}