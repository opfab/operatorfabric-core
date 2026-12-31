/* Copyright (c) 2026, RTE (http://www.rte-france.com)
 * See AUTHORS.txt
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 * SPDX-License-Identifier: MPL-2.0
 * This file is part of the OperatorFabric project.
 */

import {TarGzBuilder} from './TarGzBuilder';

describe('TarGzBuilder', () => {
    const encoder = new TextEncoder();

    function readString(tar: Uint8Array, offset: number, length: number): string {
        return new TextDecoder().decode(tar.subarray(offset, offset + length)).replace(/\0.*$/, '');
    }

    it('GIVEN files WHEN building a tar THEN each file has a valid header followed by its padded content', () => {
        const tar = TarGzBuilder.buildTar([
            {path: 'config.json', content: encoder.encode('{"id":"test"}')},
            {path: 'template/template.handlebars', content: new Uint8Array(512)}
        ]);

        // header + 1 block of content, header + 1 block of content, 2 end blocks
        expect(tar.length).toBe(6 * 512);

        expect(readString(tar, 0, 100)).toBe('config.json');
        expect(parseInt(readString(tar, 124, 12), 8)).toBe(13);
        expect(readString(tar, 257, 5)).toBe('ustar');
        expect(readString(tar, 1024, 100)).toBe('template/template.handlebars');
        expect(parseInt(readString(tar, 1024 + 124, 12), 8)).toBe(512);
        expect(readString(tar, 512, 13)).toBe('{"id":"test"}');

        const header = tar.slice(0, 512);
        const expectedChecksum = parseInt(readString(header, 148, 6), 8);
        header.fill(32, 148, 156);
        expect(header.reduce((sum, byte) => sum + byte, 0)).toBe(expectedChecksum);

        expect(tar.subarray(4 * 512).every((byte) => byte === 0)).toBeTrue();
    });

    it('GIVEN a path longer than 100 characters WHEN building a tar THEN the path is split between prefix and name', () => {
        const directory = 'a'.repeat(60);
        const fileName = 'b'.repeat(60) + '.json';
        const tar = TarGzBuilder.buildTar([{path: `${directory}/${fileName}`, content: encoder.encode('x')}]);

        expect(readString(tar, 0, 100)).toBe(fileName);
        expect(readString(tar, 345, 155)).toBe(directory);
    });

    it('GIVEN a path that cannot be split WHEN building a tar THEN an error is thrown', () => {
        expect(() => TarGzBuilder.buildTar([{path: 'c'.repeat(101), content: new Uint8Array(0)}])).toThrowError(
            /Path too long/
        );
    });

    it('GIVEN a folder WHEN checking for a file at its root THEN only a file directly in the folder is found', () => {
        const fileWithPath = (name: string, path: string) => {
            const file = new File(['x'], name);
            Object.defineProperty(file, 'webkitRelativePath', {value: path});
            return file;
        };

        expect(
            TarGzBuilder.hasFileAtRoot([fileWithPath('config.json', 'bundle/config.json')], 'config.json')
        ).toBeTrue();
        expect(
            TarGzBuilder.hasFileAtRoot([fileWithPath('config.json', 'bundle/sub/config.json')], 'config.json')
        ).toBeFalse();
    });

    it('GIVEN a folder WHEN creating the archive THEN it is a gzip tar without the folder name in the paths', async () => {
        const file = new File(['{}'], 'config.json');
        Object.defineProperty(file, 'webkitRelativePath', {value: 'myBundle/config.json'});

        const archive = await TarGzBuilder.createTarGzFromFolder([file], 'myBundle.tar.gz');

        expect(archive.name).toBe('myBundle.tar.gz');
        const tarStream = archive.stream().pipeThrough(new DecompressionStream('gzip'));
        const tar = new Uint8Array(await new Response(tarStream).arrayBuffer());
        expect(readString(tar, 0, 100)).toBe('config.json');
    });
});
