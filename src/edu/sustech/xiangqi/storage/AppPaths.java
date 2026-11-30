package edu.sustech.xiangqi.storage;

import java.nio.file.Path;

/**
 * 应用数据目录。默认放在用户目录下的 {@code .xiangqi}，
 * 可用系统属性 {@code -Dxiangqi.home=...} 覆盖（测试/绿色版很有用）。
 */
public final class AppPaths {

    public static final String HOME_PROPERTY = "xiangqi.home";

    private AppPaths() {
    }

    public static Path appDir() {
        String override = System.getProperty(HOME_PROPERTY);
        if (override != null && !override.isBlank()) {
            return Path.of(override).toAbsolutePath();
        }
        return Path.of(System.getProperty("user.home"), ".xiangqi").toAbsolutePath();
    }
}
