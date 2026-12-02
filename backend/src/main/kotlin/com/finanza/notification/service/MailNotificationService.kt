package com.finanza.notification.service

import com.finanza.common.exception.BusinessRuleException
import com.finanza.config.FinanzaProperties
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.ObjectProvider
import org.springframework.beans.factory.annotation.Value
import org.springframework.core.io.ClassPathResource
import org.springframework.mail.MailException
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.mail.javamail.MimeMessageHelper
import org.springframework.stereotype.Service
import java.nio.charset.StandardCharsets

/**
 * Servicio de correo transaccional con Spring Mail.
 * Nunca escribe códigos OTP, tokens ni contraseñas en logs.
 */
@Service
class MailNotificationService(
    private val mailSenderProvider: ObjectProvider<JavaMailSender>,
    private val properties: FinanzaProperties,
    @Value("\${spring.mail.username:}")
    private val smtpUsername: String = "",
    @Value("\${spring.mail.host:}")
    private val smtpHost: String = ""
) {

    private val log = LoggerFactory.getLogger(MailNotificationService::class.java)

    fun sendPasswordResetCode(recipientEmail: String, fullName: String, otpCode: String) {
        if (!properties.mail.enabled) {
            log.info("Envío SMTP desactivado; solicitud de recuperación procesada para {}", maskEmail(recipientEmail))
            return
        }

        val sender = mailSenderProvider.ifAvailable
        if (sender == null) {
            log.warn("JavaMailSender no disponible; no se pudo enviar correo de recuperación a {}", maskEmail(recipientEmail))
            throw BusinessRuleException("El servicio de correo electrónico no está disponible en el servidor")
        }

        if (smtpUsername.isBlank() || smtpUsername.contains("EMAIL_ADDRESS", ignoreCase = true) || !smtpUsername.contains("@")) {
            log.error("Configuración SMTP incompleta: define MAIL_USERNAME con una dirección de correo válida")
            throw BusinessRuleException("El correo remitente SMTP del servidor aún no está configurado")
        }

        val template = loadTemplate("templates/mail/password-reset-code.html")
            .replace("{{FULL_NAME}}", escapeHtml(fullName))
            .replace("{{OTP_CODE}}", escapeHtml(otpCode))

        val effectiveFrom = resolveFromAddress()

        try {
            val message = sender.createMimeMessage()
            val helper = MimeMessageHelper(message, true, StandardCharsets.UTF_8.name())
            helper.setFrom(effectiveFrom)
            helper.setTo(recipientEmail)
            helper.setSubject("FINANZA - Código para restablecer tu contraseña")
            helper.setText(template, true)

            sender.send(message)
            log.info(
                "Correo de recuperación enviado correctamente a {} vía {}",
                maskEmail(recipientEmail),
                smtpHost.ifBlank { "smtp" }
            )
        } catch (ex: MailException) {
            log.error(
                "Error SMTP ({}) enviando código de recuperación a {}: {}",
                smtpHost.ifBlank { "smtp" },
                maskEmail(recipientEmail),
                ex.mostSpecificCause.message
            )
            throw BusinessRuleException("No se pudo enviar el correo de recuperación. Verifica la configuración SMTP.")
        }
    }

    fun sendHtmlEmail(recipientEmail: String, subject: String, htmlBody: String) {
        if (!properties.mail.enabled) return
        val sender = mailSenderProvider.ifAvailable ?: return
        if (smtpUsername.isBlank() || smtpUsername.contains("EMAIL_ADDRESS", ignoreCase = true) || !smtpUsername.contains("@")) {
            log.warn("Omitiendo envío de correo '{}' porque MAIL_USERNAME no está configurado", subject)
            return
        }

        try {
            val message = sender.createMimeMessage()
            val helper = MimeMessageHelper(message, true, StandardCharsets.UTF_8.name())
            helper.setFrom(resolveFromAddress())
            helper.setTo(recipientEmail)
            helper.setSubject(subject)
            helper.setText(htmlBody, true)
            sender.send(message)
            log.info("Correo '{}' enviado a {} vía {}", subject, maskEmail(recipientEmail), smtpHost.ifBlank { "smtp" })
        } catch (ex: MailException) {
            log.error(
                "Error SMTP ({}) enviando correo '{}' a {}: {}",
                smtpHost.ifBlank { "smtp" },
                subject,
                maskEmail(recipientEmail),
                ex.mostSpecificCause.message
            )
        }
    }

    private fun isRelayLogin(username: String): Boolean =
        username.endsWith("@smtp-brevo.com", ignoreCase = true)

    private fun resolveFromAddress(): String {
        val configured = properties.mail.from.trim()
        val isPlaceholder = configured.isBlank() || configured.contains("noreply@finanza.pe", ignoreCase = true)
        if (!isPlaceholder) {
            return configured
        }
        if (isRelayLogin(smtpUsername)) {
            log.error("Configuración SMTP incompleta para relay Brevo: define MAIL_FROM (finanza.mail.from) con tu remitente verificado en Brevo")
            throw BusinessRuleException("Falta configurar el correo remitente verificado (MAIL_FROM) en el servidor.")
        }
        if (smtpUsername.isNotBlank() && smtpUsername.contains("@")) {
            return "FINANZA <$smtpUsername>"
        }
        return configured
    }

    private fun loadTemplate(path: String): String =
        ClassPathResource(path).inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }

    private fun maskEmail(email: String): String {
        val parts = email.split("@")
        if (parts.size != 2 || parts[0].isEmpty()) return "***"
        return "${parts[0].first()}***@${parts[1]}"
    }

    private fun escapeHtml(raw: String): String = raw
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;")
}
