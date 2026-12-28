/* Copyright (c) 2018-2027, RTE (http://www.rte-france.com)
 * See AUTHORS.txt
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 * SPDX-License-Identifier: MPL-2.0
 * This file is part of the OperatorFabric project.
 */

package org.opfab.configuration.oauth.jwt;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for {@link JwtDecoderFactory}, checking that the standard Spring Boot
 * `jws-algorithms` and `audiences` restrictions are correctly applied on top of the issuer
 * validation, since the decoder is now built manually instead of through Spring Boot's
 * auto-configuration.
 */
class JwtDecoderFactoryShould {

    private static final String ISSUER = "https://idp.example.org/realms/dev";

    @Test
    void reject_a_token_whose_audience_does_not_match_the_configured_audiences() {
        SpringResourceServerJwtProperties properties = new SpringResourceServerJwtProperties();
        properties.setAudiences(List.of("opfab-api"));

        OAuth2TokenValidator<Jwt> validator = JwtDecoderFactory.buildValidator(ISSUER, properties);

        Jwt jwtWithWrongAudience = validJwt(List.of("other-api"));

        assertThat(validator.validate(jwtWithWrongAudience).hasErrors()).isTrue();
    }

    @Test
    void accept_a_token_whose_audience_matches_one_of_the_configured_audiences() {
        SpringResourceServerJwtProperties properties = new SpringResourceServerJwtProperties();
        properties.setAudiences(List.of("opfab-api", "other-api"));

        OAuth2TokenValidator<Jwt> validator = JwtDecoderFactory.buildValidator(ISSUER, properties);

        Jwt jwtWithMatchingAudience = validJwt(List.of("other-api"));

        assertThat(validator.validate(jwtWithMatchingAudience).hasErrors()).isFalse();
    }

    @Test
    void not_check_audience_when_none_is_configured() {
        SpringResourceServerJwtProperties properties = new SpringResourceServerJwtProperties();

        OAuth2TokenValidator<Jwt> validator = JwtDecoderFactory.buildValidator(ISSUER, properties);

        Jwt jwtWithAnyAudience = validJwt(List.of("whatever-api"));

        assertThat(validator.validate(jwtWithAnyAudience).hasErrors()).isFalse();
    }

    @Test
    void still_validate_the_issuer_in_addition_to_the_audience() {
        SpringResourceServerJwtProperties properties = new SpringResourceServerJwtProperties();
        properties.setAudiences(List.of("opfab-api"));

        OAuth2TokenValidator<Jwt> validator = JwtDecoderFactory.buildValidator(ISSUER, properties);

        Jwt jwtWithWrongIssuer = Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .issuer("https://untrusted.example.org")
                .audience(List.of("opfab-api"))
                .subject("test-user")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();

        assertThat(validator.validate(jwtWithWrongIssuer).hasErrors()).isTrue();
    }

    private static Jwt validJwt(List<String> audience) {
        return Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .issuer(ISSUER)
                .audience(audience)
                .subject("test-user")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();
    }

    @Test
    void default_to_rs256_when_no_algorithm_is_configured() {
        SpringResourceServerJwtProperties properties = new SpringResourceServerJwtProperties();
        assertThat(properties.getJwsAlgorithms()).isEqualTo(Set.of("RS256"));
    }

}
