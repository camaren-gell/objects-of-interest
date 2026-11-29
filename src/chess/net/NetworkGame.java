package chess.net;

import chess.board.Position;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.UnknownHostException;
import javax.swing.SwingUtilities;

/** Sends and receives chess moves over a TCP socket. Listener calls run on the Swing thread. */
public class NetworkGame {
    /** Receives events from the connection. */
    public interface Listener {
        void onConnected();
        void onMove(Position from, Position to);
        void onNewGame();
        void onReplay();
        void onDisconnected(String reason);
    }

    private ServerSocket serverSocket;
    private Socket socket;
    private PrintWriter out;
    private volatile boolean connected = false;

    // Identifies the current connection attempt so stale threads are ignored
    private volatile Object session;

    /** Starts listening on a port and waits for one opponent in the background. */
    public void host(int port, Listener listener) throws IOException {
        close();
        ServerSocket ss = new ServerSocket(port);
        Object token = new Object();
        session = token;
        serverSocket = ss;
        Thread t = new Thread(() -> {
            try {
                Socket s = ss.accept();
                ss.close();
                run(token, s, listener);
            } catch (IOException e) {
                fail(token, listener, "Stopped waiting for an opponent.");
            }
        }, "chess-host");
        t.setDaemon(true);
        t.start();
    }

    /** Connects to a host in the background. */
    public void join(String host, int port, Listener listener) {
        close();
        Object token = new Object();
        session = token;
        Thread t = new Thread(() -> {
            try {
                Socket s = new Socket();
                s.connect(new InetSocketAddress(host, port), 5000);
                run(token, s, listener);
            } catch (IOException e) {
                fail(token, listener, "Could not connect to " + host + ":" + port + ".");
            }
        }, "chess-join");
        t.setDaemon(true);
        t.start();
    }

    /** Reads messages until the connection ends. */
    private void run(Object token, Socket s, Listener listener) {
        if (session != token) {
            closeQuietly(s);
            return;
        }
        socket = s;
        try {
            out = new PrintWriter(s.getOutputStream(), true);
            connected = true;
            SwingUtilities.invokeLater(listener::onConnected);
            BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
            String line;
            while ((line = in.readLine()) != null) {
                handle(line, listener, token);
            }
            fail(token, listener, "Your opponent disconnected.");
        } catch (IOException e) {
            fail(token, listener, "The connection was lost.");
        }
    }

    /** Turns one received line into a listener call. */
    private void handle(String line, Listener listener, Object token) {
        if (session != token) {
            return;
        }
        String[] p = line.trim().split("\\s+");
        try {
            if (p[0].equals("MOVE") && p.length == 5) {
                Position from = new Position(Integer.parseInt(p[1]), Integer.parseInt(p[2]));
                Position to = new Position(Integer.parseInt(p[3]), Integer.parseInt(p[4]));
                if (from.isInBounds() && to.isInBounds()) {
                    SwingUtilities.invokeLater(() -> listener.onMove(from, to));
                }
            } else if (p[0].equals("NEW")) {
                SwingUtilities.invokeLater(listener::onNewGame);
            } else if (p[0].equals("REPLAY")) {
                SwingUtilities.invokeLater(listener::onReplay);
            }
        } catch (NumberFormatException ignored) {
            // Ignore malformed messages
        }
    }

    /** Tells the opponent about a move. */
    public void sendMove(Position from, Position to) {
        send("MOVE " + from.getRow() + " " + from.getColumn()
                + " " + to.getRow() + " " + to.getColumn());
    }

    /** Tells the opponent to reset the board. */
    public void sendNewGame() {
        send("NEW");
    }

    /** Tells the opponent that this player wants a rematch. */
    public void sendReplay() {
        send("REPLAY");
    }

    private synchronized void send(String text) {
        if (connected && out != null) {
            out.println(text);
        }
    }

    private void fail(Object token, Listener listener, String reason) {
        if (session != token) {
            return;
        }
        session = null;
        connected = false;
        closeAll();
        SwingUtilities.invokeLater(() -> listener.onDisconnected(reason));
    }

    /** Ends the connection without telling the listener. */
    public void close() {
        session = null;
        connected = false;
        closeAll();
    }

    private void closeAll() {
        closeQuietly(serverSocket);
        closeQuietly(socket);
    }

    private void closeQuietly(java.io.Closeable c) {
        try {
            if (c != null) {
                c.close();
            }
        } catch (IOException ignored) {
            // Nothing to do
        }
    }

    /** This computer's address on the local network, to give to the opponent. */
    public static String localAddress() {
        try {
            return InetAddress.getLocalHost().getHostAddress();
        } catch (UnknownHostException e) {
            return "unknown (run ipconfig)";
        }
    }
}