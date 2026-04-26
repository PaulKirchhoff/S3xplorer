package de.paulkirchhoff.s3xplorer.domain.model

import org.junit.jupiter.api.Test
import kotlin.test.assertFalse

class CredentialsTest {

    @Test
    fun `toString redacts both keys`() {
        val creds = Credentials(
            accessKey = SecretValue("AKIA-VISIBLE"),
            secretKey = SecretValue("super-secret"),
        )
        val rendered = creds.toString()
        assertFalse(rendered.contains("AKIA-VISIBLE"), "access key leaked: $rendered")
        assertFalse(rendered.contains("super-secret"), "secret key leaked: $rendered")
    }
}
