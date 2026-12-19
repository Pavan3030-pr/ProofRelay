package com.proofrelay.identity;
import java.util.UUID;
import java.util.Locale;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class AccountProvisioner {
 private final JdbcTemplate jdbc;
 private final PasswordEncoder encoder;
 public AccountProvisioner(JdbcTemplate jdbc,PasswordEncoder encoder){this.jdbc=jdbc;this.encoder=encoder;}
 @Transactional
 public UUID createOrganization(String name,String email,String password){
 if(name==null||name.isBlank()||name.length()>160||email==null||email.length()>254||!email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")||password==null||password.length()<12||password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)throw new IllegalArgumentException("Invalid provisioning input");
 UUID org=UUID.randomUUID(),account=UUID.randomUUID();
 jdbc.update("insert into organization(id,name) values (?,?)",org,name.strip());
 jdbc.update("insert into account(id,email,password_hash) values (?,?,?)",account,email.strip().toLowerCase(Locale.ROOT),encoder.encode(password));
 jdbc.update("insert into membership(organization_id,account_id,role) values (?,?,'ADMIN')",org,account);
 return org;
 }
}