/* Copyright (c) 2026, RTE (http://www.rte-france.com)
 * See AUTHORS.txt
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 * SPDX-License-Identifier: MPL-2.0
 * This file is part of the OperatorFabric project.
 */
package org.opfab.cards.publication.services;

/**
 * Result of a card deletion permission check, so that the caller can report the actual
 * reason of a rejection instead of a generic publisher/representative login mismatch message.
 */
enum DeletionPermission {
    ALLOWED,
    READ_ONLY,
    NOT_ENTITY_MEMBER,
    NO_WRITE_PERIMETER,
    LOGIN_MISMATCH
}
