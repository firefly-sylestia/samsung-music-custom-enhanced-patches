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
    private static final String TAG = "LibraryHeaderName";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private static final int TOOLBAR_ID = 0x7f0b0648;
    private static final String SETTINGS_CATEGORY_KEY = "happy_man_category";
    private static final String SETTINGS_ENTRY_KEY = "happy_man_library_header";
    private static final String SETTINGS_PREFS = "happyman_patches";
    private static final String PREF_CUSTOM_NAME = "library_header_custom_name";

    private static final WeakHashMap<View, Boolean> OBSERVED_ROOTS = new WeakHashMap<>();

    private LibraryHeaderCustomizationExtension() {
    }

    /** Called from Samsung Music's My Music tab setup after the native root is supplied. */
    public static void attach(View root) {
        if (root == null) return;

        if (root instanceof ViewGroup && !OBSERVED_ROOTS.containsKey(root)) {
            OBSERVED_ROOTS.put(root, Boolean.TRUE);
            WeakReference<View> weakRoot = new WeakReference<>(root);
            root.addOnLayoutChangeListener((view, left, top, right, bottom,
                oldLeft, oldTop, oldRight, oldBottom) -> {
                View current = weakRoot.get();
                if (current != null) scheduleApply(current, 100L);
            });
        }

        scheduleApply(root, 80L);
        scheduleApply(root, 320L);
        scheduleApply(root, 720L);
    }

    private static void scheduleApply(View root, long delayMs) {
        WeakReference<View> weakRoot = new WeakReference<>(root);
        MAIN.postDelayed(() -> {
            View current = weakRoot.get();
            if (current != null) applyCustomTitle(current);
        }, delayMs);
    }

    private static void applyCustomTitle(View root) {
        try {
            Context context = root.getContext();
            String customName = context.getSharedPreferences(
                SETTINGS_PREFS, Context.MODE_PRIVATE
            ).getString(PREF_CUSTOM_NAME, "");
            if (customName == null) customName = "";
            customName = customName.trim();

            // Empty means "use Samsung Music's original title"; do not replace it.
            if (customName.isEmpty()) return;

            View toolbar = root.findViewById(TOOLBAR_ID);
            if (toolbar == null) return;

            if (!setToolbarTitle(toolbar, customName)) {
                Log.w(TAG, "Could not locate the native My Music toolbar title view");
            }
        } catch (Throwable error) {
            Log.e(TAG, "Could not apply the custom Library header name", error);
        }
    }

    private static boolean setToolbarTitle(View toolbar, String title) {
        Method getTitle = findMethod(toolbar.getClass(), "getTitle", new Class<?>[0]);
        Method setTitle = findMethod(
            toolbar.getClass(), "setTitle", new Class<?>[] { CharSequence.class }
        );

        if (setTitle != null) {
            try {
                Object current = getTitle == null ? null : getTitle.invoke(toolbar);
                if (title.equals(current == null ? null : current.toString())) return true;
                setTitle.invoke(toolbar, title);
                Log.i(TAG, "Applied custom Library title through native Toolbar API");
                return true;
            } catch (Throwable error) {
                Log.w(TAG, "Native Toolbar title API was unavailable; trying its title view", error);
            }
        }

        String originalName = getApplicationLabel(toolbar.getContext());
        TextView titleView = findTitleTextView(toolbar, originalName, title);
        if (titleView == null) return false;

        if (!title.equals(titleView.getText().toString())) {
            titleView.setText(title);
        }
        Log.i(TAG, "Applied custom Library title through the native title TextView");
        return true;
    }

    private static TextView findTitleTextView(View view, String originalName, String customName) {
        if (view instanceof TextView) {
            String text = ((TextView) view).getText().toString();
            if (originalName.equals(text) || customName.equals(text)) {
                return (TextView) view;
            }
        }

        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int index = 0; index < group.getChildCount(); index++) {
                TextView match = findTitleTextView(group.getChildAt(index), originalName, customName);
                if (match != null) return match;
            }
        }
        return null;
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
