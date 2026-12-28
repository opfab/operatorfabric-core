/* Copyright (c) 2018-2026, RTE (http://www.rte-france.com)
 * See AUTHORS.txt
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 * SPDX-License-Identifier: MPL-2.0
 * This file is part of the OperatorFabric project.
 */

package org.opfab.users.configuration.jwt;

import jakarta.servlet.http.HttpServletRequest;
import org.opfab.configuration.oauth.jwt.JwtIssuersProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationManagerResolver;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationProvider;
import org.springframework.security.oauth2.server.resource.authentication.JwtIssuerAuthenticationManagerResolver;

import java.util.HashMap;
import java.util.Map;

/**
 * Users service specific counterpart of
 * {@code org.opfab.configuration.oauth.JwtIssuersResolverConfiguration} from java-common.
 *
 * The users service does not reuse java-common's {@code JwtConfiguration} (it has its own
 * {@link JwtTokenConfiguration}, based on direct Mongo repositories access instead of
 * {@code UserServiceCache}), so the resolver is duplicated here following the same
 * principle, while reusing {@link JwtIssuersProperties} from java-common, exactly as
 * {@link JwtTokenConfiguration} already reuses java-common's
 * {@code org.opfab.configuration.oauth.jwt.JwtProperties}.
 */
@Configuration
@Import({ JwtTokenConfiguration.class, JwtIssuersProperties.class })
public class JwtIssuersResolverConfiguration {

    protected final JwtIssuersProperties jwtIssuersProperties;
    protected final Converter<Jwt, AbstractAuthenticationToken> opfabJwtConverter;

    public JwtIssuersResolverConfiguration(JwtIssuersProperties jwtIssuersProperties,
            Converter<Jwt, AbstractAuthenticationToken> opfabJwtConverter) {
        this.jwtIssuersProperties = jwtIssuersProperties;
        this.opfabJwtConverter = opfabJwtConverter;
    }

    @Bean
    public AuthenticationManagerResolver<HttpServletRequest> jwtIssuersAuthenticationManagerResolver() {
        if (!jwtIssuersProperties.isMultiIssuer()) {
            AuthenticationManager singleIssuerManager = buildAuthenticationManager(
                    jwtIssuersProperties.getJwkSetUri(), null);
            return request -> singleIssuerManager;
        }

        Map<String, AuthenticationManager> trustedIssuers = new HashMap<>();
        jwtIssuersProperties.getProviders().forEach(provider -> trustedIssuers.put(provider.getIssuer(),
                buildAuthenticationManager(provider.getJwkSetUri(), provider.getIssuer())));

        return new JwtIssuerAuthenticationManagerResolver(trustedIssuers::get);
    }

    private AuthenticationManager buildAuthenticationManager(String jwkSetUri, String issuer) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
        if (issuer != null) {
            decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(issuer));
        }
        JwtAuthenticationProvider provider = new JwtAuthenticationProvider(decoder);
        provider.setJwtAuthenticationConverter(opfabJwtConverter);
        return new ProviderManager(provider);
    }

}
