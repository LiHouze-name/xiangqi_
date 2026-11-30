package edu.sustech.xiangqi.model;

// 保存棋盘数据，并统一检查和执行移动
import java.util.HashMap;//引入并维护HashMap反向表用来实现棋子->坐标的O(1)查找
import java.util.Map;

public class Board {
    // 定义棋盘大小
    public static final int ROWS = 10;
    public static final int COLS = 9;
    private boolean ISREDTURN=true;
    private HashMap<Piece, Pos> ptopos=new HashMap<>();//反向表
    // 存储棋子位置
    private final Piece[][] pieces = new Piece[ROWS][COLS];
    protected Board() {
        initializePieces();
    }
    private void placePiece(Piece piece,int r,int c){
        ptopos.put(piece,new Pos(r,c));
        pieces[r][c]=piece;
    }//实现了每个棋子两张表的初始化
    private Piece redgeneralpiece;
    private Piece blackgeneralpiece;//把将帅变量的作用域扩大，用于判断将帅见面

    protected void initializePieces() {
        //红仕
        placePiece(new AdvisorPiece(true),9,3);
        placePiece(new AdvisorPiece(true),9,5);
        //黑士
        placePiece(new AdvisorPiece(false),0,3);
        placePiece(new AdvisorPiece(false),0,5);
        //帥
        redgeneralpiece=new GeneralPiece(true);
        placePiece(redgeneralpiece,9,4);
        //将
        blackgeneralpiece=new GeneralPiece(false);
        placePiece(blackgeneralpiece ,0,4);
        //红俥
        placePiece(new Car(true),9,0);
        placePiece(new Car(true),9,8);
        //黑車
        placePiece(new Car(false),0,0);
        placePiece(new Car(false),0,8);
        //红傌
        placePiece(new Horse(true),9,1);
        placePiece(new Horse(true),9,7);
        //黑馬
        placePiece(new Horse(false),0,1);
        placePiece(new Horse(false),0,7);
        //红相
        placePiece(new Elephant(true),9,2);
        placePiece(new Elephant(true),9,6);
        //象
        placePiece( new Elephant(false),0,2);
        placePiece( new Elephant(false),0,6);
        //红炮
        placePiece(new Cannon(true),7,1);
        placePiece(new Cannon(true),7,7);
        //砲
        placePiece(new Cannon(false),2,1);
        placePiece(new Cannon(false),2,7);
        //红兵
        placePiece(new Pawn(true),6,0);
        placePiece(new Pawn(true),6,2);
        placePiece(new Pawn(true),6,4);
        placePiece(new Pawn(true),6,6);
        placePiece(new Pawn(true),6,8);
        //卒
        placePiece(new Pawn(false),3,0);
        placePiece(new Pawn(false),3,2);
        placePiece(new Pawn(false),3,4);
        placePiece(new Pawn(false),3,6);
        placePiece(new Pawn(false),3,8);
        //红	黑
        //帥	將
        //仕	士
        //相	象
        //俥	車
        //傌	馬
        //炮	砲
        //兵	卒
        //棋子已加完
    }

    //拷贝构造：共享 Piece 引用
     protected Board(Board other) {
        this.ISREDTURN = other.ISREDTURN;
        this.redgeneralpiece = other.redgeneralpiece;
        this.blackgeneralpiece = other.blackgeneralpiece;
        this.ptopos = new HashMap<>(other.ptopos);
        for (int r = 0; r < ROWS; r++) {
            System.arraycopy(other.pieces[r], 0, this.pieces[r], 0, COLS);
        }
    }

    protected void Move(int fromRow, int fromCol, int toRow, int toCol){//用这个实际移动
        Piece piece = getPieceAt(fromRow, fromCol);
        Piece captured = pieces[toRow][toCol];
        pieces[fromRow][fromCol] = null;
        pieces[toRow][toCol] = piece;
        //移动被记录在二维数组了
        //同步维护HashMap
        if (captured!=null) ptopos.remove(captured);
        ptopos.put(piece, new Pos(toRow, toCol));
    }//从trymove单分出来的“实际移动+维护”//不带回合切换，由调用方负责

    protected void undoMove(int fromRow, int fromCol, int toRow, int toCol, Piece capturedPiece) {//不带回合切换，由调用方负责
        Piece moving = pieces[toRow][toCol]; // 当前在终点的子

        // 1. 移动回起点
        pieces[fromRow][fromCol] = moving;
        ptopos.put(moving, new Pos(fromRow, fromCol));

        // 2. 恢复被吃的子到终点
        pieces[toRow][toCol] = capturedPiece;
        if (capturedPiece != null) {
            ptopos.put(capturedPiece, new Pos(toRow, toCol));
        }


    }

