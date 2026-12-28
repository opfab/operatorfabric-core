/* Copyright (c) 2026, RTE (http://www.rte-france.com)
 * See AUTHORS.txt
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 * SPDX-License-Identifier: MPL-2.0
 * This file is part of the OperatorFabric project.
 */

const {spawn} = require('child_process');

// Must stay below Cypress taskTimeout (60s by default)
const DEFAULT_TIMEOUT_MS = 50000;

// Replacement for cy.exec(), removed in Cypress 16
const createExec = (projectRoot) => {
    return ({command, failOnNonZeroExit = true, timeout = DEFAULT_TIMEOUT_MS}) => {
        return new Promise((resolve, reject) => {
            // detached: own process group, so that the whole tree can be killed on timeout
            const child = spawn(command, {shell: true, cwd: projectRoot, detached: true});
            let stdout = '';
            let stderr = '';
            let timedOut = false;
            const timer = setTimeout(() => {
                timedOut = true;
                try {
                    process.kill(-child.pid, 'SIGKILL');
                } catch (e) {
                    child.kill('SIGKILL');
                }
            }, timeout);
            child.stdout.on('data', (data) => (stdout += data));
            child.stderr.on('data', (data) => (stderr += data));
            child.on('error', (error) => {
                clearTimeout(timer);
                reject(error);
            });
            child.on('close', (code) => {
                clearTimeout(timer);
                if (timedOut) {
                    reject(
                        new Error(
                            `Command timed out after ${timeout}ms: ${command}\nstdout: ${stdout}\nstderr: ${stderr}`
                        )
                    );
                    return;
                }
                const exitCode = code ?? 1;
                if (failOnNonZeroExit && exitCode !== 0) {
                    reject(
                        new Error(
                            `Command failed with exit code ${exitCode}: ${command}\nstdout: ${stdout}\nstderr: ${stderr}`
                        )
                    );
                } else {
                    resolve({code: exitCode, stdout, stderr});
                }
            });
        });
    };
};

module.exports = {createExec};
