package edu.sustech.xiangqi.controller;

import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.model.Game;
import edu.sustech.xiangqi.model.GameMode;
import edu.sustech.xiangqi.view.BoardPanel;
import edu.sustech.xiangqi.view.MainFrame;

import javax.swing.*;

public class GameController {
    private Game game;
    private BoardPanel boardPanel;
    private ChessController chessController;
    public void startGame(GameMode gameMode, Board board) {
        game = new Game(gameMode,board);
        boardPanel = new BoardPanel(game.getBoard());
        chessController = new ChessController(game.getBoard(), boardPanel);
        boardPanel.addMouseListener(chessController);

        // 构建侧边栏按钮并绑定事件
        JButton undoBtn = new JButton("悔棋");
        undoBtn.addActionListener(e -> {
            game.undo();
            boardPanel.repaint(); // 通知 UI 刷新
        });

        mainFrame.showGamePanel(boardPanel);
    }

    // 供 ChessController 调用
    public boolean tryMove(int fr, int fc, int tr, int tc) {
        if (game.tryMove(fr, fc, tr, tc)) {
            boardPanel.repaint();
            // TODO: 检查游戏结束
            return true;
        }
        return false;
    }

}
