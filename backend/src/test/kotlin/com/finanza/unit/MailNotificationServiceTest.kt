package com.finanza.unit

import com.finanza.common.exception.BusinessRuleException
import com.finanza.config.FinanzaProperties
import com.finanza.notification.service.MailNotificationService
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import jakarta.mail.Session
import jakarta.mail.internet.MimeMessage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.ObjectProvider
import org.springframework.mail.javamail.JavaMailSender
import java.util.Properties

class MailNotificationServiceTest {

    @Test
    fun `should send HTML OTP email using smtpUsername as default From address`() {
        val mailSender = mockk<JavaMailSender>(relaxed = true)
        val provider = mockk<ObjectProvider<JavaMailSender>>()
        val mimeMessage = MimeMessage(Session.getInstance(Properties()))
        every { provider.ifAvailable } returns mailSender
        every { mailSender.createMimeMessage() } returns mimeMessage

        val service = MailNotificationService(
            mailSenderProvider = provider,
            properties = FinanzaProperties(
                mail = FinanzaProperties.MailProps(enabled = true, from = "FINANZA <noreply@finanza.pe>")
            ),
            smtpUsername = "miapp@gmail.com"
        )

        service.sendPasswordResetCode("usuario@hotmail.com", "Anthony Villalta", "482910")

        verify(exactly = 1) { mailSender.send(mimeMessage) }
        assertTrue(mimeMessage.from.first().toString().contains("miapp@gmail.com"))
        assertEquals("usuario@hotmail.com", mimeMessage.allRecipients.first().toString())
        assertTrue(mimeMessage.subject.contains("restablecer", ignoreCase = true))
    }

    @Test
    fun `should reject placeholder MAIL_USERNAME when mail is enabled`() {
        val mailSender = mockk<JavaMailSender>(relaxed = true)
        val provider = mockk<ObjectProvider<JavaMailSender>>()
        every { provider.ifAvailable } returns mailSender

        val service = MailNotificationService(
            mailSenderProvider = provider,
            properties = FinanzaProperties(mail = FinanzaProperties.MailProps(enabled = true)),
            smtpUsername = "[EMAIL_ADDRESS]"
        )

        assertThrows(BusinessRuleException::class.java) {
            service.sendPasswordResetCode("usuario@hotmail.com", "Anthony", "123456")
        }
        verify(exactly = 0) { mailSender.send(any<MimeMessage>()) }
    }

    @Test
    fun `should skip sending when mail enabled flag is false`() {
        val provider = mockk<ObjectProvider<JavaMailSender>>()
        val service = MailNotificationService(
            mailSenderProvider = provider,
            properties = FinanzaProperties(mail = FinanzaProperties.MailProps(enabled = false)),
            smtpUsername = ""
        )

        service.sendPasswordResetCode("usuario@hotmail.com", "Anthony", "123456")
        verify(exactly = 0) { provider.ifAvailable }
    }

    @Test
    fun `should use verified MAIL_FROM instead of Brevo relay login`() {
        val mailSender = mockk<JavaMailSender>(relaxed = true)
        val provider = mockk<ObjectProvider<JavaMailSender>>()
        val mimeMessage = MimeMessage(Session.getInstance(Properties()))
        every { provider.ifAvailable } returns mailSender
        every { mailSender.createMimeMessage() } returns mimeMessage

        val service = MailNotificationService(
            mailSenderProvider = provider,
            properties = FinanzaProperties(
                mail = FinanzaProperties.MailProps(
                    enabled = true,
                    from = "FINANZA <anthony.villalta@hotmail.com>"
                )
            ),
            smtpUsername = "demo12345@smtp-brevo.com",
            smtpHost = "smtp-relay.brevo.com"
        )

        service.sendPasswordResetCode("anthony.villalta@hotmail.com", "Anthony Villalta", "739104")

        verify(exactly = 1) { mailSender.send(mimeMessage) }
        assertTrue(mimeMessage.from.first().toString().contains("anthony.villalta@hotmail.com"))
        assertTrue(!mimeMessage.from.first().toString().contains("smtp-brevo.com"))
    }

    @Test
    fun `should reject Brevo relay login when MAIL_FROM is still placeholder`() {
        val mailSender = mockk<JavaMailSender>(relaxed = true)
        val provider = mockk<ObjectProvider<JavaMailSender>>()
        every { provider.ifAvailable } returns mailSender

        val service = MailNotificationService(
            mailSenderProvider = provider,
            properties = FinanzaProperties(
                mail = FinanzaProperties.MailProps(enabled = true, from = "FINANZA <noreply@finanza.pe>")
            ),
            smtpUsername = "demo12345@smtp-brevo.com",
            smtpHost = "smtp-relay.brevo.com"
        )

        assertThrows(BusinessRuleException::class.java) {
            service.sendPasswordResetCode("anthony.villalta@hotmail.com", "Anthony Villalta", "739104")
        }
        verify(exactly = 0) { mailSender.send(any<MimeMessage>()) }
    }
}
