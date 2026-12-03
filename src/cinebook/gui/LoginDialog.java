package cinebook.gui;

import cinebook.model.User;
import cinebook.service.BookingManager;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

public class LoginDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    private final JTextField usernameField;
    private final JPasswordField passwordField;
    private final JLabel messageLabel;
    private User loggedInUser;

    public LoginDialog(Frame owner) {
        super(owner, "CineBook - Login", true);
        this.loggedInUser = null;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        JLabel header = new JLabel("CineBook", SwingConstants.CENTER);
        header.setFont(header.getFont().deriveFont(Font.BOLD, 24f));
        header.setBorder(BorderFactory.createEmptyBorder(15, 10, 5, 10));
        add(header, BorderLayout.NORTH);

        usernameField = new JTextField(16);
        passwordField = new JPasswordField(16);

        JPanel form = new JPanel(new GridLayout(2, 2, 8, 10));
        form.setBorder(BorderFactory.createEmptyBorder(10, 25, 5, 25));
        form.add(new JLabel("Username:"));
        form.add(usernameField);
        form.add(new JLabel("Password:"));
        form.add(passwordField);
        add(form, BorderLayout.CENTER);

        messageLabel = new JLabel(" ", SwingConstants.CENTER);
        messageLabel.setForeground(Color.RED);

        JButton loginButton = new JButton("Login");
        JButton cancelButton = new JButton("Cancel");

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 5));
        buttons.add(loginButton);
        buttons.add(cancelButton);

        JPanel south = new JPanel(new GridLayout(2, 1, 0, 0));
        south.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10));
        south.add(messageLabel);
        south.add(buttons);
        add(south, BorderLayout.SOUTH);

        ActionListener loginAction = new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                attemptLogin();
            }
        };
        loginButton.addActionListener(loginAction);
        usernameField.addActionListener(loginAction);
        passwordField.addActionListener(loginAction);

        cancelButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                loggedInUser = null;
                dispose();
            }
        });

        getRootPane().setDefaultButton(loginButton);
        setResizable(false);
        pack();
        setLocationRelativeTo(owner);
    }

    private void attemptLogin() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());

        if (username.length() == 0 || password.length() == 0) {
            messageLabel.setText("Please enter both username and password.");
            return;
        }

        User found = BookingManager.getInstance().authenticate(username, password);
        if (found == null) {
            messageLabel.setText("Invalid username or password.");
            passwordField.setText("");
            passwordField.requestFocus();
        } else {
            loggedInUser = found;
            dispose();
        }
    }

    public User getLoggedInUser() {
        return loggedInUser;
    }

    public static User showLogin(Frame owner) {
        LoginDialog dialog = new LoginDialog(owner);
        dialog.setVisible(true);
        return dialog.getLoggedInUser();
    }
}
