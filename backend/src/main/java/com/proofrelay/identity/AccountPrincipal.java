package com.proofrelay.identity;

import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;

/** A non-secret credential generation travels with the authenticated session. */
final class AccountPrincipal extends User {
    private final long credentialVersion;
    AccountPrincipal(String email,String hash,boolean enabled,long version){
        super(email,hash,enabled,true,true,true,AuthorityUtils.createAuthorityList("ROLE_USER"));
        this.credentialVersion=version;
    }
    long credentialVersion(){return credentialVersion;}
}
