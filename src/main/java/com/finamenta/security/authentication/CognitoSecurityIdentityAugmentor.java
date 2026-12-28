package com.finamenta.security.authentication;

import io.smallrye.mutiny.Uni;
import io.quarkus.security.identity.AuthenticationRequestContext;
import io.quarkus.security.identity.SecurityIdentity;
import io.quarkus.security.identity.SecurityIdentityAugmentor;
import io.quarkus.security.runtime.QuarkusSecurityIdentity;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.jwt.JsonWebToken;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/**
 * Adds Amazon Cognito groups to the roles used by Quarkus authorization.
 * <p>
 * Cognito places user-pool groups in the provider-specific {@code cognito:groups}
 * claim. The OIDC role mapping is configured as a first line of defense; this
 * augmentor keeps the mapping explicit for programmatic and annotation-based
 * authorization.
 */
@ApplicationScoped
public class CognitoSecurityIdentityAugmentor implements SecurityIdentityAugmentor {

    private static final String GROUPS_CLAIM = "cognito:groups";

    @Override
    public Uni<SecurityIdentity> augment(
            SecurityIdentity identity,
            AuthenticationRequestContext context) {
        if (identity.isAnonymous() || !(identity.getPrincipal() instanceof JsonWebToken token)) {
            return Uni.createFrom().item(identity);
        }

        Set<String> roles = new HashSet<>(identity.getRoles());
        addClaimValues(roles, token.getClaim(GROUPS_CLAIM));

        return Uni.createFrom().item(QuarkusSecurityIdentity.builder(identity)
                .addRoles(roles)
                .build());
    }

    private static void addClaimValues(Set<String> roles, Object claim) {
        if (claim instanceof Collection<?> values) {
            values.stream()
                    .filter(String.class::isInstance)
                    .map(String.class::cast)
                    .forEach(roles::add);
        } else if (claim instanceof String value && !value.isBlank()) {
            roles.add(value);
        }
    }
}
