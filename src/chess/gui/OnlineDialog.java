package chess.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextField;

/** Small window for hosting or joining an online game. */
public class OnlineDialog extends JDialog {

    public OnlineDialog(ChessboardGUI gui) {
        super(gui, "Online Multiplayer", true);
        setLayout(new BorderLayout(10, 10));

        JRadioButton host = new JRadioButton("Host a game (you play White)", true);
        JRadioButton join = new JRadioButton("Join a game (you play Black)");
        ButtonGroup group = new ButtonGroup();
        group.add(host);
        group.add(join);

        JTextField address = new JTextField("localhost", 14);
        address.setEnabled(false);
        JTextField port = new JTextField("5000", 6);
        host.addActionListener(e -> address.setEnabled(false));
        join.addActionListener(e -> address.setEnabled(true));

        JPanel form = new JPanel(new GridLayout(0, 1, 5, 8));
        form.setBorder(BorderFactory.createEmptyBorder(15, 20, 5, 20));
        form.add(host);
        form.add(join);
        JPanel addressRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        addressRow.add(new JLabel("Host address:"));
        addressRow.add(address);
        form.add(addressRow);
        JPanel portRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        portRow.add(new JLabel("Port:"));
        portRow.add(port);
        form.add(portRow);
        add(form, BorderLayout.CENTER);

        JButton connect = new JButton("Connect");
        JButton disconnect = new JButton("Disconnect");
        disconnect.setEnabled(gui.isOnlineActive());

        connect.addActionListener(e -> {
            int p;
            try {
                p = Integer.parseInt(port.getText().trim());
                if (p < 1024 || p > 65535) {
                    throw new NumberFormatException();
                }
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Enter a port from 1024 to 65535.");
                return;
            }
            dispose();
            if (host.isSelected()) {
                gui.startHosting(p);
            } else {
                gui.joinGame(address.getText().trim(), p);
            }
        });

        disconnect.addActionListener(e -> {
            gui.disconnectOnline();
            dispose();
        });

        JPanel buttons = new JPanel();
        buttons.add(connect);
        buttons.add(disconnect);
        add(buttons, BorderLayout.SOUTH);

        pack();
        setResizable(false);
        setLocationRelativeTo(gui);
    }
}