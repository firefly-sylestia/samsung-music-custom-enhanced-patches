package app.template.extension;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.text.InputFilter;
import android.text.InputType;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.ViewTreeObserver;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.WeakHashMap;

/**
 * Adds an optional custom title to Samsung Music's My Music toolbar.
 *
 * The stored value is empty by default, so Samsung's original application
 * title remains visible until the user explicitly saves a custom name.
 */
@SuppressWarnings({"unused", "WeakerAccess"})
public final class LibraryHeaderCustomizationExtension {
    private static final String TAG = "LibraryHeaderAudit";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private static final int TOOLBAR_ID = 0x7f0b0648;
    private static final String SETTINGS_CATEGORY_KEY = "happy_man_category";
    private static final String SETTINGS_ENTRY_KEY = "happy_man_library_header";
    private static final String SETTINGS_PREFS = "happyman_patches";
    private static final String PREF_CUSTOM_NAME = "library_header_custom_name";

    private static final int MAX_AUDIT_NODES = 1200;
    private static final int MAX_AUDIT_DUMPS = 12;
    private static final WeakHashMap<View, AuditState> AUDIT_STATES = new WeakHashMap<>();

    private static final class AuditState {
        final WeakReference<View> root;
        WeakReference<View> decorRoot = new WeakReference<>(null);
        ViewTreeObserver.OnGlobalLayoutListener globalLayoutListener;
        View.OnAttachStateChangeListener attachListener;
        View.OnLayoutChangeListener layoutListener;
        String lastSignature;
        int dumpCount;
        boolean listenersInstalled;

        AuditState(View root) {
            this.root = new WeakReference<>(root);
        }
    }

    private LibraryHeaderCustomizationExtension() {
    }

    /**
     * Runtime-audit hook for the My Music screen.
     *
     * This diagnostic build deliberately does not modify any title or Toolbar property.
     * It records the actual attached decor hierarchy and title-bearing API values so the
     * next functional patch can target the proven runtime element.
     */
    public static void attach(View root) {
        if (root == null) return;

        AuditState state = AUDIT_STATES.get(root);
        if (state == null) {
            state = new AuditState(root);
            AUDIT_STATES.put(root, state);
        }
        installAuditListeners(root, state);
        installGlobalLayoutListener(root, state);

        // Capture at several points after the native setup hook. A later global-layout
        // change is captured separately when Samsung adds or updates its title.
        scheduleAudit(root, state, 0L, "hook-entry");
        scheduleAudit(root, state, 180L, "post-layout-180ms");
        scheduleAudit(root, state, 600L, "post-layout-600ms");
        scheduleAudit(root, state, 1400L, "post-layout-1400ms");
        scheduleAudit(root, state, 3200L, "post-layout-3200ms");
        scheduleAudit(root, state, 6000L, "post-layout-6000ms");
    }

    private static void installAuditListeners(View root, AuditState state) {
        if (state.listenersInstalled) return;
        state.listenersInstalled = true;

        state.attachListener = new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View view) {
                installGlobalLayoutListener(view, state);
                scheduleAudit(view, state, 80L, "root-attached");
            }

