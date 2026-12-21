/*
 * Copyright © 2026 Arvind Ji (Jigar Morphe)
 * https://github.com/official-Arvind/Jigar-Morphe
 * SPDX-License-Identifier: GPL-3.0-only
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to
 * this code.
 */

package app.jigar.extension;

import android.content.Context;
import android.content.Intent;
import android.view.View;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;

/**
 * Injects a native AndroidX Preference row titled "Jigar Morphe" directly into Gemini's
 * real Settings screen (both SettingsItemsProvider PreferenceGroup and AceSettingsActivity),
 * inheriting the host app's Material You theme, typography, spacing, and ripple.
 */
public final class GeminiSettingsInjector {
    private static final String PREF_KEY = "jigar_morphe_gemini_settings";
    private static final String PREF_TITLE = "Jigar Morphe";
    private static final String PREF_SUMMARY = "Web features, all regions, media tools & clean UI";

    private GeminiSettingsInjector() {
    }

    /**
     * Called from Gemini's real SettingsItemsProvider with its live PreferenceGroup.
     * Field/method names are resolved dynamically at patch time to stay R8-safe across builds.
     */
    /** Single-argument entry point using config set at patch time or defaults. */
    private static volatile String sKeyField = "s";
    private static volatile String sClickField = "o";
    private static volatile String sPersistentField = "w";
    private static volatile String sSetKeyMethod = "J";
    private static volatile String sSetTitleMethod = "L";
    private static volatile String sAddPrefMethod = "ac";

    public static void injectGroup(Object group) {
        injectGroup(group, sKeyField, sClickField, sPersistentField, sSetKeyMethod, sSetTitleMethod, sAddPrefMethod);
    }

    public static void configure(
            String keyField, String clickField, String persistentField,
            String setKeyMethod, String setTitleMethod, String addPrefMethod) {
        if (keyField != null) sKeyField = keyField;
        if (clickField != null) sClickField = clickField;
        if (persistentField != null) sPersistentField = persistentField;
        if (setKeyMethod != null) sSetKeyMethod = setKeyMethod;
        if (setTitleMethod != null) sSetTitleMethod = setTitleMethod;
        if (addPrefMethod != null) sAddPrefMethod = addPrefMethod;
    }

    public static void injectGroup(
            Object group,
            String keyFieldName,
            String clickFieldName,
            String persistentFieldName,
            String setKeyMethodName,
            String setTitleMethodName,
            String addPrefMethodName) {
        if (group == null) return;
        try {
            Context context = extractContext(group);
            if (context == null) {
                JigarLog.note("gemini settings: could not resolve Context from PreferenceGroup");
                return;
            }
            if (hasRow(group, keyFieldName)) {
                return;
            }

            ClassLoader cl = group.getClass().getClassLoader();
            Class<?> prefClass = Class.forName("androidx.preference.Preference", false, cl);
            Constructor<?> ctor = prefClass.getConstructor(Context.class);
            Object pref = ctor.newInstance(context);

            // persistent = false
            Field persistentField = findField(prefClass, persistentFieldName);
            if (persistentField != null && persistentField.getType() == boolean.class) {
                persistentField.setBoolean(pref, false);
            }

            // key = PREF_KEY
            Method setKey = findMethod(prefClass, setKeyMethodName, String.class);
            if (setKey != null) setKey.invoke(pref, PREF_KEY);

            // title = PREF_TITLE
            Method setTitle = findMethod(prefClass, setTitleMethodName, CharSequence.class);
            if (setTitle != null) setTitle.invoke(pref, PREF_TITLE);

            // optional public summary setter if unobfuscated
            Method setSummary = findMethod(prefClass, "setSummary", CharSequence.class);
            if (setSummary != null) setSummary.invoke(pref, PREF_SUMMARY);

            // click listener field (R8-obfuscated OnPreferenceClickListener interface)
            Field clickField = findField(prefClass, clickFieldName);
            if (clickField != null) {
                Class<?> listenerType = clickField.getType();
                if (listenerType.isInterface()) {
                    Object listener = Proxy.newProxyInstance(
                            cl,
                            new Class<?>[]{listenerType},
                            new InvocationHandler() {
                                @Override
                                public Object invoke(Object proxy, Method method, Object[] args) {
                                    Class<?> ret = method.getReturnType();
                                    if (ret == boolean.class) {
                                        openSettings(context);
                                        return Boolean.TRUE;
                                    }
                                    if (ret == Boolean.class) {
                                        openSettings(context);
                                        return Boolean.TRUE;
                                    }
                                    return null;
                                }
                            });
                    clickField.set(pref, listener);
                }
            }

            // group.addPreference(pref)
            Method addPref = findMethod(group.getClass(), addPrefMethodName, prefClass);
            if (addPref != null) {
                addPref.invoke(group, pref);
                JigarLog.debug("gemini settings: injected native Jigar Morphe row into Gemini Settings");
            } else {
                JigarLog.note("gemini settings: addPref method not found: " + addPrefMethodName);
            }
        } catch (Throwable error) {
            JigarLog.note("gemini settings: injectGroup failed: " + error);
        }
    }

