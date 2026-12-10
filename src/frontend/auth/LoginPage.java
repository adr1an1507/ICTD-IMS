/*
 * ============================================================================
 *  ICTD IMS - LOGIN PAGE
 * ============================================================================
 *  What this program does:
 *    Shows the login window of the ICTD Information Management System,
 *    built with Java Swing. After a successful login it opens the dashboard
 *    that matches the account:
 *      Administrator -> AdminDashboard
 *      Secretary     -> SecretaryDashboard
 *      Technician    -> TechnicianDashboard
 *      READS Scholar -> READSDashboard
 *      Office Head   -> OfficeHeadDashboard
 * ============================================================================
 */

package frontend.auth;

import backend.auth.AccountStorage;
import backend.auth.LoginLogic;
import frontend.dashboards.AdminDashboard;
import frontend.dashboards.OfficeHeadDashboard;
import frontend.dashboards.READSDashboard;
import frontend.dashboards.SecretaryDashboard;
import frontend.dashboards.TechnicianDashboard;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.IOException;
import java.util.Arrays;

public class LoginPage extends JFrame {

    private static final Color PRIMARY_COLOR = new Color(24, 54, 99);       
    private static final Color PRIMARY_HOVER = new Color(36, 76, 135);     
    private static final Color BACKGROUND_COLOR = new Color(236, 240, 246); 
    private static final Color CARD_COLOR = Color.WHITE;
    private static final Color BORDER_COLOR = new Color(206, 212, 222);
    private static final Color TEXT_COLOR = new Color(33, 37, 41);
    private static final Color MUTED_TEXT_COLOR = new Color(95, 105, 120); 

    private static final Font ABBREVIATION_FONT = new Font("SansSerif", Font.BOLD, 30);
    private static final Font SYSTEM_NAME_FONT = new Font("SansSerif", Font.PLAIN, 13);
    private static final Font HEADING_FONT = new Font("SansSerif", Font.BOLD, 17);
    private static final Font LABEL_FONT = new Font("SansSerif", Font.BOLD, 13);
    private static final Font FIELD_FONT = new Font("SansSerif", Font.PLAIN, 14);
    private static final Font BUTTON_FONT = new Font("SansSerif", Font.BOLD, 15);

    private JPanel backgroundPanel;
    private JPanel cardPanel;
    private JLabel abbreviationLabel;
    private JLabel systemNameLabel;
    private JLabel headingLabel;
    private JLabel usernameLabel;
    private JLabel passwordLabel;
    private JTextField usernameField;
    private JPasswordField passwordField;
    private JPanel passwordPanel;
    private JButton showPasswordButton;
    private char defaultEchoChar;
    private JButton loginButton;

    private final LoginLogic loginLogic = new LoginLogic();

    public LoginPage() {
        initializeComponents();
        buildLayout();
        configureFrame();
        registerEvents();
    }

    private void initializeComponents() {
        // "ICTD IMS" title
        abbreviationLabel = new JLabel("ICTD IMS", SwingConstants.CENTER);
        abbreviationLabel.setFont(ABBREVIATION_FONT);
        abbreviationLabel.setForeground(PRIMARY_COLOR);

        systemNameLabel = new JLabel(
                "<html><div style='text-align:center; width:340px;'>"
                        + "Information and Communication Technology Department "
                        + "Information Management System"
                        + "</div></html>",
                SwingConstants.CENTER);
        systemNameLabel.setFont(SYSTEM_NAME_FONT);
        systemNameLabel.setForeground(MUTED_TEXT_COLOR);

        headingLabel = new JLabel("Sign in your ICTD IMS account", SwingConstants.CENTER);
        headingLabel.setFont(HEADING_FONT);
        headingLabel.setForeground(TEXT_COLOR);

        usernameLabel = new JLabel("Username");
        usernameLabel.setFont(LABEL_FONT);
        usernameLabel.setForeground(TEXT_COLOR);

        passwordLabel = new JLabel("Password");
        passwordLabel.setFont(LABEL_FONT);
        passwordLabel.setForeground(TEXT_COLOR);

        usernameField = new JTextField();
        styleInputField(usernameField);

        passwordField = new JPasswordField();
        styleInputField(passwordField);

        defaultEchoChar = passwordField.getEchoChar();

        showPasswordButton = new JButton("Show");
        passwordPanel = new JPanel(new BorderLayout());
        stylePasswordPanel();

        loginButton = new JButton("Login");
        styleLoginButton(loginButton);
    }

