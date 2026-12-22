package com.manacommunity.homeservices.security;

import com.manacommunity.common.exception.UnauthorizedActionException;
import com.manacommunity.common.user.model.AppUser;
import com.manacommunity.common.user.security.UserPrincipal;
import org.springframework.security.core.GrantedAuthority;

public final class HomeServicesTenantSupport {

    private HomeServicesTenantSupport() {}

    public static Long resolveCommunityId(UserPrincipal principal, AppUser resolvedUser, Long requestedCommunityId) {
        if (principal == null && resolvedUser == null) {
            throw new UnauthorizedActionException("Authentication required");
        }
        if (isSuperAdmin(principal, resolvedUser)) {
            if (requestedCommunityId != null) return requestedCommunityId;
        }
        Long actorCommunityId = (resolvedUser != null && resolvedUser.getCommunity() != null)
                ? resolvedUser.getCommunity().getId()
                : (principal != null ? principal.getCommunityId() : null);
        if (actorCommunityId == null) {
            throw new UnauthorizedActionException("Community context required");
        }
        if (requestedCommunityId != null && !actorCommunityId.equals(requestedCommunityId)) {
            throw new UnauthorizedActionException("Access denied: cross-community request rejected");
        }
        return actorCommunityId;
    }

    public static boolean isAdmin(UserPrincipal principal, AppUser user) {
        if (isSuperAdmin(principal, user)) return true;
        return hasRole(principal, user, "ADMIN")
                || hasRole(principal, user, "COMMUNITY_ADMIN")
                || hasRole(principal, user, "ESTATE_MANAGER");
    }

    public static boolean isSuperAdmin(UserPrincipal principal, AppUser user) {
        return hasRole(principal, user, "SUPER_ADMIN");
    }

    public static void verifySameCommunity(UserPrincipal principal, AppUser user, Long recordCommunityId, String entityName) {
        if (isSuperAdmin(principal, user)) {
            return;
        }
        Long actorCommunityId = resolveCommunityId(principal, user, null);
        if (!actorCommunityId.equals(recordCommunityId)) {
            throw new UnauthorizedActionException("Access denied: " + entityName + " belongs to another community");
        }
    }

    private static boolean hasRole(UserPrincipal principal, AppUser user, String role) {
        String prefixed = "ROLE_" + role;
        if (principal != null && principal.getAuthorities() != null) {
            for (GrantedAuthority ga : principal.getAuthorities()) {
                if (role.equalsIgnoreCase(ga.getAuthority()) || prefixed.equalsIgnoreCase(ga.getAuthority())) {
                    return true;
                }
            }
        }
        return user != null && user.getRole() != null && role.equalsIgnoreCase(user.getRole());
    }
}
