package com.proofrelay.identity;

import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CredentialService {
    private final JdbcTemplate jdbc;
    private final PasswordEncoder encoder;
    public CredentialService(JdbcTemplate jdbc,PasswordEncoder encoder){this.jdbc=jdbc;this.encoder=encoder;}

    @Transactional
    public void changePassword(String email,String current,String replacement){
        if(current==null || current.isEmpty() || current.getBytes(StandardCharsets.UTF_8).length>72
            || replacement==null || replacement.length()<12 || replacement.getBytes(StandardCharsets.UTF_8).length>72)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Use a new password of at least 12 characters and at most 72 UTF-8 bytes.");
        var rows=jdbc.query("select password_hash from account where email=? and enabled and (not password_change_required or temporary_password_expires_at>now()) for update",
            (rs,n)->rs.getString(1),email);
        if(rows.size()!=1 || !encoder.matches(current,rows.getFirst()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"The current password is incorrect.");
        if(encoder.matches(replacement,rows.getFirst()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Choose a password different from your current password.");
        jdbc.update("update account set password_hash=?,credential_version=credential_version+1,password_change_required=false,temporary_password_expires_at=null,recovery_code_hash=null,recovery_code_created_at=null where email=?",
            encoder.encode(replacement),email);
    }
}
