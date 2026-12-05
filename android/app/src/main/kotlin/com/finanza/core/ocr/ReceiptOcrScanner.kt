package com.finanza.core.ocr

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Escáner OCR 100% on-device (Google ML Kit Latin) para leer capturas de Yape/Plin/Bancos y boletas
 * sin depender de servidores externos ni claves de API.
 */
object ReceiptOcrScanner {

    suspend fun scanUri(context: Context, uri: Uri): Result<ParsedReceiptData> =
        suspendCancellableCoroutine { cont ->
            runCatching {
                val image = InputImage.fromFilePath(context, uri)
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                recognizer.process(image)
                    .addOnSuccessListener { visionText ->
                        recognizer.close()
                        val raw = visionText.text
                        if (raw.isBlank()) {
                            if (cont.isActive) {
                                cont.resume(Result.failure(IllegalStateException("No se detectó texto legible en la imagen")))
                            }
                        } else {
                            if (cont.isActive) {
                                cont.resume(Result.success(ReceiptOcrParser.parse(raw)))
                            }
                        }
                    }
                    .addOnFailureListener { ex ->
                        recognizer.close()
                        if (cont.isActive) cont.resume(Result.failure(ex))
                    }
            }.onFailure { ex ->
                if (cont.isActive) cont.resume(Result.failure(ex))
            }
        }
}
