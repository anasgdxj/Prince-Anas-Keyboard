package com.anasgdxj.princekeyboard.engine

import android.content.Context
import java.io.File
import java.security.MessageDigest

data class LegacyLatinImeDictionaryFiles(
    val primary: File,
    val secondary: File
)

/**
 * Installs the two original binary dictionaries into app-private storage.
 *
 * The payloads are verified by their original SHA-256 values and LatinIME
 * binary-format signature before they are made available to the mmap-based
 * native engine. No network access or shared-storage permission is required.
 */
object LegacyLatinImeDictionaryAssets {
    private data class DictionarySpec(
        val assetName: String,
        val installedName: String,
        val expectedSize: Long,
        val expectedSha256: String
    )

    private val specs = listOf(
        DictionarySpec(
            assetName = "dictionaries/raw_en_binary.dict",
            installedName = "latinime_raw_en_binary.dict",
            expectedSize = 469_463L,
            expectedSha256 = "125b9695260f5c48ea6554ee5a2292ee0c3ff36bf8edc55882a3e5a7903dce6c"
        ),
        DictionarySpec(
            assetName = "dictionaries/raw-en_en_binary.dict",
            installedName = "latinime_raw_dash_en_binary.dict",
            expectedSize = 777_747L,
            expectedSha256 = "45d8dba3ef4a08ed417b378ae1f0facb6452a2778c697aa006161fec0221b1d0"
        )
    )

    @Synchronized
    fun install(context: Context): LegacyLatinImeDictionaryFiles {
        val appContext = context.applicationContext
        val directory = File(appContext.filesDir, "latinime/dictionaries")
        check(directory.exists() || directory.mkdirs()) {
            "Unable to create private LatinIME dictionary directory"
        }

        val installed = specs.map { spec -> installOne(appContext, directory, spec) }
        return LegacyLatinImeDictionaryFiles(
            primary = installed[0],
            secondary = installed[1]
        )
    }

    private fun installOne(
        context: Context,
        directory: File,
        spec: DictionarySpec
    ): File {
        val destination = File(directory, spec.installedName)
        if (isVerified(destination, spec)) return destination

        val temporary = File(directory, "${spec.installedName}.tmp")
        if (temporary.exists()) check(temporary.delete()) {
            "Unable to remove an incomplete dictionary temporary file"
        }

        try {
            context.assets.open(spec.assetName).use { input ->
                temporary.outputStream().buffered().use { output ->
                    input.copyTo(output)
                }
            }

            check(isVerified(temporary, spec)) {
                "Dictionary verification failed for ${spec.assetName}"
            }

            if (destination.exists()) check(destination.delete()) {
                "Unable to replace an outdated dictionary file"
            }
            check(temporary.renameTo(destination)) {
                "Unable to atomically install ${spec.installedName}"
            }
            return destination
        } catch (error: Throwable) {
            temporary.delete()
            throw error
        }
    }

    private fun isVerified(file: File, spec: DictionarySpec): Boolean {
        if (!file.isFile || file.length() != spec.expectedSize) return false
        val signature = ByteArray(4)
        val signatureRead = runCatching {
            file.inputStream().use { it.read(signature) }
        }.getOrDefault(-1)
        if (signatureRead != signature.size) return false
        if (!signature.contentEquals(byteArrayOf(0x78, 0xB1.toByte(), 0x01, 0x00))) return false

        val actualHash = runCatching {
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().buffered().use { input ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    digest.update(buffer, 0, count)
                }
            }
            digest.digest().joinToString("") { byte -> "%02x".format(byte) }
        }.getOrDefault("")

        return actualHash == spec.expectedSha256
    }
}
