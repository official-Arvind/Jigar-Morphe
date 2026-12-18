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

private val voidcallerPremiumFlag = resourcePatch {
    execute {
        document("AndroidManifest.xml").use { it.addMenuFlag("app.jigar.menu.vcpremium") }
    }
}

@Suppress("unused")
val unlockVoidcallerPremiumPatch = bytecodePatch(
    name = "Unlock Voidcaller Premium",
    description = "Forces PremiumManager's client-side premium check to return true. Server-side AI and cloud features may still require auth.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_VOIDCALLER)
    dependsOn(menuPatch, voidcallerPremiumFlag)

    execute {
        isPremiumCheck.method.addInstructions(
            0,
            """
                const/4 v0, 0x1
                return v0
            """,
        )
    }
}
