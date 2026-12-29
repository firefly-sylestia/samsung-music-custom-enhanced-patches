package app.template.extension;

/**
 * Runtime compatibility switches for Samsung Music 16.2.46.0 and 16.2.47.3.
 *
 * The two supported releases use different obfuscated names and resource IDs.
 * Version detection uses a class that exists only in the new release so the
 * extension needs no Context during static initialization.
 */
public final class SamsungMusicCompat {
    private static final boolean LEGACY = detectLegacy();

    private SamsungMusicCompat() {
    }

    private static boolean detectLegacy() {
        try {
            Class.forName("com.samsung.android.app.music.ui.player.fullplayer.p");
            return false;
        } catch (Throwable ignored) {
            // Fall through: 16.2.47.3 defines that Full Player controller.
        }
        try {
            Class.forName("com.samsung.android.app.music.player.fullplayer.k");
            return true;
        } catch (Throwable ignored) {
            // Unknown release; prefer the newest layout IDs.
        }
        return false;
    }

    public static boolean isLegacy() {
        return LEGACY;
    }

    public static int id(int newVersionId, int legacyId) {
        return LEGACY ? legacyId : newVersionId;
    }
}
