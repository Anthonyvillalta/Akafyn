package com.finanza.transaction.service

import com.finanza.common.exception.BusinessRuleException
import com.finanza.common.exception.ResourceNotFoundException
import com.finanza.config.FinanzaProperties
import org.springframework.core.io.Resource
import org.springframework.core.io.UrlResource
import org.springframework.stereotype.Service
import org.springframework.web.multipart.MultipartFile
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardCopyOption
import java.util.UUID

data class StoredReceipt(
    val relativePath: String,
    val mimeType: String
)

/**
 * Almacenamiento seguro de comprobantes con validación estricta de MIME y prevención de Path Traversal.
 */
@Service
class ReceiptStorageService(
    private val properties: FinanzaProperties
) {

    companion object {
        private val ALLOWED_MIME_EXTENSIONS = mapOf(
            "image/jpeg" to "jpg",
            "image/png" to "png",
            "image/webp" to "webp",
            "application/pdf" to "pdf"
        )
    }

    private fun rootPath(): Path =
        Paths.get(properties.storage.receiptsDir).toAbsolutePath().normalize()

    fun store(userId: Long, transactionId: Long, file: MultipartFile): StoredReceipt {
        if (file.isEmpty) {
            throw BusinessRuleException("El archivo del comprobante está vacío")
        }
        val contentType = file.contentType?.lowercase()?.trim()
            ?: throw BusinessRuleException("No se pudo determinar el tipo de archivo del comprobante")
        val ext = ALLOWED_MIME_EXTENSIONS[contentType]
            ?: throw BusinessRuleException("Formato de comprobante no permitido. Usa JPG, PNG, WEBP o PDF")

        val baseDir = rootPath()
        val userDir = baseDir.resolve("user_$userId").normalize()
        if (!userDir.startsWith(baseDir)) {
            throw BusinessRuleException("Ruta de almacenamiento inválida")
        }
        Files.createDirectories(userDir)

        val filename = "tx_${transactionId}_${UUID.randomUUID()}.$ext"
        val target = userDir.resolve(filename).normalize()
        if (!target.startsWith(userDir)) {
            throw BusinessRuleException("Nombre de archivo inválido")
        }

        file.inputStream.use { input ->
            Files.copy(input, target, StandardCopyOption.REPLACE_EXISTING)
        }

        val relative = baseDir.relativize(target).toString().replace("\\", "/")
        return StoredReceipt(relativePath = relative, mimeType = contentType)
    }

    fun load(relativePath: String): Resource {
        val baseDir = rootPath()
        val resolved = baseDir.resolve(relativePath).normalize()
        if (!resolved.startsWith(baseDir) || !Files.exists(resolved)) {
            throw ResourceNotFoundException("Comprobante no encontrado")
        }
        return UrlResource(resolved.toUri())
    }
}
