/* Copyright (c) 2018-2027, RTE (http://www.rte-france.com)
 * See AUTHORS.txt
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 * SPDX-License-Identifier: MPL-2.0
 * This file is part of the OperatorFabric project.
 */

package org.opfab.configuration.oauth;

import jakarta.servlet.http.HttpServletRequest;
import org.opfab.configuration.oauth.jwt.JwtDecoderFactory;
import org.opfab.configuration.oauth.jwt.JwtIssuersProperties;
import org.opfab.configuration.oauth.jwt.SpringResourceServerJwtProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationManagerResolver;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.oauth2.jwt.Jwt;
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
 * A {@link JwtIssuerAuthenticationManagerResolver} is used : it extracts the `iss` claim from
 * the incoming token, rejects any issuer that is not part of the trusted list, and resolves
 * the request to the {@link AuthenticationManager} matching this issuer. This applies even
 * when a single provider is configured.
 *
 * Each provider's decoder also honours the standard Spring Boot
 * `spring.security.oauth2.resourceserver.jwt.jws-algorithms` and `.audiences` restrictions
 * (see {@link JwtDecoderFactory}), in addition to the issuer validation.
 *
 * In all cases, converting the validated JWT to an OperatorFabric authentication token
 * (looking up the user and its permissions) is delegated to {@link JwtConfiguration}'s
 * `opfabJwtConverter` bean, so all services keep exactly the same user resolution logic
 * regardless of the issuer that emitted the token.
 */
@Configuration
@Import({ JwtConfiguration.class, JwtIssuersProperties.class, SpringResourceServerJwtProperties.class })
public class JwtIssuersResolverConfiguration {

    protected final JwtIssuersProperties jwtIssuersProperties;
    protected final SpringResourceServerJwtProperties springResourceServerJwtProperties;
    protected final Converter<Jwt, AbstractAuthenticationToken> opfabJwtConverter;

    public JwtIssuersResolverConfiguration(JwtIssuersProperties jwtIssuersProperties,
            SpringResourceServerJwtProperties springResourceServerJwtProperties,
            Converter<Jwt, AbstractAuthenticationToken> opfabJwtConverter) {
        this.jwtIssuersProperties = jwtIssuersProperties;
        this.springResourceServerJwtProperties = springResourceServerJwtProperties;
        this.opfabJwtConverter = opfabJwtConverter;
    }

    @Bean
    public AuthenticationManagerResolver<HttpServletRequest> jwtIssuersAuthenticationManagerResolver() {
        Map<String, AuthenticationManager> trustedIssuers = new HashMap<>();
        jwtIssuersProperties.getProviders().forEach(provider -> trustedIssuers.put(provider.getIssuer(),
                buildAuthenticationManager(provider.getJwkSetUri(), provider.getIssuer())));

        return new JwtIssuerAuthenticationManagerResolver(trustedIssuers::get);
    }

    private AuthenticationManager buildAuthenticationManager(String jwkSetUri, String issuer) {
        NimbusJwtDecoder decoder = JwtDecoderFactory.buildServletDecoder(jwkSetUri, issuer,
                springResourceServerJwtProperties);
        JwtAuthenticationProvider provider = new JwtAuthenticationProvider(decoder);
        provider.setJwtAuthenticationConverter(opfabJwtConverter);
        return new ProviderManager(provider);
    }

}
