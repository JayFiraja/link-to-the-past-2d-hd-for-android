package com.dishii.zelda3;

import java.io.IOException;

// Validate the existing native asset container format before saving a user-supplied file.
// The signature and table count come from the engine's assets.h, not game content.
final class AssetFileValidator {
    private static final int[] SIGNATURE = {
        90,101,108,100,97,51,95,118,48,32,32,32,32,32,10,0,
        27,174,233,45,74,174,252,50,49,27,153,197,27,43,216,197,
        132,101,173,169,36,108,15,155,176,169,57,131,174,101,51,207
    };
    private static final int COUNT = 165;
    private static final int TABLE_END = 88 + COUNT * 4;
    private static final int MAX_SIZE = 16 * 1024 * 1024;

    private AssetFileValidator() {}

    private static long u32(byte[] b, int o) {
        return (b[o] & 255L) | ((b[o+1] & 255L) << 8)
            | ((b[o+2] & 255L) << 16) | ((b[o+3] & 255L) << 24);
    }

    static void validate(byte[] b) throws IOException {
        if (b == null || b.length <= TABLE_END || b.length > MAX_SIZE)
            throw new IOException("Not a compatible game assets file.");
        for (int i = 0; i < SIGNATURE.length; i++)
            if ((b[i] & 255) != SIGNATURE[i])
                throw new IOException("The game assets format does not match this build.");
        if (u32(b, 80) != COUNT) throw new IOException("Incorrect game asset table.");
        long offset = TABLE_END + u32(b, 84);
        long payload = 0;
        if (offset > b.length) throw new IOException("Truncated game assets file.");
        for (int i = 0; i < COUNT; i++) {
            offset = (offset + 3) & ~3L;
            long size = u32(b, 88 + i * 4);
            if (offset > b.length || size > b.length - offset)
                throw new IOException("Game asset table is corrupt or truncated.");
            offset += size;
            payload += size;
        }
        if (payload == 0) throw new IOException("The game assets file is empty.");
    }
}