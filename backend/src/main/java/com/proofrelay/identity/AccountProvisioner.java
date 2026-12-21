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
 public UUID bootstrapOrganization(String name,String email,String password){
  var existing=jdbc.query("select o.id,o.name,a.password_hash,a.enabled,m.role from account a join membership m on m.account_id=a.id join organization o on o.id=m.organization_id where a.email=?", (rs,n)->new Object[]{rs.getObject(1,UUID.class),rs.getString(2),rs.getString(3),rs.getBoolean(4),rs.getString(5)},email.strip().toLowerCase(Locale.ROOT));
  if(existing.isEmpty())return createOrganization(name,email,password);
  return existing.stream().filter(r->name.strip().equals(r[1])&&Boolean.TRUE.equals(r[3])&&"ADMIN".equals(r[4])&&encoder.matches(password,(String)r[2])).map(r->(UUID)r[0]).findFirst().orElseThrow(()->new IllegalStateException("Bootstrap account already exists with different configuration"));
 }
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