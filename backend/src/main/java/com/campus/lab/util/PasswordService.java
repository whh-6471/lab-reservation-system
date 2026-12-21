package com.campus.lab.util;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

/**
 * 密码加密与校验
 * 新密码一律用 BCrypt（自带随机盐）；历史上存量的 32 位 MD5 只用于校验兼容，登录成功后自动升级
 */
@Component
public class PasswordService {

    private static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder(10);

    private static final Pattern MD5_PATTERN = Pattern.compile("^[a-fA-F0-9]{32}$");

    /** 账号不存在时也跑一次哈希比对，避免通过响应时间判断账号是否存在 */
    private static final String DUMMY_HASH = ENCODER.encode("timing-attack-dummy");

    public String encode(String rawPassword) {
        return ENCODER.encode(rawPassword);
    }

    public boolean matches(String rawPassword, String stored) {
        if (rawPassword == null || stored == null) {
            return false;
        }
        if (isBcrypt(stored)) {
            return ENCODER.matches(rawPassword, stored);
        }
        return MD5_PATTERN.matcher(stored).matches()
                && PasswordUtil.md5(rawPassword).equalsIgnoreCase(stored);
    }

    /** 存量 MD5 需要在下次登录成功后升级为 BCrypt */
    public boolean needsUpgrade(String stored) {
        return stored != null && MD5_PATTERN.matcher(stored).matches();
    }

    public void burn(String rawPassword) {
        ENCODER.matches(rawPassword, DUMMY_HASH);
    }

    private boolean isBcrypt(String stored) {
        return stored.startsWith("$2a$") || stored.startsWith("$2b$") || stored.startsWith("$2y$");
    }
}
