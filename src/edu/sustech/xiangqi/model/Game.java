package edu.sustech.xiangqi.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Game {
    private final GameMode gameMode;
    private Board board;
    private final Board initialBoard;// 初始快照，用于悔棋和存档
    private boolean checked;
    private boolean isStalemate;
    private boolean isDraw;
    private boolean redisincheck;//红方被将军
    private boolean blackisincheck;//黑方被将军
    private boolean isEnd;
    private boolean isRedWin;
    private boolean isRedTurn;
    private String redPlayer;
    private String blackPlayer;
    private final List<StepRecord> history = new ArrayList<>();
    public Game(GameMode gameMode,Board board,String redPlayer,String blackPlayer) {
        this.gameMode = gameMode;
        if (board == null) {
            board=new Board();
        }
        this.board = board;
        this.initialBoard = new Board(board); // 拷贝构造需要是包可见或 public
        isEnd = false;
        isRedWin = false;
        redisincheck=false;//红方被将军
        blackisincheck=false;//黑方被将军
        isRedTurn=board.getISREDTURN();
        this.redPlayer=redPlayer;
        this.blackPlayer=blackPlayer;

    }

    //各个getter
    public String getSecondPlayer() {return redPlayer;}
    public String getFirstPlayer() {return blackPlayer;}
    public Board getInitialBoard() {return new Board(initialBoard);}
    public boolean isChecked() {return checked;}
    public boolean isStalemate() {return isStalemate;}
    public boolean isDraw() {return isDraw;}
    public GameMode getGameMode() {
        return gameMode;
    }
    public Board getBoard() {
        return board;
    }
    public boolean isRedisincheck() {return redisincheck;}
    public boolean isBlackisincheck() {return blackisincheck;}
    public boolean isNextIsRed() {return isRedTurn;}
    public boolean isEnd() {
        return isEnd;
    }
    public boolean isRedWin() {
        return isRedWin;
    }
    public boolean isRedTurn() {return isRedTurn;}
    public List<StepRecord> getHistory() {
        return Collections.unmodifiableList(history);
    }// 提供只读历史，防止外部直接修改

    //Game层面的移动+输赢判定
    public boolean tryMove(int fr, int fc, int tr, int tc) {
        if (isEnd) return false; // 游戏结束禁止走子
        Piece captured = board.getPieceAt(tr, tc);
        //  检查并执行走子（Board 内部已经尽掉了规则和送将）
        if (board.tryMove(fr, fc, tr, tc)) {
            board.Move(fr, fc, tr, tc);
            board.switchTurn();
            // 记录历史
            history.add(new StepRecord(fr, fc, tr, tc, captured));
            isRedTurn = board.getISREDTURN();
            // 检查是否将死、困毙+输赢判定
            redisincheck   = !board.isGeneralSafe(true);
            blackisincheck = !board.isGeneralSafe(false);
            checked        = isRedTurn ? redisincheck : blackisincheck;
            if (!board.hasAnyLegalMove(isRedTurn)) {
                isEnd = true;
                isRedWin = !isRedTurn;
                isStalemate = !checked;   // 需要加这个字段区分结束原因
            }
            return true;
        }
        return false;
    }


    public void Draw() {//和棋的Game层实现
        isEnd=true;
        isDraw = true;
    }

    public boolean isInCheck(boolean ISREDTURN){//检查某方是否被将军（返回是或否+修改棋盘上的inCheck字段状态）
        boolean isgeneralsafe=board.isGeneralSafe(ISREDTURN);
        if (ISREDTURN) {
            redisincheck = !isgeneralsafe;
        } else {
            blackisincheck = !isgeneralsafe;
        }
        return !isgeneralsafe;
    }

    public void undoARound() {//撤销的Game层实现
        if (history.isEmpty()) return;
        if (isDraw) return;
        int n = Math.min(2, history.size());
        // 1.从history中取出最后一步，并从历史中删除
        for (int i = 0; i < n ; i++) {
            StepRecord lastStep = history.removeLast();
            //让棋盘逆向操作
            board.undoMove(lastStep.fromRow(),lastStep.fromCol(),lastStep.toRow(),lastStep.toCol(),lastStep.capturedPiece());
            board.switchTurn();//变board的回合，因为undo里没有回合切换
            isRedTurn=board.getISREDTURN();
        }
        //游戏恢复未结束状态
        isEnd = false;
        isStalemate= false;
        isRedWin=false;
        redisincheck   = !board.isGeneralSafe(true);
        blackisincheck = !board.isGeneralSafe(false);
        checked        = isRedTurn ? redisincheck : blackisincheck;
    }
}
// 吃子时 capturedPiece 记录被吃的子；如果没吃子，就是 null
record StepRecord(int fromRow, int fromCol, int toRow, int toCol, Piece capturedPiece) {}


