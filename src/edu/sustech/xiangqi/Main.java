package edu.sustech.xiangqi;

import edu.sustech.xiangqi.controller.AppController;

import javax.swing.SwingUtilities;

/**
 * 程序入口。
 * <p>
 * 只负责把 {@link AppController} 放到 Swing 事件线程上启动；
 * 登录、页面流转、对局和存档都在 Controller 层完成。
 */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new AppController().start());
    }
}
