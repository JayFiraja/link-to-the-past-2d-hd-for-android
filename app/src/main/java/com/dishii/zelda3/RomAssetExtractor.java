package com.dishii.zelda3;

import android.content.Context;
import com.chaquo.python.Python;
import com.chaquo.python.PyObject;
import com.chaquo.python.android.AndroidPlatform;
import java.io.IOException;
import java.security.MessageDigest;

// Local user-ROM conversion only. No ROM, extraction patch or game content
// is included; the pinned upstream extraction tools read the selected input.
final class RomAssetExtractor {
    private static final String US_SHA256 =
            "66871d66be19ad2c34c927d6b14cd8eb6fc3181965b6e517cb361f7316009cfb";

    private RomAssetExtractor() {}

    static boolean isOriginalUsRom(byte[] rom) {
        if (rom == null || rom.length != 1048576) return false;
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(rom);
            StringBuilder hex = new StringBuilder(64);
            for (byte b : digest) hex.append(String.format(java.util.Locale.ROOT, "%02x", b & 255));
            return US_SHA256.equals(hex.toString());
        } catch (java.security.NoSuchAlgorithmException e) {
            return false;
        }
    }

    static synchronized byte[] extract(Context context, byte[] rom) throws IOException {
        if (!isOriginalUsRom(rom)) throw new IOException("Select the original unmodified USA ROM.");
        try {
            if (!Python.isStarted()) Python.start(new AndroidPlatform(context.getApplicationContext()));
            Python py = Python.getInstance();
            byte[] dat = py.getModule("ooc_rom_extract")
                    .callAttr("extract", rom, context.getCacheDir().getAbsolutePath())
                    .toJava(byte[].class);
            AssetFileValidator.validate(dat);
            return dat;
        } catch (Exception ex) {
            // The underlying extractor may include temporary input paths in an
            // exception. Never echo them or the game's data to logcat.
            throw new IOException("Could not prepare the selected ROM. Check the original USA file and available device storage.");
        }
    }
}