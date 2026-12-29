package app.template.patches.samsungmusic

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.InstructionLocation.MatchAfterImmediately
import app.morphe.patcher.methodCall
import app.morphe.patcher.opcode
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.ClassDef
import com.android.tools.smali.dexlib2.iface.Method

/**
 * Fingerprints verified against Samsung Music 16.2.46.0 and 16.2.47.3.
 *
 * Class names, method names, and parameter types changed between the two
 * releases. Each fingerprint lists the exact old and new variants in [custom]
 * so one bundle can patch either supported version.
 */
private const val MUSIC_PACKAGE_PREFIX = "Lcom/samsung/android/app/music/"

private data class FingerprintVariant(
    val definingClass: String,
    val name: String,
    val returnType: String,
    val parameters: List<String>
)

private fun FingerprintVariant.matches(method: Method, classDef: ClassDef): Boolean {
    if (classDef.type != definingClass || method.name != name) return false
    if (method.returnType != returnType) return false
    val actualParameters = method.parameterTypes.map { it.toString() }
    return actualParameters == parameters
}

private fun matchesVariant(
    method: Method,
    classDef: ClassDef,
    vararg variants: FingerprintVariant
): Boolean = variants.any { it.matches(method, classDef) }

private fun variant(
    definingClass: String,
    name: String,
    returnType: String,
    vararg parameters: String
) = FingerprintVariant(definingClass, name, returnType, parameters.toList())

object FullPlayerCreateUiFingerprint : Fingerprint(
    definingClass = MUSIC_PACKAGE_PREFIX,
    strings = listOf(
        "onViewCreated",
        " ms\tcreateUi[Full] |\t",
        "key_view_type"
    ),
    custom = { method, classDef ->
        matchesVariant(
            method, classDef,
            variant(
                "Lcom/samsung/android/app/music/player/fullplayer/k;", "d", "V",
                "Landroid/view/ViewGroup;",
                "Lcom/samsung/context/sdk/samsunganalytics/internal/c;"
            ),
            variant(
                "Lcom/samsung/android/app/music/ui/player/fullplayer/p;", "r", "V",
                "Landroid/view/ViewGroup;",
                "Landroidx/work/impl/model/l;"
            )
        )
    }
)

object FullPlayerLyricsControllerFactoryFingerprint : Fingerprint(
    definingClass = MUSIC_PACKAGE_PREFIX,
    custom = { method, classDef ->
        matchesVariant(
            method, classDef,
            variant(
                "Lcom/samsung/android/app/music/player/fullplayer/k;", "u",
                "Lcom/samsung/android/app/music/lyrics/v3/e;",
                "Lcom/samsung/android/app/music/player/fullplayer/k;"
            ),
            variant(
                "Lcom/samsung/android/app/music/ui/player/fullplayer/p;", "w",
                "Lcom/samsung/android/app/music/ui/player/lyrics/k;",
                "Lcom/samsung/android/app/music/ui/player/fullplayer/p;"
            )
        )
    }
)

object FullPlayerDetachFingerprint : Fingerprint(
    definingClass = MUSIC_PACKAGE_PREFIX,
    strings = listOf(
        "detachScene",
        "deactivateFullPlayer"
    ),
    custom = { method, classDef ->
        matchesVariant(
            method, classDef,
            variant(
                "Lcom/samsung/android/app/music/player/fullplayer/k;", "j", "V",
                "Landroid/view/ViewGroup;"
            ),
            variant(
                "Lcom/samsung/android/app/music/ui/player/fullplayer/p;", "i", "V",
                "Landroid/view/ViewGroup;"
            )
        )
    }
)

object FullPlayerReleaseFingerprint : Fingerprint(
    definingClass = MUSIC_PACKAGE_PREFIX,
    custom = { method, classDef ->
        matchesVariant(
            method, classDef,
            variant("Lcom/samsung/android/app/music/player/fullplayer/k;", "release", "V"),
            variant("Lcom/samsung/android/app/music/ui/player/fullplayer/p;", "release", "V")
        )
    }
)

object FullPlayerMetadataChangedFingerprint : Fingerprint(
    definingClass = MUSIC_PACKAGE_PREFIX,
    strings = listOf(
        "onMetaChanged :",
        "lyricsController"
    ),
    custom = { method, classDef ->
        matchesVariant(
            method, classDef,
            variant(
                "Lcom/samsung/android/app/music/player/fullplayer/k;", "m", "V",
                "Lcom/samsung/android/app/musiclibrary/core/service/v3/aidl/model/d;"
            ),
            variant(
                "Lcom/samsung/android/app/music/ui/player/fullplayer/p;", "t", "V",
                "Lcom/samsung/android/app/music/data/repository/model/player/c;"
            )
        )
    }
)

