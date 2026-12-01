
package chess.gui;

import chess.ai.AIPlayer;
import chess.board.Board;
import chess.board.Position;
import chess.net.NetworkGame;
import chess.pieces.Piece;
import chess.utils.GameStorage;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Phase 3 Swing chess interface.
 * Connects the board rules to the
 * customizable chessboard and game menu controls.
 */
public class ChessboardGUI extends JFrame {

    private static final int SIZE = 8;
    private static final Color SELECTED =
            new Color(255, 235, 90);

    private final Board board;
    private final JButton[][] squares =
            new JButton[SIZE][SIZE];
    private final JPanel chessboard;

    private final JLabel turnLabel =
            new JLabel("White's Turn", SwingConstants.CENTER);

    // Extra credit: coordinate labels, kept so they can flip for Black.
    private final JLabel[] rankLabels = new JLabel[SIZE];
    private final JLabel[] fileLabels = new JLabel[SIZE];

    private chess.pieces.Color currentTurn =
            chess.pieces.Color.WHITE;

    private Position selectedPosition;
    private BufferedImage spiderEyesLogo;

    private String currentBoardStyle = "Spider-Man";
    private String currentPieceStyle = "Black & Green";
    private String currentBoardSize = "Medium";

    // Extra credit: computer opponent (plays Black)
    private final AIPlayer ai = new AIPlayer();
    private boolean aiEnabled = false;
    private boolean aiThinking = false;
    private AIPlayer.Difficulty aiDifficulty = AIPlayer.Difficulty.MEDIUM;

    // Extra credit: online multiplayer
    private final NetworkGame net = new NetworkGame();
    private boolean onlineActive = false;
    private boolean onlineConnected = false;
    private boolean applyingRemoteMove = false;
    private chess.pieces.Color onlineColor = chess.pieces.Color.WHITE;

    // Extra credit: online game over and replay state
    private boolean gameOver = false;
    private boolean localWantsReplay = false;
    private boolean remoteWantsReplay = false;

    // Extra credit: move history, captured pieces, and undo
    private record MoveRecord(Position from, Position to, Piece moved,
                              Piece captured, chess.pieces.Color mover) { }
    private final List<MoveRecord> history = new ArrayList<>();
    private final HistoryPanel historyPanel = new HistoryPanel(this::handleUndo);

