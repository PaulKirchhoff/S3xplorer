package de.paulkirchhoff.s3xplorer.domain.model

data class Credentials(
    val accessKey: SecretValue,
    val secretKey: SecretValue,
)
