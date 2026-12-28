/* Copyright (c) 2026-2027, RTE (http://www.rte-france.com)
 * See AUTHORS.txt
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 * SPDX-License-Identifier: MPL-2.0
 * This file is part of the OperatorFabric project.
 */

import {GetVerificationKey, UnauthorizedError} from 'express-jwt';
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
 * Each token is routed to the JWKS endpoint matching its `iss` claim. A token whose issuer is
 * not part of the configured list is rejected. Each provider keeps its own `jwks-rsa`
 * cache/rate limiter. This applies even when a single provider is configured.
 */
export function buildJwtVerificationKey(providers: JwtIssuerProvider[] | undefined): GetVerificationKey {
    if (!providers || providers.length === 0) {
        throw new Error(
            'At least one provider must be configured in operatorfabric.security.oauth2.resourceserver.jwt.providers'
        );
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
            throw new UnauthorizedError('invalid_token', {message: `Untrusted token issuer : ${issuer}`});
        }
        return secretForIssuer(req, token);
    };
}
