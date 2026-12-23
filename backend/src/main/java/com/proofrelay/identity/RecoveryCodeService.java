package com.proofrelay.identity;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Offline account recovery: high-entropy secrets are displayed once, never persisted in plaintext. */
@Service
public class RecoveryCodeService {
    public record Status(boolean configured, OffsetDateTime createdAt) {}
    public record Issued(String code, Status status) {}
    private record Account(String passwordHash, String digest) {}
    private final JdbcTemplate jdbc;
    private final PasswordEncoder encoder;
    private final SecureRandom random = new SecureRandom();
    public RecoveryCodeService(JdbcTemplate jdbc, PasswordEncoder encoder) {
        this.jdbc = jdbc;
        this.encoder = encoder;
    }
    public Status status(String email) {
        return jdbc.query("select recovery_code_created_at from account where email=? and enabled and not password_change_required",
            (rs,n) -> new Status(rs.getObject(1) != null, rs.getObject(1, OffsetDateTime.class)), email)
            .stream().findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
    @Transactional
    public Issued issue(String email, String password) {
        if (!validCurrentPassword(password)) throw incorrectPassword();
        var rows = jdbc.query("select password_hash from account where email=? and enabled and not password_change_required for update",
            (rs,n) -> rs.getString(1), email);
        if (rows.size() != 1 || !encoder.matches(password, rows.getFirst())) throw incorrectPassword();
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String code = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        jdbc.update("update account set recovery_code_hash=?,recovery_code_created_at=now() where email=?", hash(code),email);
        return new Issued(code,status(email));
    }
    @Transactional
    public void recover(String email, String code, String password, String confirmation) {
        if (password == null || password.length() < 12 || !validCurrentPassword(password) || !password.equals(confirmation))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"New passwords must match and contain at least 12 characters and at most 72 UTF-8 bytes.");
        if (email == null || email.length() > 254 || code == null || !code.strip().matches("[A-Za-z0-9_-]{43}"))
            throw invalidRecovery();
        String normalizedEmail = email.strip().toLowerCase(Locale.ROOT);
        String suppliedDigest = hash(code.strip());
        var rows = jdbc.query("select password_hash,recovery_code_hash from account where email=? and enabled and not password_change_required for update",
            (rs,n) -> new Account(rs.getString(1),rs.getString(2)),normalizedEmail);
        Account account = rows.isEmpty() ? null : rows.getFirst();
        String storedDigest = account == null || account.digest() == null ? "0".repeat(64) : account.digest();
        boolean matches = MessageDigest.isEqual(storedDigest.getBytes(StandardCharsets.US_ASCII),suppliedDigest.getBytes(StandardCharsets.US_ASCII));
        if (!matches || account == null || account.digest() == null) throw invalidRecovery();
        if (encoder.matches(password,account.passwordHash()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Choose a password different from your previous password.");
        jdbc.update("update account set password_hash=?,credential_version=credential_version+1,recovery_code_hash=null,recovery_code_created_at=null where email=?",
            encoder.encode(password),normalizedEmail);
    }
    private static boolean validCurrentPassword(String password) {
        return password != null && !password.isEmpty() && password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
    private static ResponseStatusException incorrectPassword() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST,"The current password is incorrect.");
    }
    private static ResponseStatusException invalidRecovery() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST,"The email or recovery code is incorrect, expired, or already used.");
    }
    private static String hash(String value) {
        try {return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.US_ASCII)));}
        catch (NoSuchAlgorithmException e) {throw new IllegalStateException("SHA-256 unavailable",e);}
    }
}
