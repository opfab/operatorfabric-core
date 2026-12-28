/* Copyright (c) 2026, RTE (http://www.rte-france.com)
 * See AUTHORS.txt
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 * SPDX-License-Identifier: MPL-2.0
 * This file is part of the OperatorFabric project.
 */

import {GetVerificationKey} from 'express-jwt';
import jwksRsa from 'jwks-rsa';

/**
 * A trusted token issuer (IdP) : its `iss` claim value and the URL of its JWKS endpoint.
 */
export interface JwtIssuerProvider {
    issuer: string;
    'jwk-set-uri': string;
}

/**
 * Builds the `secret` option used by `express-jwt` to validate incoming JWT access tokens.
 *
 * Backward compatible single issuer mode (when no `providers` are configured) : the
 * signature is verified against the single JWKS endpoint configured by `jwkSetUri`, with no
 * validation of the token `iss` claim, exactly as before this multi issuer support was
 * introduced.
 *
 * Multi issuer mode (when `providers` is configured) : each token is routed to the JWKS
 * endpoint matching its `iss` claim. A token whose issuer is not part of the configured
 * list is rejected. Each provider keeps its own `jwks-rsa` cache/rate limiter.
 */
export function buildJwtVerificationKey(jwkSetUri: string | undefined, providers: JwtIssuerProvider[] | undefined): GetVerificationKey {
    if (!providers || providers.length === 0) {
        if (!jwkSetUri) {
            throw new Error('jwkSetUri must be defined when no providers are configured');
        }
        return jwksRsa.expressJwtSecret({
            cache: true,
            rateLimit: true,
            jwksRequestsPerMinute: 5,
            jwksUri: jwkSetUri
        }) as GetVerificationKey;
    }

    const secretByIssuer = new Map<string, GetVerificationKey>(
        providers.map((provider) => [
            provider.issuer,
            jwksRsa.expressJwtSecret({
                cache: true,
                rateLimit: true,
                jwksRequestsPerMinute: 5,
                jwksUri: provider['jwk-set-uri']
            }) as GetVerificationKey
        ])
    );

    return async (req, token) => {
        const payload = typeof token?.payload === 'string' ? undefined : token?.payload;
        const issuer = payload?.iss;
        const secretForIssuer = issuer ? secretByIssuer.get(issuer) : undefined;
        if (!secretForIssuer) {
            throw new Error(`Untrusted token issuer : ${issuer}`);
        }
        return secretForIssuer(req, token);
    };
}