    /**
     * Constructs the customizable chessboard
     * and attaches input handlers.
     */
    public ChessboardGUI() {

        board = new Board();
        loadSpiderEyesLogo();

        setTitle("Spider-Man Chess - Phase 3");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        // Top panel: Game Menu on the left, turn in the middle, Settings on the right.
        JPanel topPanel = new JPanel(new BorderLayout());

        turnLabel.setFont(
                new Font("Arial", Font.BOLD, 18)
        );

        GameMenuButton gameMenuButton = new GameMenuButton(
                this::handleNewGame,
                this::handleSaveGame,
                this::handleLoadGame
        );

        JButton settingsButton = new JButton("Settings");

        settingsButton.addActionListener(e -> {
            SettingsWindow settings =
                    new SettingsWindow(this);
            settings.setVisible(true);
        });

        topPanel.add(gameMenuButton, BorderLayout.WEST);
        topPanel.add(turnLabel, BorderLayout.CENTER);
        topPanel.add(settingsButton, BorderLayout.EAST);
        add(topPanel, BorderLayout.NORTH);

        // Extra credit: move history and captured pieces panel.
        add(historyPanel, BorderLayout.EAST);

        // Draw the Spider-Man watermark behind the board.
        chessboard = new JPanel(new GridLayout(SIZE, SIZE, 0, 0)) {

            @Override
            protected void paintComponent(Graphics g) {

                super.paintComponent(g);

                if ("Spider-Man".equals(currentBoardStyle)
                        && spiderEyesLogo != null) {

                    Graphics2D g2 =
                            (Graphics2D) g.create();

                    g2.setRenderingHint(
                            RenderingHints.KEY_INTERPOLATION,
                            RenderingHints.VALUE_INTERPOLATION_BILINEAR
                    );

                    g2.setComposite(
                            AlphaComposite.getInstance(
                                    AlphaComposite.SRC_OVER,
                                    0.55f
                            )
                    );

                    int logoSize = (int) (
                            Math.min(getWidth(), getHeight()) * 0.60
                    );

                    int x = (getWidth() - logoSize) / 2;
                    int y = (getHeight() - logoSize) / 2;

                    g2.drawImage(
                            spiderEyesLogo,
                            x, y,
                            logoSize, logoSize,
                            this
                    );

                    g2.dispose();
                }
            }
        };

        chessboard.setOpaque(true);
        chessboard.setPreferredSize(
                new Dimension(600, 600)
        );

        // Create 64 clickable squares.
        for (int row = 0; row < SIZE; row++) {

            for (int col = 0; col < SIZE; col++) {

                JButton square = new SpiderSquare();

                square.setMargin(
                        new Insets(0, 0, 0, 0)
                );

                square.setFont(
                        new Font("Serif", Font.PLAIN, 54)
                );

                final int displayRow = row;
                final int displayCol = col;

                // Extra credit: ignore human clicks while the computer plays Black
                // or while it is the online opponent's turn. The clicked square is
                // converted to a real board square, since Black's view is flipped.
                square.addActionListener(e -> {
                    if (aiThinking || blockedByOnline() || (aiEnabled
                            && currentTurn == chess.pieces.Color.BLACK)) {
                        return;
                    }
                    handleSquareClick(
                            boardRow(displayRow),
                            boardCol(displayCol)
                    );
                });

                squares[row][col] = square;
                chessboard.add(square);
            }
        }

        // Add coordinate labels.
        JPanel labelsAndBoard =
                new JPanel(new BorderLayout());

        JPanel rows =
                new JPanel(new GridLayout(SIZE, 1));

        for (int i = 0; i < SIZE; i++) {

            JLabel label = new JLabel(
                    " " + (8 - i) + " ",
                    SwingConstants.CENTER
            );

            label.setFont(
                    new Font("Arial", Font.BOLD, 16)
            );

            rankLabels[i] = label;
            rows.add(label);
        }

        JPanel columns =
                new JPanel(new GridLayout(1, SIZE));

        for (int i = 0; i < SIZE; i++) {

            JLabel label = new JLabel(
                    String.valueOf((char) ('A' + i)),
                    SwingConstants.CENTER
            );

            label.setFont(
                    new Font("Arial", Font.BOLD, 16)
            );

            fileLabels[i] = label;
            columns.add(label);
        }

        JPanel bottom = new JPanel(new BorderLayout());

        JLabel corner = new JLabel(" 8 ");

        corner.setFont(
                new Font("Arial", Font.BOLD, 16)
        );

        corner.setForeground(bottom.getBackground());

        bottom.add(corner, BorderLayout.WEST);
        bottom.add(columns, BorderLayout.CENTER);

        labelsAndBoard.add(rows, BorderLayout.WEST);
        labelsAndBoard.add(chessboard, BorderLayout.CENTER);
        labelsAndBoard.add(bottom, BorderLayout.SOUTH);

        add(labelsAndBoard, BorderLayout.CENTER);

        applyBoardAppearance();
        updateBoard();

        pack();
        setLocationRelativeTo(null);
    }

    /**
     * Resets the game to the initial chess positions.
     */
    private void handleNewGame() {

        history.clear();
        board.initializeBoard();
        currentTurn = chess.pieces.Color.WHITE;
        selectedPosition = null;

        // Extra credit: a new game clears any pending online game over or replay.
        gameOver = false;
        localWantsReplay = false;
        remoteWantsReplay = false;

        updateBoard();

        // Extra credit: tell the online opponent to reset too.
        if (onlineActive && !applyingRemoteMove) {
            net.sendNewGame();
        }
    }

