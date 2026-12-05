package com.ish.common.security.util;

import lombok.Value;

import java.security.Principal;

/**
 * Authenticated principal stored in Spring SecurityContext carrying immutable userUuid and username.
 */
@Value
public class IshUserPrincipal implements Principal {
    String userUuid;
    String username;
    String email;

    @Override
    public String getName() {
        return username;
    }
}
