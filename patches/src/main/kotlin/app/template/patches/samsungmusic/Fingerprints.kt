package app.template.patches.samsungmusic

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.InstructionLocation.MatchAfterImmediately
import app.morphe.patcher.methodCall
import app.morphe.patcher.opcode
import com.android.tools.smali.dexlib2.Opcode

/**
 * Fingerprints derived from the exact Samsung Music 16.2.47.3 DEX files.
 *
 * The app uses short/obfuscated method names. Keep these matches version-gated
 * and do not assume that they remain valid for another Samsung Music release.
 */
object FullPlayerCreateUiFingerprint : Fingerprint(
    definingClass = "Lcom/samsung/android/app/music/ui/player/fullplayer/p;",
    name = "r",
    returnType = "V",
    parameters = listOf(
        "Landroid/view/ViewGroup;",
        "Landroidx/work/impl/model/l;"
    ),
    strings = listOf(
        "onViewCreated",
        " ms\tcreateUi[Full] |\t",
        "key_view_type"
    )
)

/**
 * Samsung creates Lyrics V3 and installs the album-art G9(action=21) callback in this
 * static factory. The callback must be replaced only after the factory has assigned it.
 */
object FullPlayerLyricsControllerFactoryFingerprint : Fingerprint(
    definingClass = "Lcom/samsung/android/app/music/ui/player/fullplayer/p;",
    name = "w",
    returnType = "Lcom/samsung/android/app/music/ui/player/lyrics/k;",
    parameters = listOf("Lcom/samsung/android/app/music/ui/player/fullplayer/p;")
)

/** Full Player scene-detach boundary used to clean up extension-owned UI. */
object FullPlayerDetachFingerprint : Fingerprint(
    definingClass = "Lcom/samsung/android/app/music/ui/player/fullplayer/p;",
    name = "i",
    returnType = "V",
    parameters = listOf("Landroid/view/ViewGroup;"),
    strings = listOf(
        "detachScene",
        "deactivateFullPlayer"
    )
)

/** Final disposal of the Full Player controller; clears all extension session state. */
object FullPlayerReleaseFingerprint : Fingerprint(
    definingClass = "Lcom/samsung/android/app/music/ui/player/fullplayer/p;",
    name = "release",
    returnType = "V",
    parameters = emptyList()
)

/** Full Player metadata callback. Clears the previous track's lyric model. */
object FullPlayerMetadataChangedFingerprint : Fingerprint(
    definingClass = "Lcom/samsung/android/app/music/ui/player/fullplayer/p;",
    name = "t",
    returnType = "V",
    parameters = listOf("Lcom/samsung/android/app/music/data/repository/model/player/c;"),
    strings = listOf(
        "onMetaChanged :",
        "lyricsController"
    )
)

/** Full Player playback-state callback, observed without changing Samsung's state handling. */
object FullPlayerPlaybackStateChangedFingerprint : Fingerprint(
    definingClass = "Lcom/samsung/android/app/music/ui/player/fullplayer/p;",
    name = "f",
    returnType = "V",
    parameters = listOf("Lcom/samsung/android/app/music/data/repository/model/player/e;"),
    strings = listOf("lyricsController")
)

/** Add to Playlist activity. Restyled into a floating One UI dialog without changing playlist logic. */
object AddToActivityCreateFingerprint : Fingerprint(
    definingClass = "Lcom/samsung/android/app/music/ui/mymusic/playlist/addto/AddToActivity;",
    name = "onCreate",
    returnType = "V",
    parameters = listOf("Landroid/os/Bundle;"),
    strings = listOf("AddToFragment")
)

/** Mini Player scene setup. Included for the later Liquid Glass mini-player patch. */
object MiniPlayerCreateUiFingerprint : Fingerprint(
    definingClass = "Lcom/samsung/android/app/music/ui/player/miniplayer/d;",
    name = "r",
    returnType = "V",
    parameters = listOf(
        "Landroid/view/ViewGroup;",
        "Landroidx/work/impl/model/l;"
    ),
    strings = listOf(
        " ms\tcreateUi[Mini] |\t",
        "MiniPlayer",
        "attachScene"
    )
)

/** Mini Player scene teardown. Exact i(ViewGroup) boundary for this target APK. */
object MiniPlayerDetachFingerprint : Fingerprint(
    definingClass = "Lcom/samsung/android/app/music/ui/player/miniplayer/d;",
    name = "i",
    returnType = "V",
    parameters = listOf("Landroid/view/ViewGroup;")
)

