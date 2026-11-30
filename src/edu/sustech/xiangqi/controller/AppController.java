package edu.sustech.xiangqi.controller;

import edu.sustech.xiangqi.model.GameMode;
import edu.sustech.xiangqi.storage.AccountStore;
import edu.sustech.xiangqi.storage.AppPaths;
import edu.sustech.xiangqi.storage.SaveData;
import edu.sustech.xiangqi.storage.SaveRepository;
import edu.sustech.xiangqi.storage.UserSession;
import edu.sustech.xiangqi.view.GamePanel;
import edu.sustech.xiangqi.view.LoginPanel;
import edu.sustech.xiangqi.view.MainFrame;
import edu.sustech.xiangqi.view.MainMenuPanel;
import edu.sustech.xiangqi.view.SlotPanel;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 应用总控制器（Controller 层）。
 * <p>
 * 负责页面流转和跨页面状态：
 * <pre>
 * 登录（游客 / 账号）→ 主菜单（开始游戏 / 继续当前对局 / 退出）
 *                    → 新游戏 + 3 个存读档槽 → 对局
 * </pre>
 * 页面本身不认识 storage，storage 也不认识 View；两边都由这里连接。
 */
public final class AppController {

    private static final String CARD_LOGIN = "login";
    private static final String CARD_MENU = "menu";
    private static final String CARD_SLOTS = "slots";
    private static final String CARD_GAME = "game";

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final AccountStore accountStore = new AccountStore(AppPaths.appDir());

    private MainFrame frame;
    private LoginPanel loginPanel;
    private MainMenuPanel menuPanel;
    private SlotPanel slotPanel;
    private GamePanel gamePanel;
    private GameController gameController;

    /** 当前登录会话；未登录时为 null。 */
    private UserSession session;

    /** 当前账号的存档仓库；游客为 null。 */
    private SaveRepository saves;

    private boolean started;

    public void start() {
        if (started) {
            return;
        }
        started = true;

        frame = new MainFrame();
        loginPanel = new LoginPanel();
        menuPanel = new MainMenuPanel();
        slotPanel = new SlotPanel();
        gamePanel = new GamePanel();
        gameController = new GameController(gamePanel);

        frame.addCard(CARD_LOGIN, loginPanel);
        frame.addCard(CARD_MENU, menuPanel);
        frame.addCard(CARD_SLOTS, slotPanel);
        frame.addCard(CARD_GAME, gamePanel);

        wireLogin();
        wireMenu();
        wireSlots();
        wireGame();

        frame.showCard(CARD_LOGIN);
        frame.setVisible(true);
    }

    // ------------------------------------------------------------------
    // 登录
    // ------------------------------------------------------------------

    private void wireLogin() {
        loginPanel.setListener(new LoginPanel.Listener() {
            @Override
            public void onGuest() {
                enterSession(new UserSession("游客", true, null));
            }

            @Override
            public void onLogin(String username, char[] password) {
                try {
                    enterSession(accountStore.login(username, password));
                } catch (AccountStore.AuthException e) {
                    loginPanel.setMessage(e.getMessage());
                } catch (IOException e) {
                    loginPanel.setMessage("账号文件读写失败：" + e.getMessage());
                } finally {
                    Arrays.fill(password, '\0');
                }
            }

            @Override
            public void onRegister(String username, char[] password, char[] confirm) {
                if (!Arrays.equals(password, confirm)) {
                    loginPanel.setMessage("两次输入的密码不一致");
                    return;
                }
                try {
                    enterSession(accountStore.register(username, password));
                } catch (AccountStore.AuthException e) {
                    loginPanel.setMessage(e.getMessage());
                } catch (IOException e) {
                    loginPanel.setMessage("账号文件读写失败：" + e.getMessage());
                } finally {
                    Arrays.fill(password, '\0');
                    Arrays.fill(confirm, '\0');
                }
            }
        });
    }

    private void enterSession(UserSession newSession) {
        this.session = newSession;
        this.saves = newSession.canSave()
                ? new SaveRepository(AppPaths.appDir(), newSession.username())
                : null;

        loginPanel.reset();
        menuPanel.setWelcome("当前账号：" + newSession.displayName());
        menuPanel.setHint(newSession.canSave()
                ? "存档只保存在本机，并用当前账号密码生成 HMAC 签名。"
                : "游客模式：棋局不会被保存，也不能读取存档。");
        menuPanel.setContinueEnabled(gameController.hasGame());
        gamePanel.setSaveEnabled(newSession.canSave());
        frame.showCard(CARD_MENU);
    }

    // ------------------------------------------------------------------
    // 主菜单
    // ------------------------------------------------------------------

    private void wireMenu() {
        menuPanel.setListener(new MainMenuPanel.Listener() {
            @Override
            public void onStartGame() {
                refreshSlots(SlotPanel.Mode.LOAD);
                frame.showCard(CARD_SLOTS);
            }

            @Override
            public void onContinueGame() {
                if (!gameController.hasGame()) {
                    frame.showMessage("还没有进行中的对局，请先开始游戏。");
                    return;
                }
                gamePanel.setSaveEnabled(session != null && session.canSave());
                frame.showCard(CARD_GAME);
            }

            @Override
            public void onExit() {
                if (frame.confirm("确定要退出游戏吗？")) {
                    System.exit(0);
                }
            }
        });
    }

    // ------------------------------------------------------------------
    // 新游戏 / 存读档
    // ------------------------------------------------------------------

