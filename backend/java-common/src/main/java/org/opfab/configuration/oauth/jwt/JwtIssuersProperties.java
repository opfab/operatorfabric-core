/* Copyright (c) 2018-2026, RTE (http://www.rte-france.com)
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

import java.util.ArrayList;
import java.util.List;

/**
 * Properties describing the trusted token issuer(s) (IdP) used to validate JWT access tokens.
 *
 * Two modes are supported:
 * - single issuer mode (backward compatible, default) : only `jwk-set-uri` is set,
 * the token signature is checked against this single JWKS endpoint and the `iss`
 * claim of the token is not validated (this is the historical OperatorFabric behaviour).
 * - multi issuer mode : the `providers` list is set, each entry associates a trusted
 * issuer (`iss` claim value) with its own JWKS endpoint. Tokens are routed to the
 * decoder matching their `iss` claim, and this claim is strictly validated.
 */
@ConfigurationProperties("operatorfabric.security.oauth2.resourceserver.jwt")
@Component
public class JwtIssuersProperties {

    // backward compatible single issuer configuration
    private String jwkSetUri;

    // multi issuer configuration
    private List<Provider> providers = new ArrayList<>();

    public String getJwkSetUri() {
        return jwkSetUri;
    }

    public void setJwkSetUri(String jwkSetUri) {
        this.jwkSetUri = jwkSetUri;
    }

    public List<Provider> getProviders() {
        return providers;
    }

    public void setProviders(List<Provider> providers) {
        this.providers = providers;
    }

    public boolean isMultiIssuer() {
        return providers != null && !providers.isEmpty();
    }

    public static class Provider {
        private String issuer;
        private String jwkSetUri;

        public String getIssuer() {
            return issuer;
        }

        public void setIssuer(String issuer) {
            this.issuer = issuer;
        }

        public String getJwkSetUri() {
            return jwkSetUri;
        }

        public void setJwkSetUri(String jwkSetUri) {
            this.jwkSetUri = jwkSetUri;
        }
    }
}
