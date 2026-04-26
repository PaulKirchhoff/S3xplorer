package de.paulkirchhoff.s3xplorer.domain.model

@JvmInline
value class Endpoint(val url: String) {
    init {
        require(url.isNotBlank()) { "Endpoint URL must not be blank" }
        require(url.startsWith("http://") || url.startsWith("https://")) {
            "Endpoint URL must start with http:// or https://"
        }
    }

    val isHttps: Boolean get() = url.startsWith("https://")
}