            @Override
            public void onViewDetachedFromWindow(View view) {
                removeGlobalLayoutListener(state);
            }
        };
        root.addOnAttachStateChangeListener(state.attachListener);

        state.layoutListener = (view, left, top, right, bottom,
            oldLeft, oldTop, oldRight, oldBottom) -> {
            installGlobalLayoutListener(view, state);
            scheduleAudit(view, state, 120L, "root-layout-changed");
        };
        root.addOnLayoutChangeListener(state.layoutListener);
    }

    private static void installGlobalLayoutListener(View root, AuditState state) {
        View decor = root.getRootView();
        if (decor == null) decor = root;
        View oldDecor = state.decorRoot.get();
        if (oldDecor == decor && state.globalLayoutListener != null) return;

        removeGlobalLayoutListener(state);
        state.decorRoot = new WeakReference<>(decor);
        state.globalLayoutListener = () -> {
            View currentRoot = state.root.get();
            if (currentRoot != null && currentRoot.isAttachedToWindow()) {
                captureHierarchy(currentRoot, state, "decor-global-layout", false);
            }
        };

        ViewTreeObserver observer = decor.getViewTreeObserver();
        if (observer.isAlive()) {
            observer.addOnGlobalLayoutListener(state.globalLayoutListener);
        }
    }

    private static void removeGlobalLayoutListener(AuditState state) {
        View decor = state.decorRoot.get();
        if (decor != null && state.globalLayoutListener != null) {
            ViewTreeObserver observer = decor.getViewTreeObserver();
            if (observer.isAlive()) {
                observer.removeOnGlobalLayoutListener(state.globalLayoutListener);
            }
        }
        state.globalLayoutListener = null;
        state.decorRoot = new WeakReference<>(null);
    }

    private static void scheduleAudit(
        View root, AuditState state, long delayMs, String reason
    ) {
        WeakReference<View> weakRoot = new WeakReference<>(root);
        WeakReference<AuditState> weakState = new WeakReference<>(state);
        MAIN.postDelayed(() -> {
            View currentRoot = weakRoot.get();
            AuditState currentState = weakState.get();
            if (currentRoot == null || currentState == null) return;
            if (!currentRoot.isAttachedToWindow()) return;
            installGlobalLayoutListener(currentRoot, currentState);
            captureHierarchy(currentRoot, currentState, reason, true);
        }, delayMs);
    }

    private static void captureHierarchy(
        View myMusicRoot, AuditState state, String reason, boolean force
    ) {
        if (state.dumpCount >= MAX_AUDIT_DUMPS) return;

        View decor = myMusicRoot.getRootView();
        if (decor == null) decor = myMusicRoot;
        String signature = hierarchySignature(decor, myMusicRoot);
        if (!force && signature.equals(state.lastSignature)) return;
        state.lastSignature = signature;

        int snapshot = ++state.dumpCount;
        Context context = myMusicRoot.getContext();
        String originalName = getApplicationLabel(context);
        String savedName = context.getSharedPreferences(
            SETTINGS_PREFS, Context.MODE_PRIVATE
        ).getString(PREF_CUSTOM_NAME, "");
        if (savedName == null) savedName = "";

        View toolbar = myMusicRoot.findViewById(TOOLBAR_ID);
        Log.i(TAG, "========== AUDIT_BEGIN snapshot=" + snapshot
            + " reason=" + reason
            + " rootAttached=" + myMusicRoot.isAttachedToWindow()
            + " rootLaidOut=" + myMusicRoot.isLaidOut()
            + " savedCustomNamePresent=" + !savedName.trim().isEmpty()
            + " savedCustomNameLength=" + savedName.trim().length()
            + " originalAppLabel=" + originalName
            + " ==========");

        Log.i(TAG, "MY_MUSIC_ROOT " + describeView(myMusicRoot));
        Log.i(TAG, "DECOR_ROOT " + describeView(decor));
        Log.i(TAG, "TOOLBAR_LOOKUP id=0x" + Integer.toHexString(TOOLBAR_ID)
            + " result=" + (toolbar == null ? "null" : describeView(toolbar)));
        if (toolbar != null) {
            logTitleApis(toolbar, "TOOLBAR_API");
            logParentChain(toolbar);
        } else {
            Log.i(TAG, "TOOLBAR_LOOKUP did not find the statically declared My Music toolbar below hook root");
        }

        int[] count = new int[] { 0 };
        dumpNodeTree(
            decor, "decor", 0, false, originalName, savedName.trim(), count
        );
        Log.i(TAG, "========== AUDIT_END snapshot=" + snapshot
            + " nodeCount=" + count[0] + " ==========");
    }

    private static String hierarchySignature(View decor, View myMusicRoot) {
        StringBuilder out = new StringBuilder(8192);
        out.append("myMusicRoot=").append(myMusicRoot.getClass().getName())
            .append('#').append(myMusicRoot.getId()).append('|');
        appendSignatureNode(decor, false, out, new int[] { 0 });
        return out.toString();
    }

    private static void appendSignatureNode(
        View view, boolean inHeader, StringBuilder out, int[] count
    ) {
        if (view == null || count[0] >= MAX_AUDIT_NODES) return;
        count[0]++;

        String className = view.getClass().getName();
        boolean header = inHeader || isHeaderContainer(className);
        out.append(className).append('#').append(view.getId())
            .append(':').append(view.getVisibility())
            .append(':').append(view.getWidth()).append('x').append(view.getHeight());

        if (view instanceof TextView) {
            String text = ((TextView) view).getText() == null
                ? "" : ((TextView) view).getText().toString();
            if (header || "Samsung Music".equals(text) || "Happy Man".equals(text)) {
                out.append(":text=").append(text);
            }
        }
        appendTitleApiSignature(view, header, out);

        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            out.append("{");
            for (int i = 0; i < group.getChildCount(); i++) {
                appendSignatureNode(group.getChildAt(i), header, out, count);
            }
            out.append("}");
        }
    }

    private static void appendTitleApiSignature(View view, boolean header, StringBuilder out) {
        if (!header) return;
        Object title = invokeNoArg(view, "getTitle");
        Object subtitle = invokeNoArg(view, "getSubtitle");
        if (title != null) out.append(":apiTitle=").append(title);
        if (subtitle != null) out.append(":apiSubtitle=").append(subtitle);
    }

    private static void dumpNodeTree(
        View view, String path, int depth, boolean inHeader,
        String originalName, String savedName, int[] count
    ) {
        if (view == null || depth > 40 || count[0] >= MAX_AUDIT_NODES) return;
        count[0]++;

        String className = view.getClass().getName();
        boolean header = inHeader || isHeaderContainer(className);
        StringBuilder line = new StringBuilder();
        line.append(path).append(" ")
            .append(describeView(view))
            .append(" headerBranch=").append(header);

        if (view instanceof TextView) {
            TextView textView = (TextView) view;
            CharSequence actual = textView.getText();
            CharSequence hint = textView.getHint();
            String text = actual == null ? "" : actual.toString();
            String hintText = hint == null ? "" : hint.toString();

            if (header || text.equals(originalName) || text.equals(savedName)
                || hintText.equals("Happy Man")) {
                line.append(" text=").append(quote(text))
                    .append(" hint=").append(quote(hintText));
            } else if (!text.isEmpty() || !hintText.isEmpty()) {
                line.append(" text=<redacted:length=").append(text.length())
                    .append("> hintLength=").append(hintText.length());
            }
        }

        String contentDescription = view.getContentDescription() == null
            ? "" : view.getContentDescription().toString();
        if (!contentDescription.isEmpty()
            && (header || contentDescription.equals(originalName)
                || contentDescription.equals(savedName))) {
            line.append(" contentDescription=").append(quote(contentDescription));
        }
        Log.i(TAG, line.toString());

        if (header) logTitleApis(view, "HEADER_API " + path);

        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                dumpNodeTree(
                    group.getChildAt(i), path + "/" + i, depth + 1,
                    header, originalName, savedName, count
                );
                if (count[0] >= MAX_AUDIT_NODES) break;
            }
        }
    }

    private static boolean isHeaderContainer(String className) {
        String lower = className.toLowerCase(java.util.Locale.ROOT);
        return lower.contains("toolbar")
            || lower.contains("appbarlayout")
            || lower.contains("collapsingtoolbar");
    }

    private static String describeView(View view) {
        int id = view.getId();
        String idName = "NO_ID";
        if (id != View.NO_ID) {
            try {
                idName = view.getResources().getResourceName(id);
            } catch (Throwable ignored) {
                idName = "0x" + Integer.toHexString(id);
            }
        }

        int[] location = new int[2];
        try {
            view.getLocationOnScreen(location);
        } catch (Throwable ignored) {
            location[0] = 0;
            location[1] = 0;
        }

        ViewGroup.LayoutParams params = view.getLayoutParams();
        String paramsClass = params == null ? "null" : params.getClass().getName();
        return "class=" + view.getClass().getName()
            + " id=" + idName
            + " bounds=[" + view.getLeft() + "," + view.getTop()
            + "-" + view.getRight() + "," + view.getBottom() + "]"
            + " screen=[" + location[0] + "," + location[1] + "]"
            + " size=" + view.getWidth() + "x" + view.getHeight()
            + " visibility=" + view.getVisibility()
            + " attached=" + view.isAttachedToWindow()
            + " laidOut=" + view.isLaidOut()
            + " clickable=" + view.isClickable()
            + " layoutParams=" + paramsClass;
    }

    private static void logParentChain(View start) {
        View current = start;
        int level = 0;
        while (current != null && level < 20) {
            Log.i(TAG, "PARENT_CHAIN level=" + level + " " + describeView(current));
            ViewParent parent = current.getParent();
            current = parent instanceof View ? (View) parent : null;
            level++;
        }
    }

    private static void logTitleApis(View view, String prefix) {
        Object title = invokeNoArg(view, "getTitle");
        Object subtitle = invokeNoArg(view, "getSubtitle");
        Object titleView = invokeNoArg(view, "getTitleView");
        Object subtitleView = invokeNoArg(view, "getSubtitleView");

        if (title != null || subtitle != null || titleView != null || subtitleView != null) {
            Log.i(TAG, prefix
                + " class=" + view.getClass().getName()
                + " getTitle=" + quote(title == null ? "" : title.toString())
                + " getSubtitle=" + quote(subtitle == null ? "" : subtitle.toString())
                + " getTitleView=" + describeObject(titleView)
                + " getSubtitleView=" + describeObject(subtitleView));
        }
    }

    private static Object invokeNoArg(Object receiver, String methodName) {
        if (receiver == null) return null;
        Class<?> type = receiver.getClass();
        while (type != null) {
            try {
                Method method = type.getDeclaredMethod(methodName);
                method.setAccessible(true);
                return method.invoke(receiver);
            } catch (NoSuchMethodException ignored) {
                type = type.getSuperclass();
            } catch (Throwable error) {
                return "<invoke-error:" + error.getClass().getSimpleName() + ">";
            }
        }
        return null;
    }

    private static String describeObject(Object value) {
        if (value == null) return "null";
        if (value instanceof View) return describeView((View) value);
        return value.getClass().getName() + ":" + quote(value.toString());
    }

    private static String quote(String value) {
        if (value == null) return "null";
        return "\"" + value.replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r") + "\"";
    }

    private static String getApplicationLabel(Context context) {
        try {
            CharSequence label = context.getPackageManager()
                .getApplicationLabel(context.getApplicationInfo());
            return label == null ? "Samsung Music" : label.toString();
        } catch (Throwable ignored) {
            return "Samsung Music";
        }
    }

    // ---------------------------------------------------------------------
    // Happy Man settings entry
    // ---------------------------------------------------------------------

    public static void installSettingsEntry(Object fragment, View anchor) {
        if (fragment == null || anchor == null) return;
        Context context = anchor.getContext();
        MAIN.postDelayed(() -> tryInstallSettingsEntry(fragment, context, 0), 520L);
    }

    private static void tryInstallSettingsEntry(
        Object fragment, Context context, int attempt
    ) {
        try {
            Object stateHolder = readObfuscatedField(fragment, "b");
            Object screen = readObfuscatedField(stateHolder, "g");
            if (screen == null) {
                retrySettingsInstall(fragment, context, attempt);
                return;
            }

            Class<?> preferenceClass = Class.forName("androidx.preference.Preference");
            Object category = invokePreferenceMethod(
                screen, "H", new Class<?>[] { CharSequence.class }, SETTINGS_CATEGORY_KEY
            );

            if (category == null) {
                Class<?> categoryClass = Class.forName("androidx.preference.PreferenceCategory");
                category = categoryClass.getConstructor(Context.class).newInstance(context);
                writeObfuscatedField(category, "l", SETTINGS_CATEGORY_KEY);
                writeObfuscatedField(category, "h", "Happy Man");
                writeObfuscatedField(category, "g", Integer.MAX_VALUE - 100);
                invokePreferenceMethod(
                    screen, "G", new Class<?>[] { preferenceClass }, category
                );
            }

            Object entry = invokePreferenceMethod(
                screen, "H", new Class<?>[] { CharSequence.class }, SETTINGS_ENTRY_KEY
            );
            if (entry == null) {
                entry = preferenceClass.getConstructor(Context.class).newInstance(context);
                writeObfuscatedField(entry, "l", SETTINGS_ENTRY_KEY);
                writeObfuscatedField(entry, "h", "Library Header Name");
                writeObfuscatedField(entry, "i",
                    "Set a custom name for the Library toolbar. Leave it empty to keep Samsung Music.");
                writeObfuscatedField(entry, "g", Integer.MAX_VALUE - 97);
                invokePreferenceMethod(
                    category, "G", new Class<?>[] { preferenceClass }, entry
                );
            }

            Log.i(TAG, "Happy Man Library Header Name preference installed");
        } catch (Throwable error) {
            Log.e(TAG, "Could not install the Library Header Name preference", error);
            retrySettingsInstall(fragment, context, attempt);
        }
    }

    private static void retrySettingsInstall(
        Object fragment, Context context, int attempt
    ) {
        if (attempt < 10) {
            MAIN.postDelayed(
                () -> tryInstallSettingsEntry(fragment, context, attempt + 1),
                300L
            );
        } else {
            Log.w(TAG, "Library Header Name preference was not installed after lifecycle retries");
        }
    }

    /** Handles only the custom row; all native Samsung preferences continue normally. */
    public static boolean onPreferenceClicked(Object fragment, Object preference) {
        if (fragment == null || preference == null) return false;
        try {
            Object key = readObfuscatedField(preference, "l");
            if (!SETTINGS_ENTRY_KEY.equals(key)) return false;

            Context context = (Context) readObfuscatedField(preference, "a");
            if (context == null) return true;
            showCustomNameDialog(context);
            return true;
        } catch (Throwable error) {
            Log.e(TAG, "Library Header Name click failed", error);
            return false;
        }
    }

    private static void showCustomNameDialog(Context context) {
        android.content.SharedPreferences prefs = context.getSharedPreferences(
            SETTINGS_PREFS, Context.MODE_PRIVATE
        );
        String savedName = prefs.getString(PREF_CUSTOM_NAME, "");
        if (savedName == null) savedName = "";

        EditText input = new EditText(context);
        input.setSingleLine(true);
        input.setMaxLines(1);
        input.setHint("Happy Man");
        input.setInputType(
            InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                | InputType.TYPE_TEXT_FLAG_AUTO_CORRECT
        );
        input.setFilters(new InputFilter[] { new InputFilter.LengthFilter(40) });
        input.setText(savedName);
        input.setSelection(input.length());

        FrameLayout container = new FrameLayout(context);
        container.setPadding(0, dp(context, 8), 0, dp(context, 4));
        FrameLayout.LayoutParams inputParams = new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        );
        inputParams.leftMargin = dp(context, 24);
        inputParams.rightMargin = dp(context, 24);
        container.addView(input, inputParams);

        new AlertDialog.Builder(context)
            .setTitle("Library Header Name")
            .setMessage("Leave the field empty to keep the original Samsung Music title.")
            .setView(container)
            .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
            .setPositiveButton("Save & Restart", (dialog, which) -> {
                String customName = input.getText() == null
                    ? "" : input.getText().toString().trim();

                if (customName.isEmpty()) {
                    prefs.edit().remove(PREF_CUSTOM_NAME).apply();
                } else {
                    prefs.edit().putString(PREF_CUSTOM_NAME, customName).apply();
                }
                restartSamsungMusic(context);
            })
            .show();
    }

    private static void restartSamsungMusic(Context context) {
        Activity activity = findActivity(context);
        if (activity == null) {
            Toast.makeText(context,
                "Name saved. Close and reopen Samsung Music to apply it.",
                Toast.LENGTH_LONG).show();
            return;
        }

        try {
            Intent launch = activity.getPackageManager()
                .getLaunchIntentForPackage(activity.getPackageName());
            if (launch == null) {
                Toast.makeText(context,
                    "Name saved. Restart Samsung Music to apply it.",
                    Toast.LENGTH_LONG).show();
                return;
            }
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            activity.startActivity(launch);
            activity.finishAffinity();
        } catch (RuntimeException error) {
            Log.e(TAG, "Could not relaunch Samsung Music after saving the custom title", error);
            Toast.makeText(context,
                "Name saved. Restart Samsung Music to apply it.",
                Toast.LENGTH_LONG).show();
        }
    }

    private static Activity findActivity(Context context) {
        Context current = context;
        for (int depth = 0; current != null && depth < 8; depth++) {
            if (current instanceof Activity) return (Activity) current;
            if (!(current instanceof ContextWrapper)) break;
            Context next = ((ContextWrapper) current).getBaseContext();
            if (next == current) break;
            current = next;
        }
        return null;
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    private static Object readObfuscatedField(Object receiver, String name) throws Exception {
        if (receiver == null) return null;
        Class<?> type = receiver.getClass();
        while (type != null) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                return field.get(receiver);
            } catch (NoSuchFieldException ignored) {
                type = type.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name + " on " + receiver.getClass().getName());
    }

    private static void writeObfuscatedField(Object receiver, String name, Object value)
        throws Exception {
        if (receiver == null) throw new IllegalArgumentException("Preference receiver is null");
        Class<?> type = receiver.getClass();
        while (type != null) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                field.set(receiver, value);
                return;
            } catch (NoSuchFieldException ignored) {
                type = type.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name + " on " + receiver.getClass().getName());
    }

    private static Object invokePreferenceMethod(
        Object receiver, String name, Class<?>[] parameterTypes, Object... args
    ) throws Exception {
        if (receiver == null) return null;
        Class<?> type = receiver.getClass();
        while (type != null) {
            try {
                Method method = type.getDeclaredMethod(name, parameterTypes);
                method.setAccessible(true);
                return method.invoke(receiver, args);
            } catch (NoSuchMethodException ignored) {
                type = type.getSuperclass();
            }
        }
        Method method = receiver.getClass().getMethod(name, parameterTypes);
        return method.invoke(receiver, args);
    }

    private static Method findMethod(Class<?> type, String name, Class<?>[] parameterTypes) {
        Class<?> current = type;
        while (current != null) {
            try {
                Method method = current.getDeclaredMethod(name, parameterTypes);
                method.setAccessible(true);
                return method;
            } catch (NoSuchMethodException ignored) {
                current = current.getSuperclass();
            } catch (RuntimeException error) {
                return null;
            }
        }
        try {
            return type.getMethod(name, parameterTypes);
        } catch (NoSuchMethodException ignored) {
            return null;
        }
    }
}