object FullPlayerPlaybackStateChangedFingerprint : Fingerprint(
    definingClass = MUSIC_PACKAGE_PREFIX,
    strings = listOf("lyricsController"),
    custom = { method, classDef ->
        matchesVariant(
            method, classDef,
            variant(
                "Lcom/samsung/android/app/music/player/fullplayer/k;", "f", "V",
                "Lcom/samsung/android/app/musiclibrary/core/service/v3/aidl/model/f;"
            ),
            variant(
                "Lcom/samsung/android/app/music/ui/player/fullplayer/p;", "f", "V",
                "Lcom/samsung/android/app/music/data/repository/model/player/e;"
            )
        )
    }
)

/** Add to Playlist activity. Restyled into a floating One UI dialog without changing playlist logic. */
object AddToActivityCreateFingerprint : Fingerprint(
    definingClass = "Lcom/samsung/android/app/music/ui/mymusic/playlist/addto/AddToActivity;",
    name = "onCreate",
    returnType = "V",
    parameters = listOf("Landroid/os/Bundle;"),
    strings = listOf("AddToFragment")
)

object MiniPlayerCreateUiFingerprint : Fingerprint(
    definingClass = MUSIC_PACKAGE_PREFIX,
    strings = listOf(
        " ms\tcreateUi[Mini] |\t",
        "MiniPlayer",
        "attachScene"
    ),
    custom = { method, classDef ->
        matchesVariant(
            method, classDef,
            variant(
                "Lcom/samsung/android/app/music/player/miniplayer/e;", "d", "V",
                "Landroid/view/ViewGroup;",
                "Lcom/samsung/context/sdk/samsunganalytics/internal/c;"
            ),
            variant(
                "Lcom/samsung/android/app/music/ui/player/miniplayer/d;", "r", "V",
                "Landroid/view/ViewGroup;",
                "Landroidx/work/impl/model/l;"
            )
        )
    }
)

object MiniPlayerDetachFingerprint : Fingerprint(
    definingClass = MUSIC_PACKAGE_PREFIX,
    custom = { method, classDef ->
        matchesVariant(
            method, classDef,
            variant(
                "Lcom/samsung/android/app/music/player/miniplayer/e;", "j", "V",
                "Landroid/view/ViewGroup;"
            ),
            variant(
                "Lcom/samsung/android/app/music/ui/player/miniplayer/d;", "i", "V",
                "Landroid/view/ViewGroup;"
            )
        )
    }
)

object SyncedLyricsLoadedFingerprint : Fingerprint(
    definingClass = MUSIC_PACKAGE_PREFIX,
    strings = listOf(
        "onLyricLoadFinished - ",
        "handleLyrics - "
    ),
    custom = { method, classDef ->
        matchesVariant(
            method, classDef,
            variant(
                "Lcom/samsung/android/app/music/lyrics/v3/e;", "c", "V",
                "J",
                "Lcom/samsung/android/app/musiclibrary/core/meta/lyric/data/c;",
                "Ljava/lang/Object;"
            ),
            variant(
                "Lcom/samsung/android/app/music/ui/player/lyrics/k;", "h", "V",
                "J",
                "Lcom/samsung/android/app/music/data/repository/player/lyric/data/c;",
                "Ljava/lang/Object;"
            )
        )
    }
)

object SyncedLyricPositionFingerprint : Fingerprint(
    definingClass = MUSIC_PACKAGE_PREFIX,
    returnType = "J",
    parameters = listOf("I"),
    filters = listOf(
        methodCall(
            definingClass = "L",
            name = "u0"
        ),
        opcode(Opcode.MOVE_RESULT, MatchAfterImmediately())
    ),
    custom = { method, classDef ->
        matchesVariant(
            method, classDef,
            variant(
                "Lcom/samsung/android/app/music/lyrics/v3/g;", "c", "J", "I"
            ),
            variant(
                "Lcom/samsung/android/app/music/ui/player/lyrics/s;", "c", "J", "I"
            )
        )
    }
)

object MusicSettingsOnViewCreatedFingerprint : Fingerprint(
    definingClass = MUSIC_PACKAGE_PREFIX,
    returnType = "V",
    parameters = listOf("Landroid/view/View;", "Landroid/os/Bundle;"),
    strings = listOf("preferenceKey"),
    custom = { method, classDef ->
        matchesVariant(
            method, classDef,
            variant(
                "Lcom/samsung/android/app/music/settings/B;", "onViewCreated", "V",
                "Landroid/view/View;", "Landroid/os/Bundle;"
            ),
            variant(
                "Lcom/samsung/android/app/music/ui/settings/A;", "z0", "V",
                "Landroid/view/View;", "Landroid/os/Bundle;"
            )
        )
    }
)