    private void styleInputField(JTextField field) {
        field.setFont(FIELD_FONT);
        field.setForeground(TEXT_COLOR);
        field.setPreferredSize(new Dimension(340, 38)); // width, height
        // Gray outline + empty space inside, so the text does not touch the edge
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)));
    }

    private void stylePasswordPanel() {

        passwordField.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 4));
        passwordPanel.setBackground(Color.WHITE);
        passwordPanel.setBorder(BorderFactory.createLineBorder(BORDER_COLOR));
        passwordPanel.setPreferredSize(new Dimension(340, 38));
        showPasswordButton.setFont(new Font("SansSerif", Font.BOLD, 12));
        showPasswordButton.setForeground(PRIMARY_COLOR);
        showPasswordButton.setBackground(Color.WHITE);
        showPasswordButton.setOpaque(true);
        showPasswordButton.setContentAreaFilled(false);
        showPasswordButton.setBorderPainted(false);
        showPasswordButton.setFocusPainted(false);
        showPasswordButton.setFocusable(false);
        showPasswordButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        showPasswordButton.setPreferredSize(new Dimension(64, 36));

        passwordPanel.add(passwordField, BorderLayout.CENTER);
        passwordPanel.add(showPasswordButton, BorderLayout.EAST);
    }

    private void togglePasswordVisibility() {
        if (passwordField.getEchoChar() == (char) 0) {
            passwordField.setEchoChar(defaultEchoChar);
            showPasswordButton.setText("Show");
        } else {
            passwordField.setEchoChar((char) 0);
            showPasswordButton.setText("Hide");
        }
    }

    private void styleLoginButton(JButton button) {
        button.setFont(BUTTON_FONT);
        button.setForeground(Color.WHITE);
        button.setBackground(PRIMARY_COLOR);
        // These lines make sure the navy color is really shown
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); // hand cursor
        button.setPreferredSize(new Dimension(340, 42));

        button.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                button.setBackground(PRIMARY_HOVER);
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                button.setBackground(PRIMARY_COLOR);
            }
        });
    }

    private void buildLayout() {

        cardPanel = new JPanel(new BorderLayout());
        cardPanel.setBackground(CARD_COLOR);
        cardPanel.setBorder(BorderFactory.createLineBorder(BORDER_COLOR));

        JPanel accentStrip = new JPanel();
        accentStrip.setBackground(PRIMARY_COLOR);
        accentStrip.setPreferredSize(new Dimension(0, 8));
        cardPanel.add(accentStrip, BorderLayout.NORTH);

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBackground(CARD_COLOR);

        formPanel.setBorder(BorderFactory.createEmptyBorder(30, 40, 36, 40));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;                             
        gbc.fill = GridBagConstraints.HORIZONTAL;   
        gbc.weightx = 1.0;

        int row = 0;

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 4, 0);
        formPanel.add(abbreviationLabel, gbc);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 26, 0);
        formPanel.add(systemNameLabel, gbc);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 22, 0);
        formPanel.add(headingLabel, gbc);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 6, 0);
        formPanel.add(usernameLabel, gbc);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 16, 0);
        formPanel.add(usernameField, gbc);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 6, 0);
        formPanel.add(passwordLabel, gbc);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 26, 0);
        formPanel.add(passwordPanel, gbc);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 0, 0);
        formPanel.add(loginButton, gbc);

        cardPanel.add(formPanel, BorderLayout.CENTER);

        backgroundPanel = new JPanel(new GridBagLayout());
        backgroundPanel.setBackground(BACKGROUND_COLOR);
        backgroundPanel.add(cardPanel);

        // Use this panel as the window content
        setContentPane(backgroundPanel);
    }

    private void configureFrame() {
        setTitle("ICTD IMS - Login");                    
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);  
        setMinimumSize(new Dimension(560, 640));         
        setSize(900, 700);                               
        setLocationRelativeTo(null);                    
    }

    private void registerEvents() {
        loginButton.addActionListener(e -> handleLogin());
        showPasswordButton.addActionListener(e -> togglePasswordVisibility());
        getRootPane().setDefaultButton(loginButton);
    }

    private void handleLogin() {
        String username = usernameField.getText().trim();
        char[] password = passwordField.getPassword();

        try {
            LoginLogic.LoginResult result = loginLogic.login(username, password);

            switch (result.getStatus()) {
                case EMPTY_FIELDS:
                    JOptionPane.showMessageDialog(
                            this,
                            "Please enter your username and password.",
                            "Incomplete Login",
                            JOptionPane.WARNING_MESSAGE);
                    break;

                case ADMIN:
                    openAdminDashboard();
                    break;

                case ACCOUNT:
                    openDashboardFor(result.getAccount());
                    break;

                default:
                    JOptionPane.showMessageDialog(
                            this,
                            "Invalid username or password.",
                            "Login Failed",
                            JOptionPane.ERROR_MESSAGE);
                    break;
            }

        } catch (IOException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "The account file could not be read.\n" + ex.getMessage(),
                    "File Error",
                    JOptionPane.ERROR_MESSAGE);

        } finally {
            Arrays.fill(password, '\0');
        }
    }

    private void openAdminDashboard() {
        try {
            AdminDashboard adminDashboard = new AdminDashboard(this);
            adminDashboard.setVisible(true); 
            setVisible(false);               
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "The Admin Dashboard could not be opened because the account file "
                            + "could not be created or read.\n" + ex.getMessage(),
                    "File Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void openDashboardFor(AccountStorage.Account account) {
        switch (account.getRole()) {
            case AccountStorage.ROLE_SECRETARY:
                new SecretaryDashboard(account.getFullName(), this).setVisible(true);
                setVisible(false);
                break;

            case AccountStorage.ROLE_TECHNICIAN:
                new TechnicianDashboard(account.getFullName(), this).setVisible(true);
                setVisible(false);
                break;

            case AccountStorage.ROLE_READS_SCHOLAR:
                new READSDashboard(account.getFullName(), account.getUsername(), this).setVisible(true);
                 setVisible(false);
                break;

            case AccountStorage.ROLE_OFFICE_HEAD:
                new OfficeHeadDashboard(account.getFullName(), this).setVisible(true);
                setVisible(false);
                break;

            default:
                // A role without a dashboard (should not happen)
                JOptionPane.showMessageDialog(
                        this,
                        "No dashboard is available for the role: " + account.getRole(),
                        "ICTD IMS",
                        JOptionPane.ERROR_MESSAGE);
                break;
        }
    }

    public void showLoginPage() {
        usernameField.setText("");                  
        passwordField.setText("");                
        passwordField.setEchoChar(defaultEchoChar);
        showPasswordButton.setText("Show");         
        setVisible(true);                         
        usernameField.requestFocusInWindow(); 
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ex) {
                ex.printStackTrace();
            }
            new LoginPage().setVisible(true);
        });
    }
}