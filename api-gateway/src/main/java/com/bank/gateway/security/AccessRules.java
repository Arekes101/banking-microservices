package com.bank.gateway.security;

import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Decides which requests are public and which need an admin. Everything else needs any valid token. */
@Component
public class AccessRules {

    private static final Set<String> FULL_LISTS =
            Set.of("/api/v1/customers", "/api/v1/accounts", "/api/v1/transactions");

    public boolean isPublic(String path) {
        return path.startsWith("/api/v1/auth/");
    }

    public boolean needsAdmin(HttpMethod method, String path) {
        String trimmed = path.replaceAll("/+$", "");
        return HttpMethod.DELETE.equals(method)
                || HttpMethod.GET.equals(method) && FULL_LISTS.contains(trimmed);
    }
}