    //检查走完后将帅是否安全用的方法（包括照面检查）
    protected boolean isGeneralSafe(boolean redside) {
        Piece my = redside ? redgeneralpiece : blackgeneralpiece;
        Pos gp = ptopos.get(my);
        if (gp == null) return false;               // 防NPE
        int gr = gp.r(), gc = gp.c();               // 取值提到循环外
        for (Map.Entry<Piece, Pos> e : ptopos.entrySet()) {
            Piece p = e.getKey();
            if (p.isRed() == redside) continue;
            Pos pos = e.getValue();
            if (p.canMove(this, pos.r(), pos.c(), gr, gc)) return false;
        }
        return !isFacing();
    }

    protected boolean tryMove(int fromRow, int fromCol, int toRow, int toCol) {//不再实际移动
        if (!isInside(fromRow, fromCol) || !isInside(toRow, toCol)) {
            return false;
        }
        if (fromRow == toRow && fromCol == toCol) {
            return false;
        }

        Piece piece = getPieceAt(fromRow, fromCol);
        if (piece == null) {
            return false;
        }

        // 已加入回合检查，只允许当前一方移动自己的棋子——李厚泽
        if(getPieceAt(fromRow, fromCol).isRed()!= getISREDTURN()){
            return false;
        }

        // 区分己方占用与敌方棋子，并实现吃子——李厚泽
        if (getPieceAt(toRow, toCol) != null&&(getPieceAt(toRow, toCol).isRed()==getPieceAt(fromRow, fromCol).isRed() )) {
            return false;
        }

        if (!piece.canMove(this, fromRow, fromCol, toRow, toCol)) {
            return false;//棋子自身行走规则
        }

        // 检查走完后己方将帅是否安全
        Board vboard=new Board(this);
        vboard.Move(fromRow, fromCol,  toRow, toCol);
        if (!vboard.isGeneralSafe(ISREDTURN)){
            return false;
        }
        return true;
    }//结束trymove


    protected boolean isFacing(){
        if (ptopos.get(redgeneralpiece).c() == ptopos.get(blackgeneralpiece).c()) {
            int num = 0;
            int rr = ptopos.get(redgeneralpiece).r();
            int br = ptopos.get(blackgeneralpiece).r();
            for (int i = Math.min(rr, br) + 1; i < Math.max(rr, br); i++) {
                if (getPieceAt(i, ptopos.get(redgeneralpiece).c()) != null) {
                    num++;
                }
            }
            if (num == 0) {
                return true;
            }
        }
        return false;
    }


    protected boolean hasAnyLegalMove(boolean redSide) {
        // 直接遍历反向表，拿到所有存活棋子的坐标
        for (Map.Entry<Piece, Pos> entry : ptopos.entrySet()) {
            Piece piece = entry.getKey();
            if (piece.isRed() != redSide) continue;
            Pos pos = entry.getValue();
            int fr = pos.r();
            int fc = pos.c();
            Board vboard=new Board(this);
            // 内层只遍历目标点
            for (int tr = 0; tr < ROWS; tr++) {
                for (int tc = 0; tc < COLS; tc++) {
                    if (tr == fr && tc == fc) continue;
                    Piece capturedPiece=getPieceAt(tr, tc);
                    if (piece.canMove(vboard,fr, fc,  tr, tc)&&((vboard.getPieceAt(tr,tc)==null)||(vboard.getPieceAt(tr,tc)!=null&&vboard.getPieceAt(tr,tc).isRed()!=redSide))) {
                        vboard.Move(fr, fc,  tr, tc);
                        if (vboard.isGeneralSafe(redSide)) {
                            return true;
                        }else {vboard.undoMove(fr, fc,  tr, tc,capturedPiece);}
                    }
                }
            }
        }
        return false;
    }

    protected boolean getISREDTURN() {
        return ISREDTURN;
    }

    public boolean isInside(int row, int col) {
        return row >= 0 && row < ROWS && col >= 0 && col < COLS;
    }

    // 判断传入的棋盘位置是否有棋子，有的话返回到底是什么棋子
    public Piece getPieceAt(int row, int col) {
        if (!isInside(row, col)) {
            return null;
        }
        return pieces[row][col];
    }

    protected void switchTurn() {
        ISREDTURN=!ISREDTURN;
    }
}
record Pos(int r,int c){}//辅助类(record都是不能变的实例，要变只能删+new)


