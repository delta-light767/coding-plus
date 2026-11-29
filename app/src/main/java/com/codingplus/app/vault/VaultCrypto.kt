package com.codingplus.app.vault

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.*
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * AES-256-GCM encrypted local file storage.
 * The Android Keystore key is non-exportable. Each file gets a fresh random IV.
 * Header: 4-byte magic, 1-byte version, 12-byte IV, then authenticated ciphertext.
 */
class VaultCrypto {
    private val alias = "coding_plus_vault_master_v1"
    private val magic = byteArrayOf(0x43, 0x50, 0x56, 0x31) // CPV1
    private val ivLength = 12
    private val tagBits = 128

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(alias, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(
            alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        ).setKeySize(256)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)
            .build())
        return generator.generateKey()
    }

    fun encrypt(input: InputStream, destination: File) {
        destination.parentFile?.mkdirs()
        val temp = File(destination.parentFile, ".${destination.name}.part")
        try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key())
            DataOutputStream(BufferedOutputStream(FileOutputStream(temp))).use { header ->
                header.write(magic)
                header.writeByte(1)
                header.write(cipher.iv)
                val encrypted = CipherOutputStream(NonClosingOutputStream(header), cipher)
                input.use { src -> src.copyTo(encrypted, DEFAULT_BUFFER_SIZE) }
                encrypted.close()
            }
            if (destination.exists() && !destination.delete()) error("Cannot replace vault item")
            check(temp.renameTo(destination)) { "Could not commit encrypted file" }
        } finally { if (temp.exists()) temp.delete() }
    }

    fun decrypt(source: File, output: OutputStream) {
        DataInputStream(BufferedInputStream(FileInputStream(source))).use { header ->
            val actualMagic = ByteArray(4).also(header::readFully)
            require(actualMagic.contentEquals(magic)) { "Not a CODING PLUS vault file" }
            require(header.readUnsignedByte() == 1) { "Unsupported vault format" }
            val iv = ByteArray(ivLength).also(header::readFully)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(tagBits, iv))
            CipherInputStream(NonClosingInputStream(header), cipher).use { decrypted ->
                decrypted.copyTo(output, DEFAULT_BUFFER_SIZE)
                output.flush()
            }
        }
    }

    fun deleteKey() {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        if (ks.containsAlias(alias)) ks.deleteEntry(alias)
    }

    private class NonClosingOutputStream(out: OutputStream) : FilterOutputStream(out) {
        override fun close() { flush() }
    }
    private class NonClosingInputStream(input: InputStream) : FilterInputStream(input) {
        override fun close() { /* caller owns the enclosing stream */ }
    }

    companion object { private const val DEFAULT_BUFFER_SIZE = 64 * 1024 }
}
