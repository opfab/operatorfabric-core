/* Copyright (c) 2018-2027, RTE (http://www.rte-france.com)
 * See AUTHORS.txt
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 * SPDX-License-Identifier: MPL-2.0
 * This file is part of the OperatorFabric project.
 */

package org.opfab.configuration.oauth.jwt;

import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;

import java.util.List;

/**
 * Builds the per-provider JWT decoders used by the multi-issuer resolvers, applying the
 * standard Spring Boot `spring.security.oauth2.resourceserver.jwt.jws-algorithms` and
 * `.audiences` restrictions (see {@link SpringResourceServerJwtProperties}) in addition to the
 * issuer validation, so deployments relying on these standard properties keep working exactly
 * as before.
 */
public final class JwtDecoderFactory {

    private JwtDecoderFactory() {
    }

    public static NimbusJwtDecoder buildServletDecoder(String jwkSetUri, String issuer,
            SpringResourceServerJwtProperties springJwtProperties) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri)
                .jwsAlgorithms(algorithms -> {
                    algorithms.clear();
                    springJwtProperties.getJwsAlgorithms().forEach(alg -> algorithms.add(SignatureAlgorithm.from(alg)));
                })
                .build();
        decoder.setJwtValidator(buildValidator(issuer, springJwtProperties));
        return decoder;
    }

    public static NimbusReactiveJwtDecoder buildReactiveDecoder(String jwkSetUri, String issuer,
            SpringResourceServerJwtProperties springJwtProperties) {
        NimbusReactiveJwtDecoder decoder = NimbusReactiveJwtDecoder.withJwkSetUri(jwkSetUri)
                .jwsAlgorithms(algorithms -> {
                    algorithms.clear();
                    springJwtProperties.getJwsAlgorithms().forEach(alg -> algorithms.add(SignatureAlgorithm.from(alg)));
                })
                .build();
        decoder.setJwtValidator(buildValidator(issuer, springJwtProperties));
        return decoder;
    }

    public static OAuth2TokenValidator<Jwt> buildValidator(String issuer,
            SpringResourceServerJwtProperties springJwtProperties) {
        OAuth2TokenValidator<Jwt> issuerValidator = JwtValidators.createDefaultWithIssuer(issuer);
        List<String> audiences = springJwtProperties.getAudiences();
        if (audiences == null || audiences.isEmpty()) {
            return issuerValidator;
        }
        OAuth2TokenValidator<Jwt> audienceValidator = new JwtClaimValidator<List<String>>(JwtClaimNames.AUD,
                aud -> aud != null && aud.stream().anyMatch(audiences::contains));
        return new DelegatingOAuth2TokenValidator<>(issuerValidator, audienceValidator);
    }

}
