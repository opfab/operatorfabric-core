/* Copyright (c) 2018-2026, RTE (http://www.rte-france.com)
 * See AUTHORS.txt
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 * SPDX-License-Identifier: MPL-2.0
 * This file is part of the OperatorFabric project.
 */

package org.opfab.configuration.oauth;

import org.opfab.configuration.oauth.jwt.JwtIssuersProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.ReactiveAuthenticationManager;
import org.springframework.security.authentication.ReactiveAuthenticationManagerResolver;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtIssuerReactiveAuthenticationManagerResolver;
import org.springframework.security.oauth2.server.resource.authentication.JwtReactiveAuthenticationManager;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.Map;

/**
 * Reactive counterpart of {@link JwtIssuersResolverConfiguration}, used by the webflux
 * based cards-consultation service.
 *
 * See {@link JwtIssuersResolverConfiguration} for the rationale : backward compatible
 * single issuer mode when no `providers` are configured, and issuer based routing /
 * validation otherwise, while always delegating the JWT to OpFab user conversion to
 * {@link JwtReactiveConfiguration}'s `opfabReactiveJwtConverter` bean.
 */
@Configuration
@Import({ JwtReactiveConfiguration.class, JwtIssuersProperties.class })
public class JwtIssuersReactiveResolverConfiguration {

    protected final JwtIssuersProperties jwtIssuersProperties;
    protected final Converter<Jwt, Mono<AbstractAuthenticationToken>> opfabReactiveJwtConverter;

    public JwtIssuersReactiveResolverConfiguration(JwtIssuersProperties jwtIssuersProperties,
            Converter<Jwt, Mono<AbstractAuthenticationToken>> opfabReactiveJwtConverter) {
        this.jwtIssuersProperties = jwtIssuersProperties;
        this.opfabReactiveJwtConverter = opfabReactiveJwtConverter;
    }

    @Bean
    public ReactiveAuthenticationManagerResolver<ServerWebExchange> jwtIssuersReactiveAuthenticationManagerResolver() {
        if (!jwtIssuersProperties.isMultiIssuer()) {
            ReactiveAuthenticationManager singleIssuerManager = buildAuthenticationManager(
                    jwtIssuersProperties.getJwkSetUri(), null);
            return exchange -> Mono.just(singleIssuerManager);
        }

        Map<String, ReactiveAuthenticationManager> trustedIssuers = new HashMap<>();
        jwtIssuersProperties.getProviders().forEach(provider -> trustedIssuers.put(provider.getIssuer(),
                buildAuthenticationManager(provider.getJwkSetUri(), provider.getIssuer())));

        return new JwtIssuerReactiveAuthenticationManagerResolver(
                issuer -> Mono.justOrEmpty(trustedIssuers.get(issuer)));
    }

    private ReactiveAuthenticationManager buildAuthenticationManager(String jwkSetUri, String issuer) {
        NimbusReactiveJwtDecoder decoder = NimbusReactiveJwtDecoder.withJwkSetUri(jwkSetUri).build();
        if (issuer != null) {
            decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(issuer));
        }
        JwtReactiveAuthenticationManager manager = new JwtReactiveAuthenticationManager(
                (ReactiveJwtDecoder) decoder);
        manager.setJwtAuthenticationConverter(opfabReactiveJwtConverter);
        return manager;
    }

}
