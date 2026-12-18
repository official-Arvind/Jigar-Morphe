package app.voidcaller.patches.misc

import app.jigar.patches.universal.addMenuFlag
import app.jigar.patches.universal.menuPatch
import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.resourcePatch
import app.voidcaller.patches.shared.Constants.COMPATIBILITY_VOIDCALLER

private val initializeLicenseCheckFingerprint = Fingerprint(
    definingClass = "Lcom/pairip/licensecheck/LicenseClient;",
    custom = { method, _ -> method.name == "initializeLicenseCheck" },
)

private val checkLicenseFingerprint = Fingerprint(
    definingClass = "Lcom/pairip/licensecheck/LicenseClient;",
    custom = { method, _ -> method.name == "checkLicense" },
)

private val performLocalInstallerCheckFingerprint = Fingerprint(
    definingClass = "Lcom/pairip/licensecheck/LicenseClient;",
    custom = { method, _ -> method.name == "performLocalInstallerCheck" },
)

private val showErrorDialogFingerprint = Fingerprint(
    definingClass = "Lcom/pairip/licensecheck/LicenseActivity;",
    custom = { method, _ -> method.name == "showErrorDialogAndCloseApp" || method.name == "showPaywallAndCloseApp" },
)

private val voidcallerPlayBypassFlag = resourcePatch {
    execute {
        document("AndroidManifest.xml").use { it.addMenuFlag("app.jigar.menu.vcplaybypass") }
    }
}

@Suppress("unused")
val bypassVoidcallerPlayCheckPatch = bytecodePatch(
    name = "Bypass Voidcaller Play check",
    description = "Neutralizes PairIP licensecheck (LicenseClient / LicenseActivity) that triggers the Google Play gate.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_VOIDCALLER)
    dependsOn(menuPatch, voidcallerPlayBypassFlag)

    execute {
        listOf(
            initializeLicenseCheckFingerprint,
            checkLicenseFingerprint,
            performLocalInstallerCheckFingerprint,
            showErrorDialogFingerprint,
        ).forEach { fp ->
            fp.methodOrNull?.let { method ->
                when (method.returnType) {
                    "V" -> method.addInstructions(0, "return-void")
                    "Z" -> method.addInstructions(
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
}
