package edu.sustech.xiangqi.view;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Arrays;

/**
 * 登录页（View 层）：游客登录 / 账号密码登录。
 * <p>
 * 只用 Swing 控件收集输入并回调 {@link Listener}，不读写任何文件、不判断密码对错；
 * 校验与账号存储由 Controller 调用 storage 包完成。
 */
public final class LoginPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private static final Color BACKGROUND = new Color(250, 243, 224);
    private static final Color TEXT_COLOR = new Color(90, 62, 40);

    private final JRadioButton guestRadio = new JRadioButton("游客登录（不保存存档）", true);
    private final JRadioButton accountRadio = new JRadioButton("账号密码登录");

    private final JTextField usernameField = new JTextField(16);
    private final JPasswordField passwordField = new JPasswordField(16);
    private final JPasswordField confirmField = new JPasswordField(16);

    private final JLabel messageLabel = new JLabel(" ");
    private final JButton guestButton = new JButton("以游客身份进入");
    private final JButton loginButton = new JButton("登录");
    private final JButton registerButton = new JButton("注册新账号");

    private Listener listener;

    public LoginPanel() {
        setBackground(BACKGROUND);
        setLayout(new GridBagLayout());
        add(buildContent(), new GridBagConstraints());
    }

    private JPanel buildContent() {
        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(24, 48, 24, 48));

        JLabel title = new JLabel("中国象棋");
        title.setFont(new Font(Font.SERIF, Font.BOLD, 40));
        title.setForeground(TEXT_COLOR);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitle = new JLabel("登录后可以保存和读取 3 个存档槽");
        subtitle.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        subtitle.setForeground(TEXT_COLOR);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        content.add(title);
        content.add(Box.createVerticalStrut(8));
        content.add(subtitle);
        content.add(Box.createVerticalStrut(28));

        ButtonGroup group = new ButtonGroup();
        group.add(guestRadio);
        group.add(accountRadio);
        guestRadio.setOpaque(false);
        accountRadio.setOpaque(false);
        guestRadio.setForeground(TEXT_COLOR);
        accountRadio.setForeground(TEXT_COLOR);
        guestRadio.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 15));
        accountRadio.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 15));

        guestRadio.setAlignmentX(Component.LEFT_ALIGNMENT);
        accountRadio.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(guestRadio);
        content.add(Box.createVerticalStrut(4));
        content.add(accountRadio);
        content.add(Box.createVerticalStrut(16));

        content.add(buildForm());
        content.add(Box.createVerticalStrut(14));

        messageLabel.setForeground(new Color(177, 43, 39));
        messageLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        messageLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(messageLabel);
        content.add(Box.createVerticalStrut(12));

        guestButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        registerButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        configureButton(guestButton);
        configurePrimary(loginButton);
        configureButton(registerButton);

        JPanel buttons = new JPanel();
        buttons.setOpaque(false);
        buttons.setLayout(new BoxLayout(buttons, BoxLayout.X_AXIS));
        buttons.setAlignmentX(Component.LEFT_ALIGNMENT);
        buttons.add(guestButton);
        buttons.add(Box.createHorizontalStrut(8));
        buttons.add(loginButton);
        buttons.add(Box.createHorizontalStrut(8));
        buttons.add(registerButton);
        content.add(buttons);
        content.add(Box.createVerticalStrut(20));

        JLabel hint = new JLabel("账号以明文保存在本地；密码只保存随机盐 + PBKDF2 哈希。");
        hint.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        hint.setForeground(new Color(130, 105, 82));
        hint.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(hint);
        return content;
    }

    private JPanel buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setAlignmentX(Component.LEFT_ALIGNMENT);

        GridBagConstraints label = new GridBagConstraints();
        label.gridx = 0;
        label.anchor = GridBagConstraints.LINE_END;
        label.insets = new Insets(4, 0, 4, 8);

        GridBagConstraints field = new GridBagConstraints();
        field.gridx = 1;
        field.weightx = 1;
        field.fill = GridBagConstraints.HORIZONTAL;
        field.insets = new Insets(4, 0, 4, 0);

        addRow(form, label, field, 0, "账号", usernameField);
        addRow(form, label, field, 1, "密码", passwordField);
        addRow(form, label, field, 2, "确认密码", confirmField);

        JLabel note = new JLabel("注册时需要再次输入密码");
        note.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        note.setForeground(new Color(130, 105, 82));
        field.gridy = 3;
        field.insets = new Insets(0, 0, 0, 0);
        form.add(note, field);
        return form;
    }

    private void addRow(JPanel form, GridBagConstraints label, GridBagConstraints field,
                        int row, String text, Component component) {
        JLabel jLabel = new JLabel(text, SwingConstants.RIGHT);
        jLabel.setForeground(TEXT_COLOR);
        label.gridy = row;
        form.add(jLabel, label);

        field.gridy = row;
        form.add(component, field);
    }

    private void configureButton(JButton button) {
        button.setFocusPainted(false);
        button.setMaximumSize(new Dimension(150, 34));
    }

    private void configurePrimary(JButton button) {
        configureButton(button);
        button.setForeground(TEXT_COLOR);
    }

    public void setListener(Listener listener) {
        this.listener = listener;
        guestRadio.addActionListener(event -> updateMode());
        accountRadio.addActionListener(event -> updateMode());
        guestButton.addActionListener(event -> guest());
        loginButton.addActionListener(event -> login());
        registerButton.addActionListener(event -> register());
        updateMode();
    }

    /** 清空提示与密码，登录成功后调用。 */
    public void reset() {
        setMessage(" ");
        passwordField.setText("");
        confirmField.setText("");
        guestRadio.setSelected(true);
        updateMode();
    }

    public void setMessage(String text) {
        messageLabel.setText(text == null || text.isBlank() ? " " : text);
    }

    private boolean guestMode() {
        return guestRadio.isSelected();
    }

    private void updateMode() {
        boolean account = !guestMode();
        usernameField.setEnabled(account);
        passwordField.setEnabled(account);
        confirmField.setEnabled(account);
        guestButton.setVisible(!account);
        loginButton.setVisible(account);
        registerButton.setVisible(account);
        setMessage(" ");
        revalidate();
        repaint();
    }

    private void guest() {
        if (listener != null) {
            listener.onGuest();
        }
    }

    private void login() {
        if (listener == null) {
            return;
        }
        char[] password = passwordField.getPassword();
        listener.onLogin(usernameField.getText(), password);
        Arrays.fill(password, '\0');
    }

    private void register() {
        if (listener == null) {
            return;
        }
        char[] password = passwordField.getPassword();
        char[] confirm = confirmField.getPassword();
        listener.onRegister(usernameField.getText(), password, confirm);
        Arrays.fill(password, '\0');
        Arrays.fill(confirm, '\0');
    }

    /** 登录页把用户操作交给 Controller，自己不处理业务。 */
    public interface Listener {
        void onGuest();

        void onLogin(String username, char[] password);

        void onRegister(String username, char[] password, char[] confirm);
    }
}
