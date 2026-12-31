/* Copyright (c) 2026, RTE (http://www.rte-france.com)
 * See AUTHORS.txt
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 * SPDX-License-Identifier: MPL-2.0
 * This file is part of the OperatorFabric project.
 */

export interface TarEntry {
    path: string;
    content: Uint8Array;
}

const BLOCK_SIZE = 512;
const MAX_NAME_LENGTH = 100;
const MAX_PREFIX_LENGTH = 155;

export class TarGzBuilder {
    /**
     * Builds a tar.gz archive from the files of a folder selected with an input `webkitdirectory`.
     * The name of the selected folder is removed from the paths so the content of the folder is at the root of the archive.
     */
    public static async createTarGzFromFolder(files: File[], archiveName: string): Promise<File> {
        const entries: TarEntry[] = [];
        for (const file of files) {
            const relativePath = (file as any).webkitRelativePath || file.name;
            const path = relativePath.split('/').slice(1).join('/');
            entries.push({path, content: new Uint8Array(await file.arrayBuffer())});
        }
        const tar = TarGzBuilder.buildTar(entries);
        const gzipStream = new Blob([tar as BlobPart]).stream().pipeThrough(new CompressionStream('gzip'));
        const gzipBlob = await new Response(gzipStream).blob();
        return new File([gzipBlob], archiveName, {type: 'application/gzip'});
    }

    public static hasFileAtRoot(files: File[], fileName: string): boolean {
        return files.some(
            (file) => (file as any).webkitRelativePath?.split('/').length === 2 && file.name === fileName
        );
    }

    public static buildTar(entries: TarEntry[]): Uint8Array {
        const blocks: Uint8Array[] = [];
        let totalLength = 0;
        const add = (block: Uint8Array) => {
            blocks.push(block);
            totalLength += block.length;
        };

        for (const entry of entries) {
            add(TarGzBuilder.buildHeader(entry));
            add(entry.content);
            const padding = (BLOCK_SIZE - (entry.content.length % BLOCK_SIZE)) % BLOCK_SIZE;
            if (padding > 0) add(new Uint8Array(padding));
        }
        // The end of a tar archive is marked by two empty blocks
        add(new Uint8Array(2 * BLOCK_SIZE));

        const result = new Uint8Array(totalLength);
        let offset = 0;
        for (const block of blocks) {
            result.set(block, offset);
            offset += block.length;
        }
        return result;
    }

    private static buildHeader(entry: TarEntry): Uint8Array {
        const header = new Uint8Array(BLOCK_SIZE);
        const {name, prefix} = TarGzBuilder.splitPath(entry.path);

        TarGzBuilder.writeString(header, 0, MAX_NAME_LENGTH, name);
        TarGzBuilder.writeOctal(header, 100, 8, 0o644);
        TarGzBuilder.writeOctal(header, 108, 8, 0);
        TarGzBuilder.writeOctal(header, 116, 8, 0);
        TarGzBuilder.writeOctal(header, 124, 12, entry.content.length);
        TarGzBuilder.writeOctal(header, 136, 12, Math.floor(Date.now() / 1000));
        TarGzBuilder.writeString(header, 148, 8, '        '); // checksum is computed with this field filled with spaces
        TarGzBuilder.writeString(header, 156, 1, '0'); // regular file
        TarGzBuilder.writeString(header, 257, 6, 'ustar\0');
        TarGzBuilder.writeString(header, 263, 2, '00');
        TarGzBuilder.writeString(header, 345, MAX_PREFIX_LENGTH, prefix);

        const checksum = header.reduce((sum, byte) => sum + byte, 0);
        TarGzBuilder.writeString(header, 148, 8, checksum.toString(8).padStart(6, '0') + '\0 ');
        return header;
    }

    // A path longer than 100 bytes is split between the "prefix" and the "name" fields (ustar format)
    private static splitPath(path: string): {name: string; prefix: string} {
        const encoder = new TextEncoder();
        if (encoder.encode(path).length <= MAX_NAME_LENGTH) return {name: path, prefix: ''};

        let separatorIndex = path.indexOf('/');
        while (separatorIndex !== -1) {
            const prefix = path.substring(0, separatorIndex);
            const name = path.substring(separatorIndex + 1);
            if (encoder.encode(prefix).length <= MAX_PREFIX_LENGTH && encoder.encode(name).length <= MAX_NAME_LENGTH)
                return {name, prefix};
            separatorIndex = path.indexOf('/', separatorIndex + 1);
        }
        throw new Error(`Path too long to be archived: ${path}`);
    }

    private static writeString(header: Uint8Array, offset: number, length: number, value: string) {
        header.set(new TextEncoder().encode(value).subarray(0, length), offset);
    }

    private static writeOctal(header: Uint8Array, offset: number, length: number, value: number) {
        TarGzBuilder.writeString(header, offset, length, value.toString(8).padStart(length - 1, '0') + '\0');
    }
}
