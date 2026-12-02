package com.fitsync.identity.domain;

/** Port: issues an access token for a user who proved their identity (a JWT adapter in production). */
public interface AccessTokenIssuer {

    AccessToken issue(User user);
}
