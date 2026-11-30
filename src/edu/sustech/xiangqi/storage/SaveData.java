package edu.sustech.xiangqi.storage;

import edu.sustech.xiangqi.model.Board;
import edu.sustech.xiangqi.model.GameMode;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * 一局棋的存档数据。
 * <p>
 * 不序列化 Model 内部对象：只记录模式、双方名字和“从开局到当前”的走子序列，
 * 读档时由 GameController 重新播放这些走子来还原棋局。
 * 这样完全不用改动 Model 层。
 * <p>
 * 序列化格式是纯文本（每行一个字段），随后整体交给 SaveRepository 计算 HMAC 签名。
 */
public record SaveData(GameMode mode, String redPlayer, String blackPlayer,
                       LocalDateTime savedAt, List<Move> moves) {

    public SaveData {
        moves = List.copyOf(moves);
    }

    /** 一步走子。 */
    public record Move(int fromRow, int fromCol, int toRow, int toCol) {
    }

    public String toPayload() {
        StringBuilder text = new StringBuilder();
        text.append("version=1\n");
        text.append("mode=").append(mode.name()).append('\n');
        text.append("red=").append(oneLine(redPlayer)).append('\n');
        text.append("black=").append(oneLine(blackPlayer)).append('\n');
        text.append("savedAt=").append(savedAt).append('\n');
        text.append("moves=").append(moves.size()).append('\n');
        for (Move move : moves) {
            text.append(move.fromRow()).append(',')
                    .append(move.fromCol()).append(',')
                    .append(move.toRow()).append(',')
                    .append(move.toCol()).append('\n');
        }
        return text.toString();
    }

    public static SaveData fromPayload(String payload) throws SaveFormatException {
        if (payload == null || payload.isBlank()) {
            throw new SaveFormatException("存档内容为空");
        }

        String[] lines = payload.split("\n", -1);
        int index = 0;
        if (index >= lines.length || !"version=1".equals(lines[index++].trim())) {
            throw new SaveFormatException("不支持的存档版本");
        }

        String modeText = null;
        String red = null;
        String black = null;
        String savedAtText = null;
        int moveCount = -1;

        while (index < lines.length) {
            String line = lines[index];
            if (line.startsWith("moves=")) {
                moveCount = parseInt(line.substring("moves=".length()), "走子数量");
                index++;
                break;
            }
            int separator = line.indexOf('=');
            if (separator < 0) {
                throw new SaveFormatException("无法解析存档行：" + line);
            }
            String key = line.substring(0, separator);
            String value = line.substring(separator + 1);
            switch (key) {
                case "mode" -> modeText = value;
                case "red" -> red = value;
                case "black" -> black = value;
                case "savedAt" -> savedAtText = value;
                default -> {
                    // 忽略未知字段，方便以后加字段
                }
            }
            index++;
        }

        if (modeText == null || red == null || black == null || savedAtText == null || moveCount < 0) {
            throw new SaveFormatException("存档缺少必要字段");
        }
        if (moveCount > 10_000) {
            throw new SaveFormatException("存档走子数量异常：" + moveCount);
        }

        GameMode mode;
        try {
            mode = GameMode.valueOf(modeText);
        } catch (IllegalArgumentException e) {
            throw new SaveFormatException("未知的游戏模式：" + modeText);
        }

        LocalDateTime savedAt;
        try {
            savedAt = LocalDateTime.parse(savedAtText);
        } catch (DateTimeParseException e) {
            throw new SaveFormatException("存档时间格式错误：" + savedAtText);
        }

        List<Move> moves = new ArrayList<>(moveCount);
        for (int i = 0; i < moveCount; i++) {
            while (index < lines.length && lines[index].isBlank()) {
                index++;
            }
            if (index >= lines.length) {
                throw new SaveFormatException("走子记录数量不足");
            }
            moves.add(parseMove(lines[index++]));
        }

        return new SaveData(mode, red, black, savedAt, moves);
    }

    private static Move parseMove(String line) throws SaveFormatException {
        String[] parts = line.split(",", -1);
        if (parts.length != 4) {
            throw new SaveFormatException("走子记录格式错误：" + line);
        }
        int fromRow = parseInt(parts[0], "起点行");
        int fromCol = parseInt(parts[1], "起点列");
        int toRow = parseInt(parts[2], "终点行");
        int toCol = parseInt(parts[3], "终点列");
        if (!inside(fromRow, fromCol) || !inside(toRow, toCol)) {
            throw new SaveFormatException("走子记录超出棋盘范围：" + line);
        }
        return new Move(fromRow, fromCol, toRow, toCol);
    }

    private static boolean inside(int row, int col) {
        return row >= 0 && row < Board.ROWS && col >= 0 && col < Board.COLS;
    }

    private static int parseInt(String text, String field) throws SaveFormatException {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new SaveFormatException(field + "不是数字：" + text);
        }
    }

    /** 名字来自账号/界面，写进单行字段前去掉换行，避免破坏格式。 */
    private static String oneLine(String value) {
        if (value == null) {
            return "";
        }
        return value.replace('\n', ' ').replace('\r', ' ').replace('\t', ' ');
    }
}
