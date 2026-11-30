package edu.sustech.xiangqi.view;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagLayout;

/**
 * 主菜单页（View 层）：开始游戏 / 继续当前对局 / 退出游戏。
 */
public final class MainMenuPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private static final Color BACKGROUND = new Color(250, 243, 224);
    private static final Color TEXT_COLOR = new Color(90, 62, 40);

    private final JLabel welcomeLabel = new JLabel(" ");
    private final JLabel hintLabel = new JLabel(" ");
    private final JButton startButton = new JButton("开始游戏");
    private final JButton continueButton = new JButton("继续当前对局");
    private final JButton exitButton = new JButton("退出游戏");

    private Listener listener;

    public MainMenuPanel() {
        setBackground(BACKGROUND);
        setLayout(new GridBagLayout());
        add(buildContent(), new java.awt.GridBagConstraints());
    }

    private JPanel buildContent() {
        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(32, 64, 32, 64));

        JLabel title = new JLabel("中国象棋");
        title.setFont(new Font(Font.SERIF, Font.BOLD, 44));
        title.setForeground(TEXT_COLOR);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        welcomeLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        welcomeLabel.setForeground(TEXT_COLOR);
        welcomeLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        hintLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        hintLabel.setForeground(new Color(130, 105, 82));
        hintLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        configureButton(startButton);
        configureButton(continueButton);
        configureButton(exitButton);

        content.add(title);
        content.add(Box.createVerticalStrut(10));
        content.add(welcomeLabel);
        content.add(Box.createVerticalStrut(6));
        content.add(hintLabel);
        content.add(Box.createVerticalStrut(36));
        content.add(startButton);
        content.add(Box.createVerticalStrut(14));
        content.add(continueButton);
        content.add(Box.createVerticalStrut(14));
        content.add(exitButton);
        return content;
    }

    private void configureButton(JButton button) {
        button.setAlignmentX(Component.CENTER_ALIGNMENT);
        button.setMaximumSize(new Dimension(260, 42));
        button.setPreferredSize(new Dimension(260, 42));
        button.setFocusPainted(false);
    }

    public void setListener(Listener listener) {
        this.listener = listener;
        startButton.addActionListener(event -> listener.onStartGame());
        continueButton.addActionListener(event -> listener.onContinueGame());
        exitButton.addActionListener(event -> listener.onExit());
    }

    public void setWelcome(String text) {
        welcomeLabel.setText(text);
    }

    public void setHint(String text) {
        hintLabel.setText(text);
    }

    public void setContinueEnabled(boolean enabled) {
        continueButton.setEnabled(enabled);
    }

    public interface Listener {
        void onStartGame();

        void onContinueGame();

        void onExit();
    }
}
