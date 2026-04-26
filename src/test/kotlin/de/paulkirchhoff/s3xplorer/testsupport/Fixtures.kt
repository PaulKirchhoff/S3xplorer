package de.paulkirchhoff.s3xplorer.testsupport

import de.paulkirchhoff.s3xplorer.domain.model.ConnectionId
import de.paulkirchhoff.s3xplorer.domain.model.Credentials
import de.paulkirchhoff.s3xplorer.domain.model.CredentialsRef
import de.paulkirchhoff.s3xplorer.domain.model.Endpoint
import de.paulkirchhoff.s3xplorer.domain.model.SecretValue
import de.paulkirchhoff.s3xplorer.domain.model.StorageConnection

fun sampleConnection(
    id: String = "conn-1",
    displayName: String = "Test Ceph",
    endpointUrl: String = "https://ceph.example.com",
    region: String? = "us-east-1",
    pathStyle: Boolean = true,
    credentialsRef: String = id,
): StorageConnection = StorageConnection(
    id = ConnectionId(id),
    displayName = displayName,
    endpoint = Endpoint(endpointUrl),
    region = region,
    pathStyle = pathStyle,
    credentialsRef = CredentialsRef(credentialsRef),
)

fun sampleCredentials(
    accessKey: String = "AKIATEST",
    secretKey: String = "secret-value",
): Credentials = Credentials(
    accessKey = SecretValue(accessKey),
    secretKey = SecretValue(secretKey),
)