object MiniPlayerAlbumUpdatedFingerprint : Fingerprint(
    definingClass = MUSIC_PACKAGE_PREFIX,
    returnType = "V",
    strings = listOf(
        "com.samsung.android.app.music.metadata.ALBUM_ID",
        "com.samsung.android.app.music.metadata.CP_ATTRS"
    ),
    custom = { method, classDef ->
        matchesVariant(
            method, classDef,
            variant(
                "Lcom/samsung/android/app/music/player/miniplayer/h;", "e", "V",
                "Lcom/samsung/android/app/musiclibrary/core/service/v3/aidl/model/d;"
            ),
            variant(
                "Lcom/samsung/android/app/music/ui/player/miniplayer/g;", "l", "V",
                "Lcom/samsung/android/app/music/data/repository/model/player/c;"
            )
        )
    }
)

object MusicSettingsPreferenceClickFingerprint : Fingerprint(
    definingClass = MUSIC_PACKAGE_PREFIX,
    returnType = "Z",
    parameters = listOf("Landroidx/preference/Preference;"),
    custom = { method, classDef ->
        matchesVariant(
            method, classDef,
            variant(
                "Lcom/samsung/android/app/music/settings/B;", "s0", "Z",
                "Landroidx/preference/Preference;"
            ),
            variant(
                "Lcom/samsung/android/app/music/ui/settings/A;", "U0", "Z",
                "Landroidx/preference/Preference;"
            )
        )
    }
)

object NativeLyricsVisibilityFingerprint : Fingerprint(
    definingClass = MUSIC_PACKAGE_PREFIX,
    returnType = "V",
    strings = listOf("updateLyricsViewVisibility - "),
    custom = { method, classDef ->
        matchesVariant(
            method, classDef,
            variant(
                "Lcom/samsung/android/app/music/lyrics/v3/e;", "e", "V",
                "Lcom/samsung/android/app/music/lyrics/v3/e;", "Z"
            ),
            variant(
                "Lcom/samsung/android/app/music/ui/player/lyrics/k;", "e", "V",
                "Lcom/samsung/android/app/music/ui/player/lyrics/k;", "Z"
            )
        )
    }
)

object MyMusicTabViewSetupFingerprint : Fingerprint(
    definingClass = MUSIC_PACKAGE_PREFIX,
    returnType = "V",
    custom = { method, classDef ->
        matchesVariant(
            method, classDef,
            variant(
                "Lcom/samsung/android/app/music/main/E;", "x0", "V",
                "Landroid/view/View;", "Landroid/os/Bundle;", "Z"
            ),
            variant(
                "Lcom/samsung/android/app/music/ui/mymusic/MyMusicFragment;", "z0", "V",
                "Landroid/view/View;", "Landroid/os/Bundle;"
            )
        )
    }
)

object SoundAliveLaunchFingerprint : Fingerprint(
    definingClass = MUSIC_PACKAGE_PREFIX,
    returnType = "V",
    strings = listOf(
        "android.media.action.DISPLAY_AUDIO_EFFECT_CONTROL_PANEL",
        "launch() but no action."
    ),
    custom = { method, classDef ->
        matchesVariant(
            method, classDef,
            variant(
                "Lcom/samsung/android/app/music/util/d;", "o", "V",
                "Landroidx/fragment/app/L;", "I", "Z"
            ),
            variant(
                "Lcom/samsung/android/app/music/util/x;", "b", "V",
                "Landroidx/fragment/app/E;", "I", "Z"
            )
        )
    }
)

object MediaBrowserCallerFingerprint : Fingerprint(
    definingClass = "L",
    name = "a",
    returnType = "Z",
    parameters = listOf("Landroid/content/Context;", "Ljava/lang/String;"),
    strings = listOf("This request is not valid name"),
    custom = { method, classDef ->
        matchesVariant(
            method, classDef,
            variant(
                "Lcom/samsung/android/app/musiclibrary/core/service/browser/b;", "a", "Z",
                "Landroid/content/Context;", "Ljava/lang/String;"
            ),
            variant(
                "Lcom/samsung/android/app/music/data/repository/player/browser/b;", "a", "Z",
                "Landroid/content/Context;", "Ljava/lang/String;"
            )
        )
    }
)
