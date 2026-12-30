package com.dishii.zelda3;

/** ADB-only entry into normal interactive gameplay, with frame stats.
 * It uses this development app's isolated test slots; no production saves. */
public class LiveGameTestActivity extends MainActivity {
    @Override protected String[] getArguments() {
        int slot = getIntent().getIntExtra("slot", 18);
        if (slot < 10 || slot > 22) throw new IllegalArgumentException("Unknown test slot");
        return new String[] {"--stats", "--slot", Integer.toString(slot)};
    }
}
