/* Copyright (c) 2026, RTE (http://www.rte-france.com)
 * See AUTHORS.txt
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 * SPDX-License-Identifier: MPL-2.0
 * This file is part of the OperatorFabric project.
 */

package org.opfab.externalapp.config.jwt;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationManagerResolver;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationProvider;
import org.springframework.security.oauth2.server.resource.authentication.JwtIssuerAuthenticationManagerResolver;

import java.util.HashMap;
import java.util.Map;

/**
 * Builds the {@link AuthenticationManagerResolver} used to validate incoming JWT access
 * tokens, routing each token to the right JWK set according to its issuer, based on the
 * configured trusted issuers (IdP) `providers` list.
 *
 * Minimal, self-contained counterpart of java-common's
 * {@code org.opfab.configuration.oauth.JwtIssuersResolverConfiguration}, used by this test
 * application which does not depend on java-common and does not need OpFab user resolution :
 * the default Spring Security JWT authentication converter is used.
 */
@Configuration
@Import(JwtIssuersProperties.class)
public class JwtIssuersResolverConfiguration {

    protected final JwtIssuersProperties jwtIssuersProperties;

    public JwtIssuersResolverConfiguration(JwtIssuersProperties jwtIssuersProperties) {
        this.jwtIssuersProperties = jwtIssuersProperties;
    }

    @Bean
    public AuthenticationManagerResolver<HttpServletRequest> jwtIssuersAuthenticationManagerResolver() {
        Map<String, AuthenticationManager> trustedIssuers = new HashMap<>();
        jwtIssuersProperties.getProviders().forEach(provider -> trustedIssuers.put(provider.getIssuer(),
                buildAuthenticationManager(provider.getJwkSetUri(), provider.getIssuer())));

        return new JwtIssuerAuthenticationManagerResolver(trustedIssuers::get);
    }

    private AuthenticationManager buildAuthenticationManager(String jwkSetUri, String issuer) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(issuer));
        JwtAuthenticationProvider provider = new JwtAuthenticationProvider(decoder);
        return new ProviderManager(provider);
    }

}
