package edu.sustech.xiangqi.storage;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 本地账号存储。
 * <p>
 * 文件格式（{@code ~/.xiangqi/accounts.dat}，UTF-8 文本，一行一个账号）：
 * <pre>
 * 账号名 TAB 迭代次数 TAB Base64(盐) TAB Base64(PBKDF2 哈希)
 * </pre>
 * 账号名按需求以明文保存；盐随机生成；密码只保存加盐哈希，绝不落盘明文。
 * 采用 PBKDF2WithHmacSHA256。
 */
public final class AccountStore {

    /** PBKDF2 迭代次数。 */
    public static final int ITERATIONS = 120_000;

    private static final int SALT_BYTES = 16;
    private static final int KEY_BITS = 256;
    private static final int MIN_PASSWORD_LENGTH = 4;
    private static final int MAX_USERNAME_LENGTH = 32;
    private static final String HASH_ALGORITHM = "PBKDF2WithHmacSHA256";

    private final Path file;
    private final SecureRandom random = new SecureRandom();

    public AccountStore(Path appDir) {
        this.file = appDir.resolve("accounts.dat");
    }

    /**
     * 注册新账号，成功后直接返回已登录会话（避免再算一次哈希）。
     */
    public synchronized UserSession register(String username, char[] password)
            throws AuthException, IOException {
        String name = validateUsername(username);
        validatePassword(password);

        Map<String, Account> accounts = readAccounts();
        if (accounts.containsKey(name)) {
            throw new AuthException("该账号已存在，请直接登录");
        }

        byte[] salt = new byte[SALT_BYTES];
        random.nextBytes(salt);
        byte[] hash = hashPassword(password, salt, ITERATIONS);
        accounts.put(name, new Account(name, ITERATIONS, salt, hash));
        writeAccounts(accounts);
        return new UserSession(name, false, hash);
    }

    /** 账号密码登录。 */
    public synchronized UserSession login(String username, char[] password)
            throws AuthException, IOException {
        String name = validateUsername(username);
        if (password == null || password.length == 0) {
            throw new AuthException("请输入密码");
        }

        Account account = readAccounts().get(name);
        if (account == null) {
            throw new AuthException("账号不存在，请先注册");
        }

        byte[] actual = hashPassword(password, account.salt(), account.iterations());
        if (!MessageDigest.isEqual(actual, account.hash())) {
            throw new AuthException("密码错误");
        }
        return new UserSession(name, false, actual);
    }

    // ------------------------------------------------------------------
    // 校验 / 文件读写
    // ------------------------------------------------------------------

    private static String validateUsername(String username) throws AuthException {
        String name = username == null ? "" : username.trim();
        if (name.isEmpty()) {
            throw new AuthException("请输入账号");
        }
        if (name.length() > MAX_USERNAME_LENGTH) {
            throw new AuthException("账号最多 " + MAX_USERNAME_LENGTH + " 个字符");
        }
        if (name.indexOf('\t') >= 0 || name.indexOf('\n') >= 0 || name.indexOf('\r') >= 0) {
            throw new AuthException("账号不能包含制表符或换行");
        }
        return name;
    }

    private static void validatePassword(char[] password) throws AuthException {
        if (password == null || password.length < MIN_PASSWORD_LENGTH) {
            throw new AuthException("密码至少 " + MIN_PASSWORD_LENGTH + " 位");
        }
    }

    private Map<String, Account> readAccounts() throws IOException {
        Map<String, Account> accounts = new LinkedHashMap<>();
        if (!Files.exists(file)) {
            return accounts;
        }

        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        for (String line : lines) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] parts = line.split("\t", -1);
            if (parts.length != 4) {
                continue; // 跳过损坏行
            }
            try {
                accounts.put(parts[0], new Account(
                        parts[0],
                        Integer.parseInt(parts[1]),
                        Base64.getDecoder().decode(parts[2]),
                        Base64.getDecoder().decode(parts[3])));
            } catch (IllegalArgumentException ignored) {
                // Base64/数字损坏，跳过该行
            }
        }
        return accounts;
    }

    private void writeAccounts(Map<String, Account> accounts) throws IOException {
        Path parent = file.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        StringBuilder content = new StringBuilder();
        content.append("# xiangqi accounts v1: username<TAB>iterations<TAB>salt<TAB>hash\n");
        for (Account account : accounts.values()) {
            content.append(account.username()).append('\t')
                    .append(account.iterations()).append('\t')
                    .append(Base64.getEncoder().encodeToString(account.salt())).append('\t')
                    .append(Base64.getEncoder().encodeToString(account.hash())).append('\n');
        }

        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(temp, content.toString(), StandardCharsets.UTF_8);
        try {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static byte[] hashPassword(char[] password, byte[] salt, int iterations)
            throws AuthException {
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, KEY_BITS);
        try {
            return SecretKeyFactory.getInstance(HASH_ALGORITHM)
                    .generateSecret(spec)
                    .getEncoded();
        } catch (GeneralSecurityException e) {
            throw new AuthException("密码哈希计算失败：" + e.getMessage());
        } finally {
            spec.clearPassword();
        }
    }

    private record Account(String username, int iterations, byte[] salt, byte[] hash) {
    }

    /** 登录 / 注册失败时抛出，message 可直接显示给用户。 */
    public static final class AuthException extends Exception {
        private static final long serialVersionUID = 1L;

        public AuthException(String message) {
            super(message);
        }
    }
}
