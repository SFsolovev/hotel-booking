package com.example.booking.security;

import org.springframework.security.oauth2.jwt.Jwt;

/** Данные текущего пользователя из JWT. */
public record CurrentUser(Long id, String username, boolean admin) {

    public static CurrentUser from(Jwt jwt) {
        Object uid = jwt.getClaims().get("uid");
        if (!(uid instanceof Number number)) {
            throw new org.springframework.security.access.AccessDeniedException("Токен не содержит uid");
        }
        return new CurrentUser(number.longValue(), jwt.getSubject(), "ADMIN".equals(jwt.getClaimAsString("role")));
    }
}