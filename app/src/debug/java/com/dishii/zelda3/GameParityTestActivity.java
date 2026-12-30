package com.dishii.zelda3;

import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import org.json.JSONArray;
import org.json.JSONObject;

/** Debug-only. Intent selects only a bounded replay or a fixed manifest case.
 * ROM and reference data are imported locally before running. */
public class GameParityTestActivity extends MainActivity {
    @Override protected String[] getArguments() {
        int ref = getIntent().getIntExtra("core_ref", -1);
        if (ref >= 0 && ref <= 12)
            return new String[] {"--hd2d-dev", "parity-core", Integer.toString(ref)};
        int companion = getIntent().getIntExtra("companion_ref", -1);
        if (companion >= 0 && companion <= 12)
            return new String[] {"--hd2d-dev", "parity-companion", Integer.toString(companion)};
        int ppu = getIntent().getIntExtra("ppu_ref", -1);
        if (ppu >= 0 && ppu <= 12)
            return new String[] {"--hd2d-dev", "parity-ppu", Integer.toString(ppu)};
        String id = getIntent().getStringExtra("case_id");
        if (id == null) id = "chapter-02";
        try (InputStream in = getAssets().open("parity_cases.json")) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096]; int n;
            while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
            JSONArray rows = new JSONArray(new String(out.toByteArray(), StandardCharsets.UTF_8));
            for (int i=0; i<rows.length(); i++) {
                JSONObject row = rows.getJSONObject(i);
                if (id.equals(row.getString("id"))) {
                    android.util.Log.i("HD2D_PARITY", "CASE " + id);
                    int sharp = getIntent().getIntExtra("native_sharp", 0);
                    if (sharp != 0 && sharp != 50 && sharp != 75 && sharp != 100)
                        throw new IllegalArgumentException("Unsupported benchmark sharpness");
                    String mode = sharp != 0 ? "parity-native-" + sharp :
                        getIntent().getBooleanExtra("profile", false) ? "parity-profile" : "parity";
                    return new String[] {"--hd2d-dev", mode, row.getString("slot"), row.getString("frames"),
                        row.getString("buttons"), row.getString("hour"), row.getString("effect"), "parity-" + id + ".ppm"};
                }
            }
        } catch (Exception ex) { android.util.Log.e("HD2D_PARITY", "Test manifest unavailable", ex); }
        throw new IllegalArgumentException("Unknown parity case");
    }
}
