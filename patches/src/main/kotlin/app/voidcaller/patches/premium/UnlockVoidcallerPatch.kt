package app.voidcaller.patches.premium

import app.jigar.patches.universal.addMenuFlag
import app.jigar.patches.universal.menuPatch
import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.resourcePatch
import app.voidcaller.patches.shared.Constants.COMPATIBILITY_VOIDCALLER
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode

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

private val lifetimePremiumMethods = setOf(
    "isPremium",
    "hasPremium",
    "isLifetime",
    "hasLifetime",
    "isPro",
    "hasPro",
    "isSubscribed",
    "isSubscriptionActive",
    "isEntitled",
    "hasEntitlement",
    "isAdsDisabled",
    "areAdsDisabled",
    "shouldShowPaywall",
    "isPaywallRequired",
)

@Suppress("unused")
val unlockVoidcallerPremiumPatch = bytecodePatch(
    name = "Unlock Voidcaller Premium",
    description = "Forces Voidcaller premium, lifetime, and billing entitlement checks to return active state.",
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

        val targetClasses = mutableListOf<String>()
        classDefForEach { classDef ->
            val type = classDef.type
            if (!type.startsWith("Lcom/voidware/voidcaller/")) return@classDefForEach
            val lower = type.lowercase()
            val isBillingClass = lower.contains("premium") ||
                lower.contains("billing") ||
                lower.contains("purchase") ||
                lower.contains("entitlement") ||
                lower.contains("subscription") ||
                lower.contains("paywall") ||
                lower.contains("donation")

            if (!isBillingClass) return@classDefForEach

            val hasTargetMethod = classDef.methods.any { method ->
                val nameLower = method.name.lowercase()
                val matchesName = method.name in lifetimePremiumMethods ||
                    nameLower.startsWith("ispremium") ||
                    nameLower.startsWith("haspremium") ||
                    nameLower.startsWith("islifetime") ||
                    nameLower.startsWith("haslifetime") ||
                    nameLower.startsWith("ispro") ||
                    nameLower.startsWith("haspro") ||
                    nameLower.startsWith("isentitled") ||
                    nameLower.startsWith("hasentitlement")
                matchesName && (method.returnType == "Z" || method.returnType == "V")
            }

            if (hasTargetMethod) targetClasses.add(type)
        }

        targetClasses.forEach { type ->
            val mutableClass = mutableClassDefBy(type)
            mutableClass.methods.forEach { method ->
                val impl = method.implementation ?: return@forEach
                val nameLower = method.name.lowercase()
                val isInvertiblePaywall = nameLower.contains("shouldshowpaywall") ||
                    nameLower.contains("ispaywallrequired")

                if (method.returnType == "Z" && (
                        method.name in lifetimePremiumMethods ||
                            nameLower.startsWith("ispremium") ||
                            nameLower.startsWith("haspremium") ||
                            nameLower.startsWith("islifetime") ||
                            nameLower.startsWith("haslifetime") ||
                            nameLower.startsWith("ispro") ||
                            nameLower.startsWith("haspro") ||
                            nameLower.startsWith("isentitled") ||
                            nameLower.startsWith("hasentitlement")
                    )
                ) {
                    val value = if (isInvertiblePaywall) "0x0" else "0x1"
                    method.addInstructions(
                        0,
                        """
                            const/4 v0, $value
                            return v0
                        """,
                    )
                } else if (method.returnType == "V" &&
                    (nameLower.contains("revokepremium") || nameLower.contains("clearpremium")) &&
                    impl.instructions.any { it.opcode != Opcode.RETURN_VOID }
                ) {
                    method.addInstructions(0, "return-void")
                }
            }
        }
    }
}
