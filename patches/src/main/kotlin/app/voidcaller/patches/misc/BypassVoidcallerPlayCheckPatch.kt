package app.voidcaller.patches.misc

import app.jigar.patches.universal.addMenuFlag
import app.jigar.patches.universal.menuPatch
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.resourcePatch
import app.voidcaller.patches.shared.Constants.COMPATIBILITY_VOIDCALLER
import com.android.tools.smali.dexlib2.Opcode

private val voidcallerPlayBypassFlag = resourcePatch {
    execute {
        document("AndroidManifest.xml").use { it.addMenuFlag("app.jigar.menu.vcplaybypass") }
    }
}

@Suppress("unused")
val bypassVoidcallerPlayCheckPatch = bytecodePatch(
    name = "Bypass Voidcaller Play check",
    description = "Neutralizes client-side installer package checks (getInstallerPackageName / getInstallSourceInfo) that trigger the Play Store gate.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_VOIDCALLER)
    dependsOn(menuPatch, voidcallerPlayBypassFlag)

    execute {
        classDefMutable.forEach { classDef ->
            if (!classDef.type.startsWith("Lcom/voidware/voidcaller/")) return@forEach
            classDef.methods.forEach { method ->
                val impl = method.implementation ?: return@forEach
                val instructions = impl.instructions
                for (i in instructions.size - 1 downTo 0) {
                    val insn = instructions[i]
                    if (insn.opcode == Opcode.INVOKE_VIRTUAL || insn.opcode == Opcode.INVOKE_INTERFACE) {
                        val ref = insn.toString()
                        if (ref.contains("getInstallerPackageName") || ref.contains("getInstallSourceInfo")) {
                            method.addInstructions(
                                i + 1,
                                """
                                    const-string v0, "com.android.vending"
                                    move-result-object v0
                                """,
                            )
                        }
                    }
                }
            }
        }
    }
}