    /**
     * Saves the current board and player turn.
     */
    private void handleSaveGame() {

        JFileChooser chooser = new JFileChooser();

        if (chooser.showSaveDialog(this)
                == JFileChooser.APPROVE_OPTION) {

            try {

                GameStorage.save(
                        board,
                        currentTurn,
                        chooser.getSelectedFile()
                );

                JOptionPane.showMessageDialog(
                        this,
                        "Game saved successfully!"
                );

            } catch (IOException ex) {

                JOptionPane.showMessageDialog(
                        this,
                        "Failed to save game: " + ex.getMessage(),
                        "Error",
                        JOptionPane.ERROR_MESSAGE
                );
            }
        }
    }

    /**
     * Loads a saved board and restores the player turn.
     */
    private void handleLoadGame() {

        // Extra credit: loading would put the two online boards out of sync.
        if (onlineActive) {
            JOptionPane.showMessageDialog(this,
                    "Load Game is not available during an online game.");
            return;
        }

        JFileChooser chooser = new JFileChooser();

        if (chooser.showOpenDialog(this)
                == JFileChooser.APPROVE_OPTION) {

            try {

                currentTurn = GameStorage.load(
                        chooser.getSelectedFile(),
                        board
                );

                selectedPosition = null;
                history.clear();
                gameOver = board.isCheckmate(currentTurn);
                updateBoard();

                JOptionPane.showMessageDialog(
                        this,
                        "Game loaded successfully!"
                );

                // Extra credit: let the computer move if Black is to play.
                maybeAiMove();

            } catch (IOException ex) {

                JOptionPane.showMessageDialog(
                        this,
                        "Failed to load game: " + ex.getMessage(),
                        "Error",
                        JOptionPane.ERROR_MESSAGE
                );
            }
        }
    }

    /**
     * Handles selecting and moving chess pieces.
     *
     * @param row clicked row
     * @param col clicked column
     */
    private void handleSquareClick(int row, int col) {
        if (gameOver) {
            return;
        }

        Position destination =
                new Position(row, col);

        Piece target =
                board.getPiece(destination);

        // First click selects a piece.
        if (selectedPosition == null) {

            if (target != null
                    && target.getColor() == currentTurn) {

                selectedPosition = destination;
                updateBoard();
            }

            return;
        }

        // Clicking the selected piece cancels selection.
        if (selectedPosition.getRow() == row
                && selectedPosition.getColumn() == col) {

            selectedPosition = null;
            updateBoard();
            return;
        }

        Piece movingPiece =
                board.getPiece(selectedPosition);

        if (movingPiece == null) {

            selectedPosition = null;
            updateBoard();
            return;
        }

        // Clicking a friendly piece changes selection.
        if (target != null
                && target.getColor() == movingPiece.getColor()) {

            selectedPosition = destination;
            updateBoard();
            return;
        }

        playMove(selectedPosition, destination);
    }

    /** Applies a move from a human, the computer, or the remote opponent. */
    private void playMove(Position from, Position to) {
        if (gameOver || !from.isInBounds() || !to.isInBounds()) {
            return;
        }
        Piece movingPiece = board.getPiece(from);
        if (movingPiece == null || movingPiece.getColor() != currentTurn) {
            return;
        }
        Piece capturedPiece = board.getPiece(to);
        if (!board.movePiece(from, to)) {
            if (!applyingRemoteMove) {
                turnLabel.setText(turnLabel.getText().replace(" — Illegal move", "") + " — Illegal move");
            }
            return;
        }
        history.add(new MoveRecord(from, to, movingPiece, capturedPiece, currentTurn));

        if (onlineActive && !applyingRemoteMove) {
            net.sendMove(from, to);
        }

        selectedPosition = null;
        currentTurn = currentTurn == chess.pieces.Color.WHITE
                ? chess.pieces.Color.BLACK : chess.pieces.Color.WHITE;
        gameOver = board.isCheckmate(currentTurn);
        updateBoard();

        if (gameOver) {
            if (onlineActive) {
                onlineGameOver(movingPiece.getColor());
                return;
            }

            String winner =
                    movingPiece.getColor()
                    == chess.pieces.Color.WHITE
                    ? "White"
                    : "Black";

            Object[] localOptions = {"Play Again", "Quit"};

            int localChoice = JOptionPane.showOptionDialog(
                    this,
                    winner
                            + " wins by checkmate!",
                    "Game Over",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.INFORMATION_MESSAGE,
                    null,
                    localOptions,
                    localOptions[0]
            );

            // Play Again resets the board; Quit (or closing the dialog) exits.
            if (localChoice == 0) {
                resetForLocalPlay();
                maybeAiMove();
            } else {
                dispose();
                System.exit(0);
            }
            return;
        }

        // Extra credit: let the computer reply if it is Black's turn.
        maybeAiMove();
    }