    private void wireSlots() {
        slotPanel.setListener(new SlotPanel.Listener() {
            @Override
            public void onNewGame() {
                if (gameController.hasGame()
                        && !frame.confirm("开始新游戏会丢弃当前未保存的棋局，确定吗？")) {
                    return;
                }
                startGame();
            }

            @Override
            public void onLoad(int slot) {
                loadGame(slot);
            }

            @Override
            public void onSave(int slot) {
                saveGame(slot);
            }

            @Override
            public void onDelete(int slot) {
                deleteSlot(slot);
            }

            @Override
            public void onBack() {
                if (slotPanel.getMode() == SlotPanel.Mode.SAVE) {
                    frame.showCard(CARD_GAME);
                } else {
                    frame.showCard(CARD_MENU);
                }
            }
        });
    }

    private void startGame() {
        gameController.start(GameMode.PVP_LOCAL, session.displayName(), "黑方");
        gamePanel.setSaveEnabled(session.canSave());
        frame.showCard(CARD_GAME);
    }

    private void loadGame(int slot) {
        if (saves == null) {
            frame.showMessage("游客模式不能读取存档，请用账号登录。");
            return;
        }

        SaveRepository.SlotRead read = saves.read(slot, session.signingKey());
        switch (read.status()) {
            case EMPTY -> frame.showMessage("存档 " + slot + " 是空的。");
            case INVALID_SIGNATURE, CORRUPT -> frame.showError("无法读取存档 " + slot + "：" + read.detail());
            case OK -> {
                if (gameController.hasGame()
                        && !frame.confirm("读取存档会覆盖当前棋局，确定吗？")) {
                    return;
                }
                try {
                    gameController.resume(read.data());
                    gamePanel.setSaveEnabled(session.canSave());
                    frame.showCard(CARD_GAME);
                } catch (IllegalArgumentException e) {
                    frame.showError("读取存档失败：" + e.getMessage());
                }
            }
        }
    }

    private void saveGame(int slot) {
        if (saves == null) {
            frame.showMessage("游客模式不能保存存档，请用账号登录。");
            return;
        }
        if (!gameController.hasGame()) {
            frame.showMessage("还没有开局，不能存档。");
            return;
        }

        SaveRepository.SlotRead existing = saves.read(slot, session.signingKey());
        if (existing.status() != SaveRepository.Status.EMPTY
                && !frame.confirm("存档 " + slot + " 已有内容，确定覆盖吗？")) {
            return;
        }

        try {
            saves.write(slot, gameController.snapshot(), session.signingKey());
            frame.showMessage("已保存到存档 " + slot + "。");
            frame.showCard(CARD_GAME);
        } catch (IOException e) {
            frame.showError("保存失败：" + e.getMessage());
        }
    }

    private void deleteSlot(int slot) {
        if (saves == null) {
            frame.showMessage("游客模式没有存档。");
            return;
        }
        SaveRepository.SlotRead existing = saves.read(slot, session.signingKey());
        if (existing.status() == SaveRepository.Status.EMPTY) {
            frame.showMessage("存档 " + slot + " 已经是空的。");
            return;
        }
        if (!frame.confirm("确定删除存档 " + slot + " 吗？")) {
            return;
        }

        try {
            saves.delete(slot);
            refreshSlots(slotPanel.getMode());
        } catch (IOException e) {
            frame.showError("删除失败：" + e.getMessage());
        }
    }

    private void refreshSlots(SlotPanel.Mode mode) {
        slotPanel.setMode(mode);
        slotPanel.setSlots(buildSlotViews());
    }

    private List<SlotPanel.SlotView> buildSlotViews() {
        List<SlotPanel.SlotView> views = new ArrayList<>(SaveRepository.SLOT_COUNT);
        for (int slot = 1; slot <= SaveRepository.SLOT_COUNT; slot++) {
            String title = "存档 " + slot;
            if (saves == null) {
                views.add(new SlotPanel.SlotView(slot, title, "游客模式：不保存存档", false, false));
                continue;
            }

            SaveRepository.SlotRead read = saves.read(slot, session.signingKey());
            boolean occupied = read.status() != SaveRepository.Status.EMPTY;
            String detail = switch (read.status()) {
                case EMPTY -> "空存档";
                case OK -> describe(read.data());
                case INVALID_SIGNATURE -> "签名校验失败，存档可能被改动，无法读取";
                case CORRUPT -> "存档损坏：" + read.detail();
            };
            views.add(new SlotPanel.SlotView(slot, title, detail, occupied, read.loadable()));
        }
        return views;
    }

    private static String describe(SaveData data) {
        return data.redPlayer() + " 对 " + data.blackPlayer()
                + " · " + data.moves().size() + " 步 · "
                + data.savedAt().format(DATE_FORMAT);
    }

    // ------------------------------------------------------------------
    // 对局
    // ------------------------------------------------------------------

    private void wireGame() {
        gamePanel.setListener(new GamePanel.Listener() {
            @Override
            public void onUndo() {
                gameController.undo();
            }

            @Override
            public void onRestart() {
                if (frame.confirm("重新开始当前对局？未保存的进度会丢失。")) {
                    gameController.restart();
                }
            }

            @Override
            public void onSave() {
                if (session == null || !session.canSave()) {
                    frame.showMessage("游客模式不能保存，请用账号登录。");
                    return;
                }
                refreshSlots(SlotPanel.Mode.SAVE);
                frame.showCard(CARD_SLOTS);
            }

            @Override
            public void onExit() {
                if (frame.confirm("返回主菜单？当前对局仍可通过“继续当前对局”回来。")) {
                    menuPanel.setContinueEnabled(gameController.hasGame());
                    frame.showCard(CARD_MENU);
                }
            }
        });
    }
}
