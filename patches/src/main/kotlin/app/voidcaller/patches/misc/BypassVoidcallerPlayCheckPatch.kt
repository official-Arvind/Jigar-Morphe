package app.voidcaller.patches.misc

import app.jigar.patches.universal.addMenuFlag
import app.jigar.patches.universal.menuPatch
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.resourcePatch
import app.voidcaller.patches.shared.Constants.COMPATIBILITY_VOIDCALLER
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction

private val voidcallerPlayBypassFlag = resourcePatch {
    execute {
        document("AndroidManifest.xml").use { it.addMenuFlag("app.jigar.menu.vcplaybypass") }
    }
}

@Suppress("unused")
val bypassVoidcallerPlayCheckPatch = bytecodePatch(
    name = "Bypass Voidcaller Play check",
    description = "Spoofs getInstallerPackageName return values to com.android.vending in Voidcaller classes.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_VOIDCALLER)
    dependsOn(menuPatch, voidcallerPlayBypassFlag)

    execute {
        val targetClasses = mutableListOf<String>()
        classDefForEach { classDef ->
            if (!classDef.type.startsWith("Lcom/voidware/voidcaller/")) return@classDefForEach
            val hasHit = classDef.methods.any { method ->
                val insns = method.implementation?.instructions ?: return@any false
                insns.any { insn ->
                    (insn.opcode == Opcode.INVOKE_VIRTUAL || insn.opcode == Opcode.INVOKE_INTERFACE) &&
                        insn.toString().contains("getInstallerPackageName")
                }
            }
            if (hasHit) targetClasses.add(classDef.type)
        }

        targetClasses.forEach { type ->
            val mutableClass = mutableClassDefBy(type)
            mutableClass.methods.forEach { method ->
                val impl = method.implementation ?: return@forEach
                val insns = impl.instructions.toList()
                for (i in insns.size - 2 downTo 0) {
                    val insn = insns[i]
                    if ((insn.opcode == Opcode.INVOKE_VIRTUAL || insn.opcode == Opcode.INVOKE_INTERFACE) &&
                        insn.toString().contains("getInstallerPackageName")
                    ) {
                        val next = method.getInstruction(i + 1)
                        if (next.opcode == Opcode.MOVE_RESULT_OBJECT && next is OneRegisterInstruction) {
                            val reg = next.registerA
                            method.replaceInstruction(i + 1, "const-string v$reg, \"com.android.vending\"")
                        }
                    }
                }
            }
        }
    }
}