    /**
     * Extra credit: called by SettingsWindow to turn the
     * computer opponent on or off and set its difficulty.
     *
     * @param enabled true if the computer should play Black
     * @param difficulty "Easy", "Medium", or "Hard"
     */
    public void setAiOptions(boolean enabled, String difficulty) {

        // Extra credit: the computer is not available during an online game.
        if (onlineActive) {
            aiEnabled = false;
            return;
        }

        aiEnabled = enabled;
        aiDifficulty = AIPlayer.Difficulty.valueOf(
                difficulty.toUpperCase()
        );

        maybeAiMove();
    }

    /**
     * Extra credit: returns true if the computer opponent is on.
     *
     * @return whether the computer plays Black
     */
    public boolean isAiEnabled() {
        return aiEnabled;
    }

    /**
     * Extra credit: returns the difficulty as "Easy", "Medium", or "Hard".
     *
     * @return the current difficulty name
     */
    public String getAiDifficulty() {

        String name = aiDifficulty.name();

        return name.charAt(0) + name.substring(1).toLowerCase();
    }

    /**
     * Extra credit: plays Black's move after a short delay
     * when the computer opponent is on and it is Black's turn.
     */
    private void maybeAiMove() {

        if (gameOver || !aiEnabled || aiThinking
                || currentTurn != chess.pieces.Color.BLACK) {
            return;
        }

        aiThinking = true;

        Timer timer = new Timer(500, e -> {

            aiThinking = false;

            if (gameOver || !aiEnabled
                    || currentTurn != chess.pieces.Color.BLACK) {
                return;
            }

            AIPlayer.Move move = ai.chooseMove(
                    board,
                    chess.pieces.Color.BLACK,
                    aiDifficulty
            );

            if (move == null) {
                return;
            }

            playMove(move.from(), move.to());
        });

        timer.setRepeats(false);
        timer.start();
    }

    // Extra credit: true when the board is shown from Black's side (online joiner).
    private boolean isFlipped() {
        return onlineActive && onlineColor == chess.pieces.Color.BLACK;
    }

    // Extra credit: converts a screen row to the real board row.
    private int boardRow(int displayRow) {
        return isFlipped() ? SIZE - 1 - displayRow : displayRow;
    }

    // Extra credit: converts a screen column to the real board column.
    private int boardCol(int displayCol) {
        return isFlipped() ? SIZE - 1 - displayCol : displayCol;
    }

    // Extra credit: true when a click should be ignored because of the online game.
    private boolean blockedByOnline() {
        return onlineActive
                && (gameOver || !onlineConnected || currentTurn != onlineColor);
    }

    // Extra credit: true while an online game is hosted, joined, or connected.
    public boolean isOnlineActive() {
        return onlineActive;
    }

