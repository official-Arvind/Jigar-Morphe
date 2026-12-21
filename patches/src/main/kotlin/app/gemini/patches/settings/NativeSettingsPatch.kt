/*
 * Copyright © 2026 Arvind Ji (Jigar Morphe)
 * https://github.com/official-Arvind/Jigar-Morphe
 * SPDX-License-Identifier: GPL-3.0-only
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.gemini.patches.settings

import app.gemini.patches.shared.Constants
import app.jigar.patches.universal.menuFlagPatch
import app.jigar.patches.universal.menuPatch
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.StringReference

private fun Method.loadsString(text: String): Boolean =
    implementation?.instructions?.any {
        ((it as? ReferenceInstruction)?.reference as? StringReference)?.string == text
    } == true

/**
 * Adds a 100% native AndroidX Preference row titled "Jigar Morphe" directly inside Gemini's
 * own Settings screen, inheriting the app's exact Material You theme and typography.
 */
val geminiNativeSettingsPatch = bytecodePatch(
    name = "Native Jigar Morphe settings (Gemini)",
    description = "Adds a native Jigar Morphe row inside Gemini Settings with live toggles for every unlocked feature group.",
) {
    compatibleWith(Constants.COMPATIBILITY_GEMINI)
    dependsOn(menuPatch, menuFlagPatch("app.jigar.menu.geminisettings"))
    execute {
        var injected = 0
        classDefForEach { def ->
            if (injected > 0) return@classDefForEach
            val isAceSettingsPeer = def.methods.any { it.loadsString(Constants.SETTINGS_ANCHOR_URL) }
            if (!isAceSettingsPeer) return@classDefForEach

            val fragmentField = def.fields.firstOrNull { f ->
                f.type.startsWith("L") && !f.type.startsWith("Ljava/") && !f.type.startsWith("Landroid/") &&
                    def.methods.any { m ->
                        m.parameterTypes == listOf("I") && m.returnType == "V" &&
                            m.implementation?.instructions?.any { ins ->
                                ((ins as? ReferenceInstruction)?.reference as? FieldReference)?.name == f.name
                            } == true
                    }
            } ?: return@classDefForEach

            val mutable = mutableClassDefBy(def)
            val loadPrefsMethod = mutable.methods.firstOrNull {
                it.parameterTypes == listOf("I") && it.returnType == "V" && it.implementation != null
            } ?: return@classDefForEach

            val instCount = loadPrefsMethod.implementation!!.instructions.count()
            val insertIndex = (instCount - 1).coerceAtLeast(0)
            loadPrefsMethod.addInstructions(
                insertIndex,
                """
                    iget-object v0, p0, ${def.type}->${fragmentField.name}:${fragmentField.type}
                    invoke-static {v0}, Lapp/jigar/extension/GeminiSettingsInjector;->inject(Ljava/lang/Object;)V
                """.trimIndent(),
            )
            injected++
        }

        if (injected == 0) {
            throw PatchException("Gemini: native settings peer not found")
        }
    }
}
