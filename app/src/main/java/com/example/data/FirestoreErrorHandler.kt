package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

enum class OperationType {
    CREATE, UPDATE, DELETE, LIST, GET, WRITE
}

@Serializable
data class FirestoreErrorInfo(
    val error: String,
    val operationType: String,
    val path: String?,
    val authInfo: AuthDebugInfo
)

@Serializable
data class AuthDebugInfo(
    val userId: String?,
    val email: String?,
    val emailVerified: Boolean?,
    val isAnonymous: Boolean?,
    val tenantId: String?,
    val providerInfo: List<ProviderDebugInfo>
)

@Serializable
data class ProviderDebugInfo(
    val providerId: String,
    val displayName: String?,
    val email: String?,
    val photoUrl: String?
)

private val errorJson = Json { encodeDefaults = true }

fun handleFirestoreError(
    error: Throwable,
    operationType: OperationType,
    path: String?
): Nothing {
    val user = Firebase.auth.currentUser
    val errInfo = FirestoreErrorInfo(
        error = error.message ?: error.toString(),
        operationType = operationType.name.lowercase(),
        path = path,
        authInfo = AuthDebugInfo(
            userId = user?.uid,
            email = user?.email,
            emailVerified = user?.isEmailVerified,
            isAnonymous = user?.isAnonymous,
            tenantId = user?.tenantId,
            providerInfo = user?.providerData?.map { p ->
                ProviderDebugInfo(
                    providerId = p.providerId,
                    displayName = p.displayName,
                    email = p.email,
                    photoUrl = p.photoUrl?.toString()
                )
            } ?: emptyList()
        )
    )
    val serialized = errorJson.encodeToString(errInfo)
    Log.e("FirestoreError", serialized, error)
    throw IllegalStateException(serialized, error)
}