    /**
     * Fallback hook for AceSettingsActivity (Proactive Assistance sub-screen).
     */
    public static void inject(Object fragment) {
        if (fragment == null) return;
        try {
            Method getScreen = findNoArgMethod(fragment.getClass(), "getPreferenceScreen");
            if (getScreen == null) return;
            Object screen = getScreen.invoke(fragment);
            if (screen == null) return;
            Method findPref = findMethod(screen.getClass(), "findPreference", CharSequence.class);
            if (findPref != null && findPref.invoke(screen, PREF_KEY) != null) return;
            Method getContext = findNoArgMethod(fragment.getClass(), "getContext");
            final Context context = getContext != null ? (Context) getContext.invoke(fragment) : null;
            if (context == null) return;
            Class<?> prefClass = Class.forName("androidx.preference.Preference", false,
                    fragment.getClass().getClassLoader());
            Object pref = prefClass.getConstructor(Context.class).newInstance(context);
            Method setKey = findMethod(prefClass, "setKey", String.class);
            if (setKey != null) setKey.invoke(pref, PREF_KEY);
            Method setTitle = findMethod(prefClass, "setTitle", CharSequence.class);
            if (setTitle != null) setTitle.invoke(pref, PREF_TITLE);
            Method addPref = findMethod(screen.getClass(), "addPreference", prefClass);
            if (addPref != null) addPref.invoke(screen, pref);
        } catch (Throwable error) {
            JigarLog.note("gemini settings: fragment inject failed: " + error);
        }
    }

    public static void maybeHideBanner(View view) {
        if (view == null) return;
        try {
            if (GeminiFlags.hideDisclaimers()) {
                view.setVisibility(View.GONE);
            }
        } catch (Throwable error) {
            JigarLog.note("gemini banner: hide failed: " + error);
        }
    }

    private static Context extractContext(Object group) {
        try {
            Method m = findNoArgMethod(group.getClass(), "getContext");
            if (m != null) {
                Object c = m.invoke(group);
                if (c instanceof Context) return (Context) c;
            }
        } catch (Throwable ignored) {
        }
        Class<?> cur = group.getClass();
        while (cur != null && cur != Object.class) {
            for (Field f : cur.getDeclaredFields()) {
                if (Context.class.isAssignableFrom(f.getType())) {
                    try {
                        f.setAccessible(true);
                        Object v = f.get(group);
                        if (v instanceof Context) return (Context) v;
                    } catch (Throwable ignored) {
                    }
                }
            }
            cur = cur.getSuperclass();
        }
        return null;
    }

    private static boolean hasRow(Object group, String keyFieldName) {
        Class<?> cur = group.getClass();
        while (cur != null && cur != Object.class) {
            for (Field f : cur.getDeclaredFields()) {
                if (List.class.isAssignableFrom(f.getType())) {
                    try {
                        f.setAccessible(true);
                        Object listObj = f.get(group);
                        if (listObj instanceof List) {
                            for (Object item : (List<?>) listObj) {
                                if (item == null) continue;
                                Field kf = findField(item.getClass(), keyFieldName);
                                if (kf != null) {
                                    Object kv = kf.get(item);
                                    if (PREF_KEY.equals(kv)) return true;
                                }
                            }
                        }
                    } catch (Throwable ignored) {
                    }
                }
            }
            cur = cur.getSuperclass();
        }
        return false;
    }

