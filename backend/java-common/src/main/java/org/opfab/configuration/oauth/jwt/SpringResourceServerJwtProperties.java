/* Copyright (c) 2018-2027, RTE (http://www.rte-france.com)
 * See AUTHORS.txt
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 * SPDX-License-Identifier: MPL-2.0
 * This file is part of the OperatorFabric project.
 */

package org.opfab.configuration.oauth.jwt;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Mirrors the standard Spring Boot `spring.security.oauth2.resourceserver.jwt.jws-algorithms`
 * and `.audiences` properties.
 *
 * Spring Boot's auto-configured resource server normally applies these two restrictions when
 * building its {@code JwtDecoder}. Since {@code JwtIssuersResolverConfiguration} (and its
 * reactive/users counterparts) build their own decoder per trusted issuer instead of relying
 * on this auto-configuration, these properties are read and re-applied manually so deployments
 * configuring them keep working exactly as before.
 */
@ConfigurationProperties("spring.security.oauth2.resourceserver.jwt")
@Component
public class SpringResourceServerJwtProperties {

    private Set<String> jwsAlgorithms = new LinkedHashSet<>(Set.of("RS256"));
    private List<String> audiences = List.of();

    public Set<String> getJwsAlgorithms() {
        return jwsAlgorithms;
    }

    public void setJwsAlgorithms(Set<String> jwsAlgorithms) {
        this.jwsAlgorithms = jwsAlgorithms;
    }

    public List<String> getAudiences() {
        return audiences;
    }

    public void setAudiences(List<String> audiences) {
        this.audiences = audiences;
    }
}
