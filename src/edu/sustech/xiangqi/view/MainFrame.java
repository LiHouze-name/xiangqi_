package edu.sustech.xiangqi.view;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import java.awt.CardLayout;
import java.awt.Dimension;

/**
 * 应用主窗口（View 层）。
 * <p>
 * 只负责把各个页面装进 {@link CardLayout} 并显示指定的那一页，
 * 不保存登录状态、不碰存档。页面切换由 Controller 调用 {@link #showCard(String)}。
 */
public final class MainFrame extends JFrame {
    private static final long serialVersionUID = 1L;

    /** 窗口内容区固定大小，切换卡片时窗口不会跳来跳去。 */
    private static final Dimension CARD_SIZE = new Dimension(780, 660);

    private final CardLayout layout = new CardLayout();
    private final JPanel cards = new JPanel(layout);

    public MainFrame() {
        super("中国象棋");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        cards.setPreferredSize(CARD_SIZE);
        setContentPane(cards);
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }

    public void addCard(String name, JPanel card) {
        cards.add(card, name);
    }

    public void showCard(String name) {
        layout.show(cards, name);
    }

    public void showMessage(String message) {
        JOptionPane.showMessageDialog(this, message, "提示", JOptionPane.INFORMATION_MESSAGE);
    }

    public void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "出错了", JOptionPane.ERROR_MESSAGE);
    }

    /** 返回 true 表示用户点了“确定”。 */
    public boolean confirm(String message) {
        return JOptionPane.showConfirmDialog(this, message, "确认",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }
}