/** Receives Samsung Music's loaded lyric data and configures its synced-lyrics view. */
object SyncedLyricsLoadedFingerprint : Fingerprint(
    definingClass = "Lcom/samsung/android/app/music/ui/player/lyrics/k;",
    name = "h",
    returnType = "V",
    parameters = listOf(
        "J",
        "Lcom/samsung/android/app/music/data/repository/player/lyric/data/c;",
        "Ljava/lang/Object;"
    ),
    strings = listOf(
        "onLyricLoadFinished - ",
        "handleLyrics - "
    )
)

/**
 * Calculates the active synced lyric line from the live player position.
 * The MOVE_RESULT immediately after data.h.u0(long) holds the active line index.
 */
object SyncedLyricPositionFingerprint : Fingerprint(
    definingClass = "Lcom/samsung/android/app/music/ui/player/lyrics/s;",
    name = "c",
    returnType = "J",
    parameters = listOf("I"),
    filters = listOf(
        methodCall(
            definingClass = "Lcom/samsung/android/app/music/data/repository/player/lyric/data/i;",
            name = "u0"
        ),
        opcode(Opcode.MOVE_RESULT, MatchAfterImmediately())
    )
)


/** Samsung Music's native Preferences screen lifecycle. */
object MusicSettingsOnViewCreatedFingerprint : Fingerprint(
    definingClass = "Lcom/samsung/android/app/music/ui/settings/A;",
    name = "z0",
    returnType = "V",
    parameters = listOf("Landroid/view/View;", "Landroid/os/Bundle;"),
    strings = listOf("preferenceKey")
)


/** Mini Player album-art loader; invoked whenever a new track's artwork is requested. */
object MiniPlayerAlbumUpdatedFingerprint : Fingerprint(
    definingClass = "Lcom/samsung/android/app/music/ui/player/miniplayer/g;",
    name = "l",
    returnType = "V",
    parameters = listOf("Lcom/samsung/android/app/music/data/repository/model/player/c;"),
    strings = listOf(
        "com.samsung.android.app.music.metadata.ALBUM_ID",
        "com.samsung.android.app.music.metadata.CP_ATTRS"
    )
)


/** Samsung Music's actual Settings preference click dispatcher. */
object MusicSettingsPreferenceClickFingerprint : Fingerprint(
    definingClass = "Lcom/samsung/android/app/music/ui/settings/A;",
    name = "U0",
    returnType = "Z",
    parameters = listOf("Landroidx/preference/Preference;")
)


/** Samsung Music's native Lyrics V3 visibility callback; observer-only hook. */
object NativeLyricsVisibilityFingerprint : Fingerprint(
    definingClass = "Lcom/samsung/android/app/music/ui/player/lyrics/k;",
    name = "e",
    returnType = "V",
    parameters = listOf("Lcom/samsung/android/app/music/ui/player/lyrics/k;", "Z"),
    strings = listOf("updateLyricsViewVisibility - ")
)


/** Samsung Music's My Music tab setup, including the native ViewPager and ScrollableTabLayout. */
object MyMusicTabViewSetupFingerprint : Fingerprint(
    definingClass = "Lcom/samsung/android/app/music/ui/mymusic/MyMusicFragment;",
    name = "z0",
    returnType = "V",
    parameters = listOf(
        "Landroid/view/View;",
        "Landroid/os/Bundle;"
    )
)

/**
 * Samsung Music 16.2.46.0 Sound quality and effects launch path.
 * The first Log.i call is followed by the cached SoundAlive availability IF_EQZ.
 */
object SoundAliveLaunchFingerprint : Fingerprint(
    definingClass = "Lcom/samsung/android/app/music/util/x;",
    name = "b",
    returnType = "V",
    parameters = listOf("Landroidx/fragment/app/E;", "I", "Z"),
    strings = listOf(
        "android.media.action.DISPLAY_AUDIO_EFFECT_CONTROL_PANEL",
        "launch() but no action."
    )
)

/** Samsung Music 16.2.46.0 media-browser caller/signature validation method. */
object MediaBrowserCallerFingerprint : Fingerprint(
    definingClass = "Lcom/samsung/android/app/music/data/repository/player/browser/b;",
    name = "a",
    returnType = "Z",
    parameters = listOf("Landroid/content/Context;", "Ljava/lang/String;"),
    strings = listOf("This request is not valid name")
)
