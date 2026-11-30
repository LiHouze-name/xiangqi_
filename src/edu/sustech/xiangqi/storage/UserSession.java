package edu.sustech.xiangqi.storage;

/**
 * 一次登录会话。
 *
 * @param username   账号名；游客为“游客”
 * @param guest      是否游客（游客不保存存档）
 * @param signingKey 用来给存档做 HMAC 签名的密钥：就是该账号密码的 PBKDF2 哈希；
 *                   游客为 {@code null}
 */
public record UserSession(String username, boolean guest, byte[] signingKey) {

    public UserSession {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("账号名不能为空");
        }
        if (guest) {
            signingKey = null;
        } else if (signingKey == null) {
            throw new IllegalArgumentException("账号会话必须有签名密钥");
        } else {
            signingKey = signingKey.clone();
        }
    }

    @Override
    public byte[] signingKey() {
        return signingKey == null ? null : signingKey.clone();
    }

    public boolean canSave() {
        return !guest && signingKey != null;
    }

    public String displayName() {
        return guest ? "游客" : username;
    }
}
