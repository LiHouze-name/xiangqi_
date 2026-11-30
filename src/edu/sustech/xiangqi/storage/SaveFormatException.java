package edu.sustech.xiangqi.storage;

/** 存档内容不合法时抛出，message 可直接展示给用户。 */
public class SaveFormatException extends Exception {
    private static final long serialVersionUID = 1L;

    public SaveFormatException(String message) {
        super(message);
    }
}
