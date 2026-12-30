package com.dishii.zelda3;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.zip.CRC32;

// Synthetic file-format tests: no game ROM, game data, or music is used.
public final class AssetFileValidatorTest {
    private static void expectRejected(byte[] data) throws Exception {
        try {
            AssetFileValidator.validate(data);
            throw new AssertionError("Malformed asset container accepted");
        } catch (IOException expected) {}
    }
    private static void patchRejected(byte[] patch) throws Exception {
        try {
            BpsPatcher.validatePatch(patch);
            throw new AssertionError("Malformed patch accepted");
        } catch (BpsPatcher.BpsException expected) {}
    }
    private static void crc(ByteArrayOutputStream o, byte[] bytes) {
        CRC32 crc = new CRC32();
        crc.update(bytes);
        long value = crc.getValue();
        for (int i = 0; i < 4; i++) o.write((int) (value >> (8*i)) & 255);
    }
    public static void main(String[] args) throws Exception {
        int[] sig = {90,101,108,100,97,51,95,118,48,32,32,32,32,32,10,0,
            27,174,233,45,74,174,252,50,49,27,153,197,27,43,216,197,
            132,101,173,169,36,108,15,155,176,169,57,131,174,101,51,207};
        byte[] b = new byte[88+165*4+4];
        for (int i=0;i<sig.length;i++) b[i]=(byte)sig[i];
        ByteBuffer buf=ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN);
        buf.putInt(80,165);
        buf.putInt(88,4);
        AssetFileValidator.validate(b);
        expectRejected(Arrays.copyOf(b, 100));
        byte[] bad=b.clone(); bad[0]=0; expectRejected(bad);
        bad=b.clone(); ByteBuffer.wrap(bad).order(ByteOrder.LITTLE_ENDIAN).putInt(80,164); expectRejected(bad);
        bad=b.clone(); ByteBuffer.wrap(bad).order(ByteOrder.LITTLE_ENDIAN).putInt(88,-1); expectRejected(bad);
        bad=b.clone(); ByteBuffer.wrap(bad).order(ByteOrder.LITTLE_ENDIAN).putInt(88,0); expectRejected(bad);
        byte[] src = {1,2};
        ByteArrayOutputStream p = new ByteArrayOutputStream();
        p.write(new byte[]{'B','P','S','1',(byte)0x82,(byte)0x82,(byte)0x80,(byte)0x84});
        crc(p,src); crc(p,src); crc(p,p.toByteArray());
        byte[] patch=p.toByteArray();
        BpsPatcher.validatePatch(patch);
        if (!Arrays.equals(BpsPatcher.apply(src,patch),src))
            throw new AssertionError("Synthetic patch output mismatch");
        patchRejected(new byte[3]);
        patch[4] ^= 1; patchRejected(patch);
        System.out.println("10 synthetic import-format checks passed");
    }
}