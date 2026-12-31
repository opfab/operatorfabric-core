/* Copyright (c) 2023-2026, RTE (http://www.rte-france.com)
 * See AUTHORS.txt
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 * SPDX-License-Identifier: MPL-2.0
 * This file is part of the OperatorFabric project.
 */

import {Process} from '@ofServices/processes/model/Processes';
import {Observable} from 'rxjs';
import {ServerResponse} from '../../../server/ServerResponse';

export abstract class AdminProcessesServer {
    abstract deleteById(id: string): Observable<ServerResponse<any>>;
    abstract deleteVersion(id: string, version: string): Observable<ServerResponse<any>>;
    abstract queryAllProcesses(allVersions?: boolean): Observable<ServerResponse<Process[]>>;
    abstract update(processData: Process): Observable<ServerResponse<Process>>;
    abstract uploadBundle(data: FormData): Observable<ServerResponse<Process>>;
    abstract downloadBundle(id: string, version: string): Observable<Blob>;
}
