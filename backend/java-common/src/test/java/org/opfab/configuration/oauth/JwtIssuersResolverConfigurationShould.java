/* Copyright (c) 2018-2027, RTE (http://www.rte-france.com)
 * See AUTHORS.txt
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 * SPDX-License-Identifier: MPL-2.0
 * This file is part of the OperatorFabric project.
 */

package org.opfab.configuration.oauth;

import org.junit.jupiter.api.Test;
import org.opfab.configuration.oauth.jwt.JwtIssuersProperties;
import org.opfab.configuration.oauth.jwt.SpringResourceServerJwtProperties;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationManagerResolver;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for {@link JwtIssuersResolverConfiguration}, checking the issuer based routing
 * logic, without requiring a real reachable JWKS endpoint (JWT signature validation itself is
 * delegated to Spring Security and is out of scope here).
 */
class JwtIssuersResolverConfigurationShould {

    private static final String ISSUER_1 = "https://idp1.example.org/realms/dev";
    private static final String ISSUER_2 = "https://idp2.example.org/realms/prod";
    private static final String UNKNOWN_ISSUER = "https://untrusted.example.org";

    @Test
    void return_the_same_authentication_manager_whatever_the_request_with_a_single_provider() {
        JwtIssuersProperties properties = new JwtIssuersProperties();
        properties.setProviders(List.of(provider(ISSUER_1, "http://localhost:0/jwks")));

        AuthenticationManagerResolver<jakarta.servlet.http.HttpServletRequest> resolver = buildResolver(properties);

        BearerTokenAuthenticationToken tokenForIssuer1 = new BearerTokenAuthenticationToken(
                TestTokens.unsignedJwtWithIssuer(ISSUER_1));

        AuthenticationManager manager1 = resolver.resolve(null);
        AuthenticationManager manager2 = resolver.resolve(null);

        assertThat(manager1).isNotNull();
        assertThat(manager1).isSameAs(manager2);

        // The issuer is trusted, so authentication should not fail because of
        // "Invalid issuer" : it will only fail later, while trying to reach the
        // (non existent) JWKS endpoint of the resolved provider.
        assertThatThrownBy(() -> manager1.authenticate(tokenForIssuer1))
                .isNotInstanceOf(InvalidBearerTokenException.class);
    }

    @Test
    void reject_a_token_whose_issuer_is_not_configured_with_a_single_provider() {
        JwtIssuersProperties properties = new JwtIssuersProperties();
        properties.setProviders(List.of(provider(ISSUER_1, "http://localhost:0/jwks")));

        AuthenticationManagerResolver<jakarta.servlet.http.HttpServletRequest> resolver = buildResolver(properties);
        AuthenticationManager manager = resolver.resolve(null);

        BearerTokenAuthenticationToken token = new BearerTokenAuthenticationToken(
                TestTokens.unsignedJwtWithIssuer(UNKNOWN_ISSUER));

        assertThatThrownBy(() -> manager.authenticate(token))
                .isInstanceOf(InvalidBearerTokenException.class)
                .hasMessageContaining("Invalid issuer");
    }

    @Test
    void reject_a_token_whose_issuer_is_not_configured_with_several_providers() {
        JwtIssuersProperties properties = new JwtIssuersProperties();
        properties.setProviders(List.of(
                provider(ISSUER_1, "http://localhost:0/idp1/jwks"),
                provider(ISSUER_2, "http://localhost:0/idp2/jwks")));

        AuthenticationManagerResolver<jakarta.servlet.http.HttpServletRequest> resolver = buildResolver(properties);
        AuthenticationManager manager = resolver.resolve(null);

        BearerTokenAuthenticationToken token = new BearerTokenAuthenticationToken(
                TestTokens.unsignedJwtWithIssuer(UNKNOWN_ISSUER));

        assertThatThrownBy(() -> manager.authenticate(token))
                .isInstanceOf(InvalidBearerTokenException.class)
                .hasMessageContaining("Invalid issuer");
    }

    @Test
    void route_a_token_to_its_matching_provider_with_several_providers() {
        JwtIssuersProperties properties = new JwtIssuersProperties();
        properties.setProviders(List.of(
                provider(ISSUER_1, "http://localhost:0/idp1/jwks"),
                provider(ISSUER_2, "http://localhost:0/idp2/jwks")));

        AuthenticationManagerResolver<jakarta.servlet.http.HttpServletRequest> resolver = buildResolver(properties);
        AuthenticationManager manager = resolver.resolve(null);

        BearerTokenAuthenticationToken tokenForIssuer1 = new BearerTokenAuthenticationToken(
                TestTokens.unsignedJwtWithIssuer(ISSUER_1));

        // The issuer is trusted, so authentication should not fail because of
        // "Invalid issuer" : it will only fail later, while trying to reach the
        // (non existent) JWKS endpoint of the resolved provider.
        assertThatThrownBy(() -> manager.authenticate(tokenForIssuer1))
                .isNotInstanceOf(InvalidBearerTokenException.class);
    }

    private static JwtIssuersProperties.Provider provider(String issuer, String jwkSetUri) {
        JwtIssuersProperties.Provider provider = new JwtIssuersProperties.Provider();
        provider.setIssuer(issuer);
        provider.setJwkSetUri(jwkSetUri);
        return provider;
    }

    private static AuthenticationManagerResolver<jakarta.servlet.http.HttpServletRequest> buildResolver(
            JwtIssuersProperties properties) {
        JwtIssuersResolverConfiguration configuration = new JwtIssuersResolverConfiguration(properties,
                new SpringResourceServerJwtProperties(), jwt -> null);
        return configuration.jwtIssuersAuthenticationManagerResolver();
    }

}
