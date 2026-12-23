package com.proofrelay.identity;

import java.util.Locale;
import java.util.UUID;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Public registration provisions a new, isolated tenant; never joins an existing one. */
@Service
public class SignupService {
    private final JdbcTemplate jdbc;
    private final AccountProvisioner provisioner;
    private final int maxWorkspaces;

    public SignupService(JdbcTemplate jdbc, AccountProvisioner provisioner,
                         @Value("${proofrelay.signup.max-workspaces:30}") int maxWorkspaces) {
        this.jdbc = jdbc;
        this.provisioner = provisioner;
        this.maxWorkspaces = Math.max(0, maxWorkspaces);
    }

    public static final class CapacityReached extends RuntimeException {}

    @Transactional
    public UUID register(String organization, String email, String password, String confirmation) {
        if (organization == null || organization.isBlank() || organization.strip().length() > 160
                || organization.codePoints().anyMatch(Character::isISOControl)
                || email == null || email.strip().length() > 254
                || !email.strip().matches("[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Za-z0-9-]+(?:\\.[A-Za-z0-9-]+)+")
                || password == null || password.length() < 12
                || password.getBytes(StandardCharsets.UTF_8).length > 72
                || !password.equals(confirmation)) {
            throw new IllegalArgumentException("Use a workspace name, valid email and matching passwords of at least 12 characters and at most 72 UTF-8 bytes.");
        }
        // Lock/count and account, membership, tenant inserts are one transaction. A failed
        // duplicate or any other failed insert rolls back all of them, including the count.
        Integer count = jdbc.queryForObject("select registrations from public_signup_budget where id=1 for update", Integer.class);
        if (count == null || count >= maxWorkspaces) throw new CapacityReached();
        UUID id = provisioner.createOrganization(organization.strip(), email.strip().toLowerCase(Locale.ROOT), password);
        jdbc.update("update public_signup_budget set registrations=registrations+1 where id=1");
        return id;
    }
}
