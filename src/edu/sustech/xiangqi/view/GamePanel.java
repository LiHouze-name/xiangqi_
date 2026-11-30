package edu.sustech.xiangqi.view;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagLayout;

/**
 * 对局页（View 层）。
 * <p>
 * 棋盘 + 侧栏（回合、状态、悔棋、重开、保存、返回主菜单）。
 * 不含游戏规则；按钮点击通过 {@link Listener} 交给 Controller。
 */
public final class GamePanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private static final Color BACKGROUND = new Color(250, 243, 224);
    private static final Color TEXT_COLOR = new Color(90, 62, 40);

    private final BoardPanel boardPanel = new BoardPanel();
    private final JLabel turnLabel = new JLabel(" ");
    private final JLabel statusLabel = new JLabel(" ");
    private final JButton undoButton = new JButton("悔棋");
    private final JButton restartButton = new JButton("重新开始");
    private final JButton saveButton = new JButton("保存存档");
    private final JButton backButton = new JButton("返回主菜单");

    private Listener listener;

    public GamePanel() {
        setBackground(BACKGROUND);
        setLayout(new BorderLayout(16, 0));
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JPanel boardArea = new JPanel(new GridBagLayout());
        boardArea.setOpaque(false);
        boardArea.add(boardPanel);
        add(boardArea, BorderLayout.CENTER);
        add(buildSideBar(), BorderLayout.EAST);
    }

    private JPanel buildSideBar() {
        JPanel side = new JPanel();
        side.setOpaque(false);
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setPreferredSize(new Dimension(185, 0));
        side.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 0));

        turnLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
        turnLabel.setForeground(TEXT_COLOR);
        turnLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        statusLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        statusLabel.setForeground(TEXT_COLOR);
        statusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        configureButton(undoButton);
        configureButton(restartButton);
        configureButton(saveButton);
        configureButton(backButton);

        side.add(turnLabel);
        side.add(Box.createVerticalStrut(8));
        side.add(statusLabel);
        side.add(Box.createVerticalGlue());
        side.add(undoButton);
        side.add(Box.createVerticalStrut(10));
        side.add(restartButton);
        side.add(Box.createVerticalStrut(10));
        side.add(saveButton);
        side.add(Box.createVerticalStrut(10));
        side.add(backButton);
        return side;
    }

    private void configureButton(JButton button) {
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        button.setFocusPainted(false);
    }

    /** 注册按钮回调，由 Controller 调用一次。 */
    public void setListener(Listener listener) {
        this.listener = listener;
        undoButton.addActionListener(event -> listener.onUndo());
        restartButton.addActionListener(event -> listener.onRestart());
        saveButton.addActionListener(event -> listener.onSave());
        backButton.addActionListener(event -> listener.onExit());
    }

    public BoardPanel getBoardPanel() {
        return boardPanel;
    }

    public void setTurnText(String text) {
        turnLabel.setText(text);
    }

    public void setStatusText(String text) {
        statusLabel.setText(text);
    }

    public void setUndoEnabled(boolean enabled) {
        undoButton.setEnabled(enabled);
    }

    public void setSaveEnabled(boolean enabled) {
        saveButton.setEnabled(enabled);
    }

    public void showMessage(String message) {
        JOptionPane.showMessageDialog(this, message, "提示", JOptionPane.INFORMATION_MESSAGE);
    }

    /** 对局页把用户操作交给 Controller。 */
    public interface Listener {
        void onUndo();

        void onRestart();

        void onSave();

        void onExit();
    }
}
