package com.codingplus.app.vault

import android.content.Context
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID

data class VaultItem(val id: String, val displayName: String, val size: Long, val modified: Long)

class VaultRepository(context: Context, private val crypto: VaultCrypto = VaultCrypto()) {
    private val directory = File(context.filesDir, "encrypted-vault").apply { mkdirs() }

    fun list(): List<VaultItem> = directory.listFiles()?.filter { it.isFile && it.extension == "cpv" }?.mapNotNull { dataFile ->
        val id = dataFile.nameWithoutExtension
        runCatching {
            val meta = ByteArrayOutputStream()
            crypto.decrypt(metadataFile(id), meta)
            val name = meta.toString(Charsets.UTF_8.name())
            VaultItem(id, name, dataFile.length(), dataFile.lastModified())
        }.getOrNull()
    }?.sortedByDescending { it.modified } ?: emptyList()

    fun importFile(source: File, displayName: String): VaultItem {
        require(source.isFile && source.canRead()) { "Source file cannot be read" }
        require(displayName.isNotBlank() && displayName.length <= 180) { "Invalid display name" }
        val id = UUID.randomUUID().toString()
        val target = itemFileForNewId(id)
        val meta = metadataFile(id)
        try {
            crypto.encrypt(FileInputStream(source), target)
            crypto.encrypt(ByteArrayInputStream(displayName.toByteArray(Charsets.UTF_8)), meta)
        } catch (e: Exception) {
            target.delete()
            meta.delete()
            throw e
        }
        return VaultItem(id, displayName, target.length(), target.lastModified())
    }

    fun exportTo(itemId: String, destination: File) {
        val source = itemFile(itemId)
        val temp = File(destination.parentFile, ".${destination.name}.decrypting")
        try {
            FileOutputStream(temp).use { crypto.decrypt(source, it) }
            if (destination.exists() && !destination.delete()) error("Cannot replace destination")
            check(temp.renameTo(destination)) { "Could not write exported file" }
        } finally { if (temp.exists()) temp.delete() }
    }

    fun delete(itemId: String) {
        val dataDeleted = itemFile(itemId).delete()
        val metaDeleted = metadataFile(itemId).let { !it.exists() || it.delete() }
        check(dataDeleted && metaDeleted) { "Could not delete vault item and metadata" }
    }

    private fun itemFileForNewId(id: String) = File(directory, "$id.cpv")

    private fun itemFile(id: String): File {
        require(id.matches(Regex("[a-f0-9-]{36}"))) { "Invalid vault identifier" }
        return itemFileForNewId(id).also { require(it.isFile) { "Vault item not found" } }
    }

    private fun metadataFile(id: String): File {
        require(id.matches(Regex("[a-f0-9-]{36}"))) { "Invalid vault identifier" }
        return File(directory, "$id.meta.cpv")
    }
}
