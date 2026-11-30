package edu.sustech.xiangqi.controller;

import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.model.Piece;
import edu.sustech.xiangqi.view.BoardPanel;

import javax.swing.SwingUtilities;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * 棋盘输入控制器（Controller 层）。
 * <p>
 * 只负责把鼠标点击翻译成“选中 / 取消选中 / 请求走子”，
 * 规则判定和棋盘状态全部交给 {@link GameController} / Model。
 * 选中状态属于交互状态，因此保存在这里，而不是 View 里。
 */
public final class ChessController extends MouseAdapter {

    private final GameController gameController;
    private final BoardPanel boardPanel;

    private int selectedRow = -1;
    private int selectedCol = -1;

    public ChessController(GameController gameController, BoardPanel boardPanel) {
        this.gameController = gameController;
        this.boardPanel = boardPanel;
    }

    @Override
    public void mouseClicked(MouseEvent event) {
        if (!SwingUtilities.isLeftMouseButton(event)) {
            return;
        }
        Point position = boardPanel.getIntersectionAt(event.getX(), event.getY());
        if (position != null) {
            handleClick(position.y, position.x);
        }
    }

    private void handleClick(int row, int col) {
        // 每次都取最新 Board，避免悔棋 / 重开后继续使用旧引用
        Board board = gameController.getBoard();
        if (board == null || gameController.isGameOver()) {
            clearSelection();
            return;
        }

        // 1. 再次点击已选中的棋子：取消选中
        if (row == selectedRow && col == selectedCol) {
            clearSelection();
            return;
        }

        Piece clickedPiece = board.getPieceAt(row, col);

        // 2. 当前没有选中棋子：只允许选中轮到自己走的一方的棋子
        if (selectedRow < 0) {
            if (clickedPiece != null && clickedPiece.isRed() == gameController.isRedTurn()) {
                select(row, col);
            }
            return;
        }

        // 3. 已选中棋子，又点击了另一枚己方棋子：切换选中
        Piece selectedPiece = board.getPieceAt(selectedRow, selectedCol);
        if (clickedPiece != null && selectedPiece != null
                && clickedPiece.isRed() == selectedPiece.isRed()) {
            select(row, col);
            return;
        }

        // 4. 请求走子；失败则保留选中，让玩家重新点目标点
        if (gameController.tryMove(selectedRow, selectedCol, row, col)) {
            clearSelection();
        }
    }

    private void select(int row, int col) {
        this.selectedRow = row;
        this.selectedCol = col;
        boardPanel.showSelection(row, col);
    }

    /** 悔棋 / 重开 / 游戏结束时由 {@link GameController} 调用。 */
    public void clearSelection() {
        this.selectedRow = -1;
        this.selectedCol = -1;
        boardPanel.clearSelection();
    }
}