    private static void openSettings(final Context context) {
        try {
            // Try the native in-process dialog first so it always works on root-mounted APKs
            // (where PackageManager serves the stock AndroidManifest.xml without MenuActivity).
            showNativeToggleDialog(context);
        } catch (Throwable dialogError) {
            JigarLog.note("gemini settings: dialog failed, falling back to SettingsActivity: " + dialogError);
            try {
                Intent intent = new Intent();
                intent.setClassName(context.getPackageName(), "app.linkedin.extension.SettingsActivity");
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(intent);
            } catch (Throwable error) {
                JigarLog.note("gemini settings: failed to launch SettingsActivity: " + error);
            }
        }
    }

    private static void showNativeToggleDialog(final Context context) {
        final String[] keys = new String[] {
            GeminiFlags.GROUP_WEB,
            GeminiFlags.GROUP_REGION,
            GeminiFlags.GROUP_MEDIA,
            GeminiFlags.GROUP_MODE_PICKER,
            GeminiFlags.GROUP_CLEAN,
        };
        final String[] labels = new String[] {
            "Web features (Canvas, Deep Research, Scheduled, Agent)",
            "All-region unlock (Memory, Imports, Notebooks, Skills)",
            "Media gen tools (Image, Video, Music, Audio Overview)",
            "Mode picker (header & composer bar)",
            "Hide disclaimers & upsells",
        };
        final boolean[] checked = new boolean[keys.length];
        for (int i = 0; i < keys.length; i++) {
            checked[i] = GeminiFlags.isGroupEnabled(keys[i]);
        }

        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(context);
        builder.setTitle("Jigar Morphe · Gemini");
        builder.setMultiChoiceItems(labels, checked,
                new android.content.DialogInterface.OnMultiChoiceClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which, boolean isChecked) {
                        checked[which] = isChecked;
                        GeminiFlags.switchSet(keys[which], isChecked);
                        try {
                            JigarPrefs.store(context).edit().putBoolean(keys[which], isChecked).apply();
                        } catch (Throwable ignored) {
                            // Keep in-memory switch even if prefs helper signature differs.
                        }
                        JigarLog.debug("gemini settings: toggled " + keys[which] + " = " + isChecked);
                    }
                });
        builder.setPositiveButton("Done", null);
        builder.setNeutralButton("Reset all ON", new android.content.DialogInterface.OnClickListener() {
            @Override
            public void onClick(android.content.DialogInterface dialog, int which) {
                for (int i = 0; i < keys.length; i++) {
                    GeminiFlags.switchSet(keys[i], true);
                    try {
                        JigarPrefs.store(context).edit().putBoolean(keys[i], true).apply();
                    } catch (Throwable ignored) {
                    }
                }
            }
        });
        builder.show();
    }

    private static Field findField(Class<?> type, String name) {
        if (name == null || name.isEmpty()) return null;
        Class<?> cur = type;
        while (cur != null && cur != Object.class) {
            try {
                Field f = cur.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (Throwable next) {
                cur = cur.getSuperclass();
            }
        }
        return null;
    }

    private static Method findNoArgMethod(Class<?> type, String name) {
        Class<?> cur = type;
        while (cur != null && cur != Object.class) {
            try {
                Method m = cur.getDeclaredMethod(name);
                m.setAccessible(true);
                return m;
            } catch (Throwable next) {
                cur = cur.getSuperclass();
            }
        }
        return null;
    }

    private static Method findMethod(Class<?> type, String name, Class<?> param) {
        if (name == null || name.isEmpty()) return null;
        Class<?> cur = type;
        while (cur != null && cur != Object.class) {
            try {
                Method m = cur.getDeclaredMethod(name, param);
                m.setAccessible(true);
                return m;
            } catch (Throwable next) {
                cur = cur.getSuperclass();
            }
        }
        return null;
    }
}