    // Extra credit: host a game and play White.
    public void startHosting(int port) {

        disconnectOnline();
        prepareOnlineGame(chess.pieces.Color.WHITE);

        try {
            net.host(port, onlineListener());
            onlineActive = true;
            updateOnlineTitle();

            JOptionPane.showMessageDialog(this,
                    "Waiting for an opponent on port " + port + ".\n"
                    + "Tell them to join with this address: "
                    + NetworkGame.localAddress());

        } catch (IOException ex) {

            JOptionPane.showMessageDialog(this,
                    "Could not start hosting: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Extra credit: join a host and play Black (the board is flipped for Black).
    public void joinGame(String host, int port) {

        disconnectOnline();
        prepareOnlineGame(chess.pieces.Color.BLACK);

        onlineActive = true;
        updateOnlineTitle();
        updateBoard();

        net.join(host, port, onlineListener());
    }

    // Extra credit: leave the online game and go back to local play.
    public void disconnectOnline() {

        net.close();
        onlineActive = false;
        onlineConnected = false;
        gameOver = false;
        localWantsReplay = false;
        remoteWantsReplay = false;
        updateOnlineTitle();
        updateBoard();
    }

    // Extra credit: starts both sides from a fresh board.
    private void prepareOnlineGame(chess.pieces.Color color) {

        history.clear();
        aiEnabled = false;
        board.initializeBoard();
        currentTurn = chess.pieces.Color.WHITE;
        selectedPosition = null;
        onlineColor = color;
        gameOver = false;
        localWantsReplay = false;
        remoteWantsReplay = false;

        updateBoard();
    }

    // Extra credit: shows the online status in the window title.
    private void updateOnlineTitle() {

        if (!onlineActive) {
            setTitle("Spider-Man Chess - Phase 3");
            return;
        }

        String side = onlineColor == chess.pieces.Color.WHITE
                ? "White" : "Black";

        setTitle("Spider-Man Chess - Online (" + side + ")"
                + (onlineConnected ? "" : " - waiting for opponent"));
    }

    // Extra credit: applies the opponent's move using the same rules as local play.
    private void applyRemoteMove(Position from, Position to) {

        if (!onlineActive || currentTurn == onlineColor) {
            return;
        }
        applyingRemoteMove = true;

        try {
            playMove(from, to);
        } finally {
            applyingRemoteMove = false;
        }
    }

    // Extra credit: tells each online player if they won or lost, then offers a replay.
    private void onlineGameOver(chess.pieces.Color winner) {

        gameOver = true;
        boolean won = winner == onlineColor;

        String message = won
                ? "You won by checkmate!"
                : "You lost by checkmate.";

        Object[] options = {"Play Again", "Quit"};

        int choice = JOptionPane.showOptionDialog(
                this,
                message,
                won ? "Victory" : "Defeat",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.INFORMATION_MESSAGE,
                null,
                options,
                options[0]
        );

        // The opponent may have left while this window was open.
        if (!onlineActive) {
            return;
        }

        if (choice == 0) {

            localWantsReplay = true;
            net.sendReplay();

            if (remoteWantsReplay) {
                startReplay();
            } else {
                turnLabel.setText("Waiting for your opponent to play again...");
            }

        } else {

            disconnectOnline();
            resetForLocalPlay();
        }
    }

    // Extra credit: resets the board for a rematch once both players agree.
    private void startReplay() {

        history.clear();
        localWantsReplay = false;
        remoteWantsReplay = false;
        gameOver = false;

        board.initializeBoard();
        currentTurn = chess.pieces.Color.WHITE;
        selectedPosition = null;

        updateBoard();
    }

    // Extra credit: goes back to local play with a fresh board.
    private void resetForLocalPlay() {

        history.clear();
        gameOver = false;
        localWantsReplay = false;
        remoteWantsReplay = false;

        board.initializeBoard();
        currentTurn = chess.pieces.Color.WHITE;
        selectedPosition = null;

        updateBoard();
    }

    // Extra credit: reacts to events from the network connection.
    private NetworkGame.Listener onlineListener() {

        return new NetworkGame.Listener() {

            @Override
            public void onConnected() {

                onlineConnected = true;
                updateOnlineTitle();

                JOptionPane.showMessageDialog(ChessboardGUI.this,
                        "Connected! You are "
                        + (onlineColor == chess.pieces.Color.WHITE
                                ? "White" : "Black") + ".");
            }

            @Override
            public void onMove(Position from, Position to) {
                applyRemoteMove(from, to);
            }

            @Override
            public void onNewGame() {

                applyingRemoteMove = true;

                try {
                    handleNewGame();
                } finally {
                    applyingRemoteMove = false;
                }
            }

            @Override
            public void onReplay() {

                remoteWantsReplay = true;

                if (localWantsReplay) {
                    startReplay();
                }
            }

            @Override
            public void onDisconnected(String reason) {

                onlineActive = false;
                onlineConnected = false;
                updateOnlineTitle();
                resetForLocalPlay();

                JOptionPane.showMessageDialog(ChessboardGUI.this,
                        reason + "\nYou are back in local play with a new game.");
            }
        };
    }

    // Extra credit: reverts the last move, including any captured piece.
    private void handleUndo() {

        if (history.isEmpty() || onlineActive || aiThinking) {
            return;
        }

        // Against the computer, undo both its reply and the player's move.
        int steps = (aiEnabled && history.size() >= 2
                && history.get(history.size() - 1).mover() == chess.pieces.Color.BLACK)
                ? 2 : 1;

        for (int i = 0; i < steps; i++) {
            MoveRecord r = history.remove(history.size() - 1);
            r.moved().move(r.from());
            board.setPiece(r.from(), r.moved());
            board.setPiece(r.to(), r.captured());
            currentTurn = r.mover();
        }

        gameOver = false;
        selectedPosition = null;
        updateBoard();
    }

    // Extra credit: true if the selected piece can legally move to this square.
    private boolean isLegalTarget(int row, int col) {

        if (selectedPosition == null) {
            return false;
        }

        Position to = new Position(row, col);

        return !to.equals(selectedPosition)
                && board.isLegalMove(selectedPosition, to);
    }

    // Extra credit: refreshes the history panel from the move list.
    private void refreshHistoryPanel() {

        List<String> lines = new ArrayList<>();
        StringBuilder byWhite = new StringBuilder();
        StringBuilder byBlack = new StringBuilder();

        for (int i = 0; i < history.size(); i++) {

            MoveRecord r = history.get(i);
            String line = (i + 1) + ". " + r.moved().getSymbol()
                    + " " + r.from() + " \u2192 " + r.to();

            if (r.captured() != null) {
                line += " x " + r.captured().getSymbol();
                (r.mover() == chess.pieces.Color.WHITE ? byWhite : byBlack)
                        .append(getPieceSymbol(r.captured()));
            }

            lines.add(line);
        }

        historyPanel.update(lines, byWhite.toString(), byBlack.toString(),
                !history.isEmpty() && !onlineActive && !aiThinking);
    }

    /**
     * Updates the board pieces, selected square,
     * and current turn display.
     */
    public void updateBoard() {

        Color[] boardColors = getBoardColors();

        // Extra credit: flip the coordinate labels for Black's view.
        for (int i = 0; i < SIZE; i++) {
            rankLabels[i].setText(
                    " " + (isFlipped() ? i + 1 : 8 - i) + " "
            );
            fileLabels[i].setText(String.valueOf(
                    (char) ('A' + (isFlipped() ? SIZE - 1 - i : i))
            ));
        }

        for (int displayRow = 0; displayRow < SIZE; displayRow++) {

            for (int displayCol = 0; displayCol < SIZE; displayCol++) {

                // Extra credit: the screen square shows this real board square.
                int row = boardRow(displayRow);
                int col = boardCol(displayCol);

                JButton square = squares[displayRow][displayCol];

                boolean legal = !(selectedPosition != null
                        && selectedPosition.getRow() == row
                        && selectedPosition.getColumn() == col)
                        && isLegalTarget(row, col);
                ((SpiderSquare) square).setLegalTarget(legal);

                boolean selected =
                        selectedPosition != null
                        && selectedPosition.getRow() == row
                        && selectedPosition.getColumn() == col;

                if (selected) {

                    square.setBackground(SELECTED);

                } else if (isLegalTarget(row, col)) {

                    // Green for an empty square, red for a capture.
                    square.setBackground(
                            board.getPiece(new Position(row, col)) == null
                            ? new Color(110, 210, 110)
                            : new Color(235, 90, 90)
                    );

                } else {

                    square.setBackground(
                            boardColors[(displayRow + displayCol) % 2]
                    );
                }

                Piece piece = board.getPiece(
                        new Position(row, col)
                );

                square.setText(
                        piece == null
                        ? ""
                        : getPieceSymbol(piece)
                );

                if (piece != null) {
                    square.setForeground(
                            getPieceColor(piece)
                    );
                }
            }
        }

        String side = currentTurn == chess.pieces.Color.WHITE ? "White" : "Black";
        String status = side + "'s Turn";
        if (gameOver) {
            String winner = currentTurn == chess.pieces.Color.WHITE ? "Black" : "White";
            status = "Checkmate — " + winner + " wins";
        } else if (board.isInCheck(currentTurn)) {
            status += " — Check";
        }
        turnLabel.setText(status);

        chessboard.repaint();
        refreshHistoryPanel();
    }

    /**
     * Applies customization choices from SettingsWindow.
     *
     * @param boardStyle selected board theme
     * @param pieceStyle selected piece color theme
     * @param boardSize selected board size
     */
    public void applySettings(
            String boardStyle,
            String pieceStyle,
            String boardSize) {

        currentBoardStyle = boardStyle;
        currentPieceStyle = pieceStyle;
        currentBoardSize = boardSize;

        int dimension;

        switch (currentBoardSize) {

            case "Small":
                dimension = 480;
                break;

            case "Large":
                dimension = 720;
                break;

            case "Medium":
            default:
                dimension = 600;
                break;
        }

        chessboard.setPreferredSize(
                new Dimension(dimension, dimension)
        );

        int fontSize = dimension / 11;

        for (int row = 0; row < SIZE; row++) {

            for (int col = 0; col < SIZE; col++) {

                squares[row][col].setFont(
                        new Font(
                                "Serif",
                                Font.PLAIN,
                                fontSize
                        )
                );
            }
        }

        applyBoardAppearance();
        updateBoard();

        chessboard.revalidate();
        revalidate();

        pack();
        setLocationRelativeTo(null);
    }

    /**
     * Updates chessboard colors for the selected theme.
     */
    private void applyBoardAppearance() {

        Color[] colors = getBoardColors();

        for (int row = 0; row < SIZE; row++) {

            for (int col = 0; col < SIZE; col++) {

                squares[row][col].setBackground(
                        colors[(row + col) % 2]
                );
            }
        }

        chessboard.repaint();
    }

    /**
     * Returns the light and dark colors for the current theme.
     *
     * @return two alternating square colors
     */
    private Color[] getBoardColors() {

        switch (currentBoardStyle) {

            case "Marble":
                return new Color[]{
                        new Color(235, 235, 235),
                        new Color(125, 130, 140)
                };

            case "Wooden":
                return new Color[]{
                        new Color(240, 217, 181),
                        new Color(181, 136, 99)
                };

            case "Spider-Man":
            default:
                return new Color[]{
                        new Color(195, 35, 48),
                        new Color(23, 65, 130)
                };
        }
    }

    /**
     * Loads the Spider-Man eyes watermark image.
     */
    private void loadSpiderEyesLogo() {

        try {

            java.net.URL resource =
                    getClass().getResource(
                            "spider-eyes-watermark.png"
                    );

            if (resource != null) {

                spiderEyesLogo = ImageIO.read(resource);

            } else {

                File file = new File(
                        "src/chess/gui/spider-eyes-watermark.png"
                );

                if (file.exists()) {
                    spiderEyesLogo = ImageIO.read(file);
                }
            }

            if (spiderEyesLogo == null) {

                System.out.println(
                        "Spider-Man eyes image could not be loaded."
                );
            }

        } catch (IOException e) {

            System.out.println(
                    "Error loading Spider-Man logo: "
                            + e.getMessage()
            );
        }
    }

    /**
     * Converts chess pieces into Unicode chess symbols.
     *
     * @param piece chess piece
     * @return Unicode chess symbol
     */
    private String getPieceSymbol(Piece piece) {

        String symbol = piece.getSymbol();

        char type =
                Character.toLowerCase(symbol.charAt(1));

        boolean white =
                symbol.charAt(0) == 'w';

        switch (type) {

            case 'p':
                return white ? "\u2659" : "\u265F";

            case 'r':
                return white ? "\u2656" : "\u265C";

            case 'n':
                return white ? "\u2658" : "\u265E";

            case 'b':
                return white ? "\u2657" : "\u265D";

            case 'q':
                return white ? "\u2655" : "\u265B";

            case 'k':
                return white ? "\u2654" : "\u265A";

            default:
                return "";
        }
    }

    /**
     * Returns the piece color selected in Settings.
     *
     * @param piece chess piece
     * @return display color
     */
    private Color getPieceColor(Piece piece) {

        boolean white =
                piece.getSymbol().charAt(0) == 'w';

        switch (currentPieceStyle) {

            case "Black & Green":
                return white
                        ? new Color(57, 211, 83)
                        : new Color(15, 15, 15);

            case "Gold & Silver":
                return white
                        ? new Color(212, 175, 55)
                        : new Color(160, 165, 175);

            case "Blue & Red":
                return white
                        ? new Color(30, 90, 210)
                        : new Color(200, 35, 45);

            case "Black & White":
            default:
                return white
                        ? new Color(250, 250, 250)
                        : new Color(25, 25, 25);
        }
    }

    /**
     * Custom transparent square that allows the
     * Spider-Man watermark to appear through the board.
     * Highlights on hover and outlines legal-move squares.
     */
    private static class SpiderSquare extends JButton {

        private boolean hovered = false;
        private boolean legalTarget = false;

        SpiderSquare() {

            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setBorder(javax.swing.BorderFactory.createEmptyBorder());

            // Repaint when the cursor enters or leaves this square.
            addMouseListener(new java.awt.event.MouseAdapter() {

                @Override
                public void mouseEntered(java.awt.event.MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(java.awt.event.MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        /** Marks this square as a legal move so it gets a black outline. */
        void setLegalTarget(boolean legalTarget) {
            this.legalTarget = legalTarget;
        }

        @Override
        protected void paintComponent(Graphics g) {

            Graphics2D g2 =
                    (Graphics2D) g.create();

            g2.setComposite(
                    AlphaComposite.getInstance(
                            AlphaComposite.SRC_OVER,
                            legalTarget ? 0.9f : 0.72f
                    )
            );

            g2.setColor(getBackground());

            g2.fillRect(
                    0, 0,
                    getWidth(),
                    getHeight()
            );

            // Hover highlight: a light overlay under the piece.
            if (hovered) {

                g2.setComposite(
                        AlphaComposite.getInstance(
                                AlphaComposite.SRC_OVER,
                                0.35f
                        )
                );

                g2.setColor(Color.WHITE);

                g2.fillRect(
                        0, 0,
                        getWidth(),
                        getHeight()
                );
            }

            g2.dispose();

            super.paintComponent(g);

            // Black outline only on legal-move squares, drawn flush on the edge.
            if (legalTarget) {

                Graphics2D border = (Graphics2D) g.create();

                border.setColor(Color.BLACK);
                border.setStroke(new BasicStroke(3f));

                // Inset by half the stroke width so the full line stays inside the square.
                border.drawRect(
                        1, 1,
                        getWidth() - 3,
                        getHeight() - 3
                );

                border.dispose();
            }
        }
    }

    /**
     * Launches the Java Swing chess GUI.
     *
     * @param args command-line arguments
     */
    public static void main(String[] args) {

        SwingUtilities.invokeLater(() ->
                new ChessboardGUI().setVisible(true)
        );
    }
}