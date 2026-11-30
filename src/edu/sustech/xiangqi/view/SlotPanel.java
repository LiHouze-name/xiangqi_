package edu.sustech.xiangqi.view;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.util.List;

/**
 * 新游戏 / 存读档页（View 层），3 个槽位。
 * <p>
 * 同一个页面既是“读档 + 新游戏”入口，也是游戏内“保存”界面：
 * {@link Mode} 决定每个槽位按钮显示“读取”还是“保存”。
 * 槽位是否可读、是否被占用等业务判断全部由 Controller 完成。
 */
public final class SlotPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private static final Color BACKGROUND = new Color(250, 243, 224);
    private static final Color TEXT_COLOR = new Color(90, 62, 40);
    private static final Color MUTED = new Color(130, 105, 82);

    /** 页面用途。 */
    public enum Mode {
        LOAD, SAVE
    }

    /** 一个槽位要显示的内容。 */
    public record SlotView(int index, String title, String detail,
                           boolean occupied, boolean loadable) {
    }

    private final JLabel titleLabel = new JLabel(" ");
    private final JLabel subtitleLabel = new JLabel(" ");
    private final JPanel cardsPanel = new JPanel();
    private final JButton backButton = new JButton("返回主菜单");
    private final JButton newGameButton = new JButton("新游戏");

    private Mode mode = Mode.LOAD;
    private List<SlotView> slots = List.of();
    private Listener listener;

    public SlotPanel() {
        setBackground(BACKGROUND);
        setLayout(new BorderLayout(0, 16));
        setBorder(BorderFactory.createEmptyBorder(28, 36, 24, 36));
        buildContent();
    }

    private void buildContent() {
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        titleLabel.setFont(new Font(Font.SERIF, Font.BOLD, 30));
        titleLabel.setForeground(TEXT_COLOR);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        subtitleLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        subtitleLabel.setForeground(MUTED);
        subtitleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        header.add(titleLabel);
        header.add(Box.createVerticalStrut(6));
        header.add(subtitleLabel);
        add(header, BorderLayout.NORTH);

        cardsPanel.setOpaque(false);
        cardsPanel.setLayout(new BoxLayout(cardsPanel, BoxLayout.Y_AXIS));
        add(cardsPanel, BorderLayout.CENTER);

        backButton.setFocusPainted(false);
        backButton.addActionListener(event -> listener().onBack());
        newGameButton.setFocusPainted(false);
        newGameButton.addActionListener(event -> listener().onNewGame());

        JPanel footer = new JPanel();
        footer.setOpaque(false);
        footer.setLayout(new BoxLayout(footer, BoxLayout.X_AXIS));
        footer.add(backButton);
        footer.add(Box.createHorizontalStrut(12));
        footer.add(newGameButton);
        footer.add(Box.createHorizontalGlue());
        add(footer, BorderLayout.SOUTH);
    }

    private Listener listener() {
        if (listener == null) {
            throw new IllegalStateException("SlotPanel 还没有注册 Listener");
        }
        return listener;
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void setMode(Mode mode) {
        this.mode = mode;
        rebuild();
    }

    public Mode getMode() {
        return mode;
    }

    public void setSlots(List<SlotView> slots) {
        this.slots = List.copyOf(slots);
        rebuild();
    }

    private void rebuild() {
        if (mode == Mode.LOAD) {
            titleLabel.setText("新游戏 / 读取存档");
            subtitleLabel.setText("点击槽位读取；也可以直接开始新游戏（游客不能存读档）。");
            backButton.setText("返回主菜单");
            newGameButton.setVisible(true);
        } else {
            titleLabel.setText("保存存档");
            subtitleLabel.setText("选择一个槽位保存当前棋局；已有存档会被覆盖。");
            backButton.setText("返回游戏");
            newGameButton.setVisible(false);
        }

        cardsPanel.removeAll();
        for (SlotView slot : slots) {
            cardsPanel.add(buildCard(slot));
            cardsPanel.add(Box.createVerticalStrut(12));
        }
        cardsPanel.revalidate();
        cardsPanel.repaint();
    }

    private JPanel buildCard(SlotView slot) {
        JPanel card = new JPanel(new BorderLayout(12, 0));
        card.setBackground(new Color(255, 248, 228));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(203, 175, 133)),
                BorderFactory.createEmptyBorder(12, 16, 12, 16)));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 92));

        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));

        JLabel title = new JLabel(slot.title());
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        title.setForeground(TEXT_COLOR);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel detail = new JLabel(slot.detail());
        detail.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        detail.setForeground(slot.occupied() && !slot.loadable() ? new Color(177, 43, 39) : MUTED);
        detail.setAlignmentX(Component.LEFT_ALIGNMENT);

        info.add(title);
        info.add(Box.createVerticalStrut(4));
        info.add(detail);
        card.add(info, BorderLayout.CENTER);

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));

        JButton primary = new JButton(mode == Mode.LOAD ? "读取" : "保存");
        primary.setFocusPainted(false);
        primary.addActionListener(event -> {
            if (mode == Mode.LOAD) {
                listener().onLoad(slot.index());
            } else {
                listener().onSave(slot.index());
            }
        });
        actions.add(primary);

        if (slot.occupied()) {
            actions.add(Box.createHorizontalStrut(8));
            JButton delete = new JButton("删除");
            delete.setFocusPainted(false);
            delete.addActionListener(event -> listener().onDelete(slot.index()));
            actions.add(delete);
        }
        card.add(actions, BorderLayout.EAST);
        return card;
    }

    /** 页面把用户操作交给 Controller。 */
    public interface Listener {
        void onNewGame();

        void onLoad(int slot);

        void onSave(int slot);

        void onDelete(int slot);

        void onBack();
    }
}
