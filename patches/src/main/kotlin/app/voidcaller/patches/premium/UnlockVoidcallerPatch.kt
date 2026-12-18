package app.voidcaller.patches.premium

import app.jigar.patches.universal.menuPatch
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.classDef
import app.voidcaller.patches.menu.voidcallerPremiumFlagPatch
import app.voidcaller.patches.shared.Constants.COMPATIBILITY_VOIDCALLER

@Suppress("unused")
val unlockVoidcallerPremiumPatch = bytecodePatch(
    name = "Enable premium features (Voidcaller)",
    description = "Forces BillingManager companion boolean checks to return true for local Voidcaller premium UI.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_VOIDCALLER)
    dependsOn(menuPatch, voidcallerPremiumFlagPatch)

    execute {
        val billingCompanion = classDef("Lcom/voidware/voidcaller/utils/BillingManager\$Companion;")
        billingCompanion?.methods?.forEach { method ->
            if (method.returnType == "Z" && method.parameterTypes.isEmpty()) {
                method.addInstructions(
                    0,
                    """
                        const/4 v0, 0x1
                        return v0
                    """,
                )
            }
        }
    }
}
