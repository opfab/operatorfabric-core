/* Copyright (c) 2018-2026, RTE (http://www.rte-france.com)
 * See AUTHORS.txt
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 * SPDX-License-Identifier: MPL-2.0
 * This file is part of the OperatorFabric project.
 */

package org.opfab.configuration.oauth;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * Builds minimal JWT strings for tests that only need the token to be parseable (to read
 * its `iss` claim), without any valid cryptographic signature. This is enough to exercise
 * the issuer routing logic of {@link JwtIssuersResolverConfiguration}, which only reads the
 * `iss` claim before delegating the actual signature verification to Spring Security.
 */
final class TestTokens {

    private TestTokens() {
    }

    static String unsignedJwtWithIssuer(String issuer) {
        String header = "{\"alg\":\"RS256\",\"typ\":\"JWT\"}";
        String payload = "{\"iss\":\"" + issuer + "\",\"sub\":\"test-user\",\"exp\":9999999999}";
        return encode(header) + "." + encode(payload) + "." + encode("signature");
    }

    private static String encode(String value) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

}
