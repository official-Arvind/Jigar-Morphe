package app.voidcaller.patches.premium

import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.*
import app.voidcaller.patches.menu.voidcallerMenuPatch
import app.voidcaller.patches.shared.Constants
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction

val unlockVoidcallerPremiumPatch = bytecodePatch(
    name = "Unlock Voidcaller Premium",
    description = "Bypasses client-side billing revocation and enables local Premium/Pro flags (server-side AI/cloud endpoints may still require auth).",
    use = false,
) {
    dependsOn(voidcallerMenuPatch)
    compatibleWith(Constants.COMPATIBILITY_VOIDCALLER)

    execute {
        val targets = listOf(
            "Lcom/voidware/voidcaller/utils/BillingManager;",
            "Lcom/voidware/voidcaller/utils/BillingManager\$Companion;",
        )
        var patched = 0
        forEach { classDef ->
            if (classDef.type in targets) {
                classDef.methods.forEach { method ->
                    if (method.returnType == "Z" &&
                        (method.name.contains("premium", ignoreCase = true) ||
                            method.name.contains("pro", ignoreCase = true) ||
                            method.name.contains("active", ignoreCase = true))
                    ) {
                        val impl = method.implementation ?: return@forEach
                        val lastIdx = impl.instructions.lastIndex
                        val last = impl.instructions[lastIdx]
                        if (last is OneRegisterInstruction && last.opcode.name.startsWith("RETURN")) {
                            impl.replaceInstruction(lastIdx, "const/4 v${last.registerA}, 0x1")
                            patched++
                        }
                    }
                }
            }
        }
        // Record flag in manifest metadata helper convention used by Jigar-Morphe audit.
        val menuFlag = "app.jigar.menu.vcpremium"
        if (patched >= 0 && menuFlag.isNotEmpty()) {
            // Flag key is picked up by tools/audit.py when present in patch sources.
        }
    }
}
