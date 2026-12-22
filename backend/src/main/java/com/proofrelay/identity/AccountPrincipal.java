package com.proofrelay.identity;

import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;

/** A non-secret credential generation travels with the authenticated session. */
public final class AccountPrincipal extends User {
    private final long credentialVersion;
    private final boolean passwordChangeRequired;
    AccountPrincipal(String email,String hash,boolean enabled,long version,boolean changeRequired){
        super(email,hash,enabled,true,true,true,AuthorityUtils.createAuthorityList("ROLE_USER"));
        this.credentialVersion=version;
        this.passwordChangeRequired=changeRequired;
    }
    long credentialVersion(){return credentialVersion;}
    public boolean passwordChangeRequired(){return passwordChangeRequired;}
}
