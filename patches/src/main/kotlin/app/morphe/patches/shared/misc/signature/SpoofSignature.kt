/*
 * Copyright © 2026 hxreborn
 * https://github.com/hxreborn/morphe-patches
 * SPDX-License-Identifier: GPL-3.0-only
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */
package app.morphe.patches.shared.misc.signature

import app.morphe.patcher.PackageMetadata
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.packageMetadata
import app.morphe.patcher.util.getReference
import app.morphe.patcher.util.proxy.mutableTypes.MutableClass
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.morphe.patches.all.misc.fix.spoofsignature.isCertMaybeInauthentic
import app.morphe.patches.shared.compat.AppCompatibilities
import app.morphe.util.NoCertificateException
import app.morphe.util.getEndEntityCertificate
import app.morphe.util.indexOfFirstStringInstructionOrThrow
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.StringReference
import java.security.MessageDigest
import java.security.cert.X509Certificate
import java.util.Base64

internal const val SPOOF_SIGNATURE_CLASS = "Lapp/hxreborn/extension/shared/signature/SpoofSignature;"

private const val ANDROID_APPLICATION_CLASS = "Landroid/app/Application;"
private const val PACKAGE_NAME_PLACEHOLDER = "<package-name>"
private const val CERTIFICATE_PLACEHOLDER = "<certificate>"

internal fun spoofSignature(
    applicationClass: String,
    hostClass: String = SPOOF_SIGNATURE_CLASS,
) {
    val certificate = packageMetadata.stockSigningCertificate()

    mutableClassDefBy(SPOOF_SIGNATURE_CLASS)
        .methods.single { it.name == "<clinit>" }
        .apply {
            // BOS: idempotent. The patcher can execute this shared dependency
            // more than once in one session (e.g. AliExpress reward patches
            // each depend on Spoof signature, which may also be selected
            // explicitly). The first run replaces the placeholders, so a
            // later run must recognise the already-written values instead
            // of failing on the missing placeholder.
            replacePlaceholder(PACKAGE_NAME_PLACEHOLDER, packageMetadata.packageName)
            replacePlaceholder(
                CERTIFICATE_PLACEHOLDER,
                Base64.getEncoder().encodeToString(certificate.encoded),
            )
        }

    val root = applicationRoot(applicationClass)
    if (root.type != hostClass) {
        root.setSuperClass(hostClass)
    }
}

internal fun X509Certificate.digest(algorithm: String): ByteArray = MessageDigest.getInstance(algorithm).digest(encoded)

internal fun PackageMetadata.stockSigningCertificate(): X509Certificate {
    val v3Signer = if (signingCertificates.values.all(List<X509Certificate>::isEmpty)) readV3Signer() else null
    val certificate = v3Signer?.let { it.lineage.firstOrNull() ?: it.certificate } ?: try {
        getEndEntityCertificate(signingCertificates)
    } catch (ex: NoCertificateException) {
        throw PatchException("The app being patched is not signed", ex)
    }

    if (isCertMaybeInauthentic(certificate)) {
        throw PatchException(
            "The app being patched was re-signed and no longer carries the developer certificate. " +
                "Patch a stock APK instead.",
        )
    }

    val declaredSha256 = declaredSignatures(packageName)
    if (declaredSha256.isNotEmpty()) {
        val signerCertificates = listOf(certificate) + v3Signer?.let { listOf(it.certificate) + it.lineage }.orEmpty()
        val signerSha256 = signerCertificates.map { signer ->
            signer.digest("SHA-256").toHexString()
        }
        val certificateSha256 = signerSha256.first()
        if (signerSha256.none { it in declaredSha256 }) {
            throw PatchException(
                "The app being patched is not signed with the $packageName developer certificate " +
                    "($certificateSha256). Patch a stock APK instead.",
            )
        }
    }

    return certificate
}

private fun declaredSignatures(packageName: String): Set<String> =
    AppCompatibilities::class.java.methods
        .filter { it.returnType == Compatibility::class.java && it.parameterTypes.isEmpty() }
        .map { it.invoke(AppCompatibilities) as Compatibility }
        .filter { it.packageName == packageName }
        .flatMap { it.signatures.orEmpty() }
        .toSet()

private fun MutableMethod.replacePlaceholder(placeholder: String, value: String) {
    val strings = instructions.mapNotNull { it.getReference<StringReference>()?.string }
    if (placeholder !in strings) {
        if (value in strings) return
        throw PatchException(
            "Could not find string instruction: '$placeholder' in $SPOOF_SIGNATURE_CLASS <clinit>, " +
                "and the expected value is not present either",
        )
    }
    replaceString(placeholder, value)
}

internal fun MutableMethod.replaceString(placeholder: String, value: String) {
    val index = indexOfFirstStringInstructionOrThrow(placeholder)
    val register = getInstruction<OneRegisterInstruction>(index).registerA

    replaceInstruction(index, "const-string v$register, \"$value\"")
}

private fun applicationRoot(applicationClass: String): MutableClass {
    var classDef = mutableClassDefBy(applicationClass)
    val walked = mutableSetOf(classDef.type)

    while (classDef.superclass != ANDROID_APPLICATION_CLASS) {
        val superclass = classDef.superclass
            ?: throw PatchException("Application hierarchy ended before android.app.Application")
        if (!walked.add(superclass)) {
            throw PatchException("Application hierarchy loops at $superclass")
        }
        classDef = mutableClassDefBy(superclass)
    }

    // BOS: on a repeat run the walk ends at the spoof host class itself,
    // which already extends android.app.Application. That is the applied
    // state, not an error; the caller leaves its superclass untouched.
    return classDef
}
