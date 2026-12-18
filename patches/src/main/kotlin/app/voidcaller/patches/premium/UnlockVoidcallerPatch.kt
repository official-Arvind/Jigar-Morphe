package app.voidcaller.patches.premium

import app.jigar.patches.universal.addMenuFlag
import app.jigar.patches.universal.menuPatch
import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.resourcePatch
import app.voidcaller.patches.shared.Constants.COMPATIBILITY_VOIDCALLER
import com.android.tools.smali.dexlib2.AccessFlags

private val isPremiumCheck = Fingerprint(
    definingClass = "Lcom/voidware/voidcaller/utils/PremiumManager;",
    returnType = "Z",
    parameters = listOf("Landroid/content/Context;"),
    custom = { method, _ -> AccessFlags.STATIC.isSet(method.accessFlags) },
)

private val revokePremiumCheck = Fingerprint(
    definingClass = "Lcom/voidware/voidcaller/utils/PremiumManager;",
    returnType = "V",
    parameters = listOf("Landroid/content/Context;"),
    custom = { method, _ -> AccessFlags.STATIC.isSet(method.accessFlags) },
)

private val autoRestoreRevoke = Fingerprint(
    strings = listOf("Auto-restore: No active purchases, revoking premium"),
)

private val noActivePurchasesRestore = Fingerprint(
    strings = listOf("No active purchases found during restore"),
)

private val voidcallerPremiumFlag = resourcePatch {
    execute {
        document("AndroidManifest.xml").use { it.addMenuFlag("app.jigar.menu.vcpremium") }
    }
}

@Suppress("unused")
val unlockVoidcallerPremiumPatch = bytecodePatch(
    name = "Unlock Voidcaller Premium",
    description = "Forces Voidcaller PremiumManager checks true and blocks auto-restore revocation of premium state.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_VOIDCALLER)
    dependsOn(menuPatch, voidcallerPremiumFlag)

    execute {
        isPremiumCheck.methodOrNull?.addInstructions(
            0,
            """
                const/4 v0, 0x1
                return v0
            """,
        )

        revokePremiumCheck.methodOrNull?.addInstructions(0, "return-void")

        autoRestoreRevoke.methodOrNull?.let { method ->
            if (method.returnType == "V") {
                method.addInstructions(0, "return-void")
            } else {
                method.addInstructions(
                    0,
                    """
                        sget-object v0, Lkotlin/Unit;->INSTANCE:Lkotlin/Unit;
                        return-object v0
                    """,
                )
            }
        }

        noActivePurchasesRestore.methodOrNull?.let { method ->
            if (method.returnType == "V") {
                method.addInstructions(0, "return-void")
            }
        }
    }
}
