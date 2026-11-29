
package chess.gui;

import javax.swing.*;
import java.awt.*;

public class SettingsWindow extends JDialog {

    private JComboBox<String> boardStyle;
    private JComboBox<String> pieceStyle;
    private JComboBox<String> boardSize;

    // Extra credit: computer opponent controls
    private JCheckBox aiEnabled;
    private JComboBox<String> aiDifficulty;

    public SettingsWindow(ChessboardGUI chessboard) {

        super(chessboard, "Chess Settings", false);

        setLayout(new BorderLayout(10, 10));

        // Extra credit: 6 rows to fit the computer opponent and online options
        JPanel settingsPanel = new JPanel(
                new GridLayout(6, 2, 10, 15)
        );

        settingsPanel.setBorder(
                BorderFactory.createEmptyBorder(
                        20, 20, 20, 20
                )
        );

        // Board Style
        settingsPanel.add(
                new JLabel("Board Style:")
        );

        boardStyle = new JComboBox<>(
                new String[]{
                        "Spider-Man",
                        "Wooden",
                        "Marble"
                }
        );

        boardStyle.setSelectedItem("Spider-Man");

        settingsPanel.add(boardStyle);

        // Chess Piece Colors
        settingsPanel.add(
                new JLabel("Piece Colors:")
        );

        pieceStyle = new JComboBox<>(
                new String[]{
                        "Black & Green",
                        "Black & White",
                        "Gold & Silver",
                        "Blue & Red"
                }
        );

        pieceStyle.setSelectedItem("Black & Green");

        settingsPanel.add(pieceStyle);

        // Board Size
        settingsPanel.add(
                new JLabel("Board Size:")
        );

        boardSize = new JComboBox<>(
                new String[]{
                        "Small",
                        "Medium",
                        "Large"
                }
        );

        boardSize.setSelectedItem("Medium");

        settingsPanel.add(boardSize);

        // Extra credit: Computer Opponent (plays Black)
        settingsPanel.add(
                new JLabel("Computer Opponent:")
        );

        aiEnabled = new JCheckBox("Play vs Computer (Black)");

        // Show the current setting when the window opens.
        aiEnabled.setSelected(chessboard.isAiEnabled());

        settingsPanel.add(aiEnabled);

        // Extra credit: Difficulty
        settingsPanel.add(
                new JLabel("Difficulty:")
        );

        aiDifficulty = new JComboBox<>(
                new String[]{
                        "Easy",
                        "Medium",
                        "Hard"
                }
        );

        aiDifficulty.setSelectedItem(chessboard.getAiDifficulty());

        // Difficulty only matters when the computer is turned on.
        aiDifficulty.setEnabled(aiEnabled.isSelected());

        aiEnabled.addActionListener(e ->
                aiDifficulty.setEnabled(aiEnabled.isSelected())
        );

        settingsPanel.add(aiDifficulty);

        // Extra credit: online multiplayer
        settingsPanel.add(
                new JLabel("Online Multiplayer:")
        );

        JButton onlineButton = new JButton(
                chessboard.isOnlineActive()
                        ? "Manage online game..."
                        : "Play Online..."
        );

        onlineButton.addActionListener(e ->
                new OnlineDialog(chessboard).setVisible(true)
        );

        settingsPanel.add(onlineButton);

        add(settingsPanel, BorderLayout.CENTER);

        // Apply Button
        JButton applyButton = new JButton("Apply");

        applyButton.addActionListener(e -> {

            chessboard.applySettings(
                    (String) boardStyle.getSelectedItem(),
                    (String) pieceStyle.getSelectedItem(),
                    (String) boardSize.getSelectedItem()
            );

            // Extra credit: turn the computer opponent on or off.
            chessboard.setAiOptions(
                    aiEnabled.isSelected(),
                    (String) aiDifficulty.getSelectedItem()
            );

        });

        JPanel buttonPanel = new JPanel();

        buttonPanel.add(applyButton);

        add(buttonPanel, BorderLayout.SOUTH);

        pack();

        setResizable(false);

        setLocationRelativeTo(chessboard);
    }
}