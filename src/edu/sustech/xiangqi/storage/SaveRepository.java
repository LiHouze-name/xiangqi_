package edu.sustech.xiangqi.storage;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.List;

/**
 * 存档仓库：每个账号一个目录，3 个槽位。
 * <p>
 * 存档文件（{@code ~/.xiangqi/saves/<账号目录>/slotN.sav}）：
 * <pre>
 * XIANGQI-SAVE 1
 * signature=<HMAC-SHA256 的十六进制>
 * payload=<Base64(UTF-8 存档正文)>
 * </pre>
 * HMAC 的密钥就是当前登录账号密码的 PBKDF2 哈希（{@link UserSession#signingKey()}），
 * 所以：
 * <ul>
 *   <li>存档被改动一个字节，验签就会失败；</li>
 *   <li>不知道密码的人无法伪造签名；</li>
 *   <li>游客没有 signingKey，不能存/读档。</li>
 * </ul>
 */
public final class SaveRepository {

    public static final int SLOT_COUNT = 3;

    private static final String MAGIC = "XIANGQI-SAVE 1";
    private static final String HMAC_ALGORITHM = "HmacSHA256";

    public enum Status {
        EMPTY,
        OK,
        INVALID_SIGNATURE,
        CORRUPT
    }

    /** 单个槽位的读取结果。 */
    public record SlotRead(Status status, SaveData data, String detail) {
        public boolean loadable() {
            return status == Status.OK;
        }
    }

    private final Path saveDir;

    public SaveRepository(Path appDir, String username) {
        this.saveDir = appDir.resolve("saves").resolve(accountFolder(username));
    }

    /** 读取并验签一个槽位，不会抛出（错误都放进 {@link SlotRead#status()}）。 */
    public SlotRead read(int slot, byte[] signingKey) {
        if (!validSlot(slot)) {
            return new SlotRead(Status.CORRUPT, null, "存档槽编号无效");
        }
        if (signingKey == null) {
            return new SlotRead(Status.CORRUPT, null, "当前会话没有签名密钥，无法读取账号存档");
        }

        Path file = fileFor(slot);
        if (!Files.exists(file)) {
            return new SlotRead(Status.EMPTY, null, "空存档");
        }

        List<String> lines;
        try {
            lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            return new SlotRead(Status.CORRUPT, null, "读取失败：" + e.getMessage());
        }

        if (lines.size() < 3 || !MAGIC.equals(lines.get(0).trim())) {
            return new SlotRead(Status.CORRUPT, null, "不是有效的象棋存档文件");
        }

        String signatureText = valueOf(lines.get(1), "signature=");
        String payloadText = valueOf(lines.get(2), "payload=");
        if (signatureText == null || payloadText == null) {
            return new SlotRead(Status.CORRUPT, null, "存档缺少签名或内容");
        }

        byte[] payload;
        byte[] actualSignature;
        try {
            payload = Base64.getDecoder().decode(payloadText);
            actualSignature = hexToBytes(signatureText);
        } catch (IllegalArgumentException e) {
            return new SlotRead(Status.CORRUPT, null, "存档编码损坏");
        }

        byte[] expectedSignature = hmac(payload, signingKey);
        if (!MessageDigest.isEqual(expectedSignature, actualSignature)) {
            return new SlotRead(Status.INVALID_SIGNATURE, null,
                    "签名校验失败，存档可能被改动");
        }

        SaveData data;
        try {
            data = SaveData.fromPayload(new String(payload, StandardCharsets.UTF_8));
        } catch (SaveFormatException e) {
            return new SlotRead(Status.CORRUPT, null, "存档格式错误：" + e.getMessage());
        }
        return new SlotRead(Status.OK, data, "签名有效");
    }

    /** 写入一个槽位并按当前账号的密码哈希生成 HMAC 签名。 */
    public void write(int slot, SaveData data, byte[] signingKey) throws IOException {
        if (!validSlot(slot)) {
            throw new IOException("存档槽编号无效");
        }
        if (signingKey == null) {
            throw new IOException("当前会话没有签名密钥（游客不能存档）");
        }

        byte[] payload = data.toPayload().getBytes(StandardCharsets.UTF_8);
        String signature = bytesToHex(hmac(payload, signingKey));
        String content = MAGIC + "\n"
                + "signature=" + signature + "\n"
                + "payload=" + Base64.getEncoder().encodeToString(payload) + "\n";

        Files.createDirectories(saveDir);
        Path file = fileFor(slot);
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(temp, content, StandardCharsets.UTF_8);
        try {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /** 删除槽位；没有文件时什么也不做。 */
    public void delete(int slot) throws IOException {
        if (!validSlot(slot)) {
            throw new IOException("存档槽编号无效");
        }
        Files.deleteIfExists(fileFor(slot));
    }

    public Path fileFor(int slot) {
        return saveDir.resolve("slot" + slot + ".sav");
    }

    private static boolean validSlot(int slot) {
        return slot >= 1 && slot <= SLOT_COUNT;
    }

    private static String valueOf(String line, String prefix) {
        return line.startsWith(prefix) ? line.substring(prefix.length()).trim() : null;
    }

    private static byte[] hmac(byte[] payload, byte[] key) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(key, HMAC_ALGORITHM));
            return mac.doFinal(payload);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HMAC 计算失败：" + e.getMessage(), e);
        }
    }

    /** 账号目录名用账号的 SHA-256 摘要，避免用户名里的特殊字符影响路径。 */
    private static String accountFolder(String username) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(username.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (int i = 0; i < 8; i++) {
                hex.append(String.format("%02x", digest[i]));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("JDK 缺少 SHA-256", e);
        }
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder hex = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) {
            hex.append(String.format("%02x", value));
        }
        return hex.toString();
    }

    private static byte[] hexToBytes(String hex) {
        if (hex.length() % 2 != 0) {
            throw new IllegalArgumentException("签名长度不是偶数");
        }
        byte[] bytes = new byte[hex.length() / 2];
        for (int i = 0; i < bytes.length; i++) {
            int high = Character.digit(hex.charAt(i * 2), 16);
            int low = Character.digit(hex.charAt(i * 2 + 1), 16);
            if (high < 0 || low < 0) {
                throw new IllegalArgumentException("签名包含非十六进制字符");
            }
            bytes[i] = (byte) ((high << 4) | low);
        }
        return bytes;
    }
}
