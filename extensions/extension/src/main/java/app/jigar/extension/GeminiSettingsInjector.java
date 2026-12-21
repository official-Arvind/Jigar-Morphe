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
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/**
 * Injects a native AndroidX Preference row for "Jigar Morphe" directly into Gemini's Settings
 * screen, inheriting the host app's Material You theme, typography, spacing, and ripple without
 * adding any floating overlay or foreign button.
 */
public final class GeminiSettingsInjector {
    private static final String PREF_KEY = "jigar_morphe_gemini_settings";
    private static final String PREF_TITLE = "Jigar Morphe";
    private static final String PREF_SUMMARY = "Web features, all regions, media tools & clean UI";

    private GeminiSettingsInjector() {
    }

    public static void inject(Object fragment) {
        if (fragment == null) return;
        try {
            Method getScreen = findNoArgMethod(fragment.getClass(), "getPreferenceScreen");
            if (getScreen == null) return;
            Object screen = getScreen.invoke(fragment);
            if (screen == null) return;

            Method findPref = findMethod(screen.getClass(), "findPreference", CharSequence.class);
            if (findPref != null && findPref.invoke(screen, PREF_KEY) != null) {
                return;
            }

            Method getContext = findNoArgMethod(fragment.getClass(), "getContext");
            final Context context = getContext != null ? (Context) getContext.invoke(fragment) : null;
            if (context == null) return;

            Class<?> prefClass = Class.forName("androidx.preference.Preference", false,
                    fragment.getClass().getClassLoader());
            Constructor<?> ctor = prefClass.getConstructor(Context.class);
            Object pref = ctor.newInstance(context);

            invoke(pref, "setKey", String.class, PREF_KEY);
            invoke(pref, "setTitle", CharSequence.class, PREF_TITLE);
            invoke(pref, "setSummary", CharSequence.class, PREF_SUMMARY);
            invoke(pref, "setOrder", int.class, Integer.valueOf(0));
            invoke(pref, "setPersistent", boolean.class, Boolean.FALSE);

            Class<?> clickListenerClass = Class.forName(
                    "androidx.preference.Preference$OnPreferenceClickListener", false,
                    fragment.getClass().getClassLoader());
            Object listener = Proxy.newProxyInstance(
                    clickListenerClass.getClassLoader(),
                    new Class<?>[]{clickListenerClass},
                    new InvocationHandler() {
                        @Override
                        public Object invoke(Object proxy, Method method, Object[] args) {
                            if ("onPreferenceClick".equals(method.getName())) {
                                openSettings(context);
                                return Boolean.TRUE;
                            }
                            return null;
                        }
                    });
            invoke(pref, "setOnPreferenceClickListener", clickListenerClass, listener);

            Method addPref = findMethod(screen.getClass(), "addPreference", prefClass);
            if (addPref != null) {
                addPref.invoke(screen, pref);
                JigarLog.debug("gemini settings: injected native Jigar Morphe preference row");
            }
        } catch (Throwable error) {
            JigarLog.note("gemini settings: native row injection failed: " + error);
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

    private static void openSettings(Context context) {
        try {
            Intent intent = new Intent();
            intent.setClassName(context.getPackageName(), "app.linkedin.extension.SettingsActivity");
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Throwable error) {
            JigarLog.note("gemini settings: failed to launch SettingsActivity: " + error);
        }
    }

    private static Method findNoArgMethod(Class<?> type, String name) {
        try {
            return type.getMethod(name);
        } catch (Throwable ignored) {
            Class<?> cur = type;
            while (cur != null) {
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
    }

    private static Method findMethod(Class<?> type, String name, Class<?> param) {
        try {
            return type.getMethod(name, param);
        } catch (Throwable ignored) {
            Class<?> cur = type;
            while (cur != null) {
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

    private static void invoke(Object target, String name, Class<?> paramType, Object arg) {
        try {
            Method m = findMethod(target.getClass(), name, paramType);
            if (m != null) m.invoke(target, arg);
        } catch (Throwable error) {
            JigarLog.note("gemini settings: invoke " + name + " failed: " + error);
        }
    }
}
