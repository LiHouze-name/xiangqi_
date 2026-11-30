package edu.sustech.xiangqi.controller;

import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.model.Game;
import edu.sustech.xiangqi.model.GameMode;
import edu.sustech.xiangqi.storage.SaveData;
import edu.sustech.xiangqi.view.GamePanel;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 游戏主控制器（Controller 层）。
 * <p>
 * 负责把 Model 和 View 粘起来：
 * <ul>
 *   <li>创建 / 重开 {@link Game}；</li>
 *   <li>接收 {@link ChessController} 的走子请求并调用 Model；</li>
 *   <li>同步维护一份走子记录（Model 的 history 不对外暴露），用于悔棋和存档；</li>
 *   <li>在状态变化后刷新 {@link GamePanel}。</li>
 * </ul>
 * View 不依赖 Controller，Model 不依赖 View；只有 Controller 同时认识两边。
 */
public final class GameController {

    private final GamePanel panel;
    private final ChessController chessController;

    private Game game;

    /** 当前对局配置，重开 / 存档时复用。 */
    private GameMode gameMode = GameMode.PVP_LOCAL;
    private String redPlayer = "红方";
    private String blackPlayer = "黑方";

    /**
     * 与 Model 内部 history 一一对应的走子记录。
     * 悔棋时 model 一次撤一个回合（最多 2 步），这里也同步删掉最后最多 2 条。
     */
    private final List<SaveData.Move> moves = new ArrayList<>();

    public GameController(GamePanel panel) {
        this.panel = panel;
        this.chessController = new ChessController(this, panel.getBoardPanel());
        panel.getBoardPanel().addMouseListener(chessController);
    }

    /** 开始一局新棋；board 传 null 时由 Model 内部创建标准棋盘。 */
    public void start(GameMode mode, String redPlayer, String blackPlayer) {
        this.gameMode = mode;
        this.redPlayer = redPlayer;
        this.blackPlayer = blackPlayer;
        this.game = new Game(mode, null, redPlayer, blackPlayer);
        this.moves.clear();

        panel.getBoardPanel().setBoard(game.getBoard());
        chessController.clearSelection();
        refresh();
    }

    /**
     * 从存档恢复：新建一盘棋，然后重放存档里的每一步。
     * 任何一步重放失败都抛出 {@link IllegalArgumentException}，调用方负责提示。
     */
    public void resume(SaveData data) {
        Game replay = new Game(data.mode(), null, data.redPlayer(), data.blackPlayer());
        List<SaveData.Move> replayed = new ArrayList<>(data.moves().size());

        for (int i = 0; i < data.moves().size(); i++) {
            SaveData.Move move = data.moves().get(i);
            boolean ok = replay.tryMove(move.fromRow(), move.fromCol(), move.toRow(), move.toCol());
            if (!ok) {
                throw new IllegalArgumentException("存档第 " + (i + 1) + " 步无法重放，存档可能已损坏");
            }
            replayed.add(move);
        }

        this.gameMode = data.mode();
        this.redPlayer = data.redPlayer();
        this.blackPlayer = data.blackPlayer();
        this.game = replay;
        this.moves.clear();
        this.moves.addAll(replayed);

        panel.getBoardPanel().setBoard(replay.getBoard());
        chessController.clearSelection();
        refresh();
    }

    /** 按当前配置重开。 */
    public void restart() {
        start(gameMode, redPlayer, blackPlayer);
    }

    /**
     * 供 {@link ChessController} 调用：请求走子。
     *
     * @return 是否走子成功
     */
    public boolean tryMove(int fromRow, int fromCol, int toRow, int toCol) {
        if (game == null || game.isEnd()) {
            return false;
        }
        if (!game.tryMove(fromRow, fromCol, toRow, toCol)) {
            return false;
        }

        moves.add(new SaveData.Move(fromRow, fromCol, toRow, toCol));
        refresh();
        if (game.isEnd()) {
            showGameOver();
        }
        return true;
    }

    /** 悔棋一个回合（Model 一次撤 1~2 步）。 */
    public void undo() {
        if (game == null || moves.isEmpty()) {
            return;
        }
        game.undoARound();
        int steps = Math.min(2, moves.size());
        for (int i = 0; i < steps; i++) {
            moves.remove(moves.size() - 1);
        }

        chessController.clearSelection();
        refresh();
    }

    /** 当前棋局快照，交给 SaveRepository 加签名后写盘。 */
    public SaveData snapshot() {
        if (game == null) {
            throw new IllegalStateException("还没有开局，不能存档");
        }
        return new SaveData(gameMode, redPlayer, blackPlayer, LocalDateTime.now(), moves);
    }

    public boolean hasGame() {
        return game != null;
    }

    public Board getBoard() {
        return game == null ? null : game.getBoard();
    }

    public boolean isRedTurn() {
        return game != null && game.isRedTurn();
    }

    public boolean isGameOver() {
        return game != null && game.isEnd();
    }

    // ------------------------------------------------------------------
    // View 刷新
    // ------------------------------------------------------------------

    private void refresh() {
        panel.getBoardPanel().repaint();

        if (game == null) {
            panel.setTurnText(" ");
            panel.setStatusText("未开始");
            panel.setUndoEnabled(false);
            return;
        }

        String name = game.isRedTurn() ? redPlayer : blackPlayer;
        panel.setTurnText(game.isRedTurn() ? "轮到红方：" + name : "轮到黑方：" + name);
        panel.setStatusText(describeState());
        panel.setUndoEnabled(!moves.isEmpty());
    }

    private String describeState() {
        if (game.isEnd()) {
            if (game.isDraw()) {
                return "和棋";
            }
            return game.isRedWin() ? "红方胜" : "黑方胜";
        }
        if (game.isChecked()) {
            return game.isRedTurn() ? "红方被将军" : "黑方被将军";
        }
        return "对局进行中";
    }

    private void showGameOver() {
        String result;
        if (game.isDraw()) {
            result = "和棋";
        } else {
            String winner = game.isRedWin() ? "红方" : "黑方";
            String reason = game.isStalemate() ? "困毙" : "将死";
            result = winner + "获胜（" + reason + "）";
        }
        panel.showMessage(result);
    }
}
