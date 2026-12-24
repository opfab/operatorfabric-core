/* Copyright (c) 2026, RTE (http://www.rte-france.com)
 * See AUTHORS.txt
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 * SPDX-License-Identifier: MPL-2.0
 * This file is part of the OperatorFabric project.
 */

import {jest} from '@jest/globals';
import IncomingEmailsServer from '../domain/server-side/incomingEmailsServer';

describe('Incoming emails server', function () {
    it('should fail with an explicit error when fetching a mailbox without IMAP configuration', async () => {
        const logger = {info: jest.fn(), error: jest.fn()};
        const server = new IncomingEmailsServer().setEmailServerConfiguration(undefined).setLogger(logger);

        await expect(server.fetchMailBox('user@test.com', 'pwd')).rejects.toThrow('IMAP server is not configured');
        expect(logger.error).toHaveBeenCalledWith(expect.stringContaining('IMAP server is not configured'));
    });
});
