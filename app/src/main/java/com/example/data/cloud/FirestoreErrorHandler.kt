package com.example.data.cloud

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType {
    CREATE,
    UPDATE,
    DELETE,
    LIST,
    GET,
    WRITE
}

object FirestoreErrorHandler {
    private const val TAG = "FirestoreErrorHandler"

    fun logFirestoreError(
        error: Throwable,
        operationType: OperationType,
        path: String?,
        auth: FirebaseAuth?
    ) {
        val currentUser = auth?.currentUser
        val providerDataArray = JSONArray()
        currentUser?.providerData?.forEach { info ->
            providerDataArray.put(
                JSONObject().apply {
                    put("providerId", info.providerId)
                    put("displayName", info.displayName ?: JSONObject.NULL)
                    put("email", info.email ?: JSONObject.NULL)
                    put("photoUrl", info.photoUrl?.toString() ?: JSONObject.NULL)
                }
            )
        }

        val payload = JSONObject().apply {
            put("error", error.message ?: error.toString())
            put("operationType", operationType.name.lowercase())
            put("path", path ?: JSONObject.NULL)
            put(
                "authInfo",
                JSONObject().apply {
                    put("userId", currentUser?.uid ?: JSONObject.NULL)
                    put("email", currentUser?.email ?: JSONObject.NULL)
                    put("emailVerified", currentUser?.isEmailVerified ?: false)
                    put("isAnonymous", currentUser?.isAnonymous ?: false)
                    put("providerInfo", providerDataArray)
                }
            )
        }

        Log.e(TAG, "Firestore Error: $payload", error)
    }

    fun unwrapFirestoreException(error: Throwable): FirebaseFirestoreException? {
        var current: Throwable? = error
        while (current != null) {
            if (current is FirebaseFirestoreException) return current
            current = current.cause
        }
        return null
    }

    fun isPureCoroutineCancellation(error: Throwable): Boolean {
        return error is CancellationException && unwrapFirestoreException(error) == null
    }

    fun friendlyMessage(error: Throwable): String {
        val fsError = unwrapFirestoreException(error)
        return when (fsError?.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Access denied. Please sign in again with your Google account."
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                "Network unavailable. Changes will sync when you are back online."
            FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                "Your session expired. Please sign in again."
            FirebaseFirestoreException.Code.INVALID_ARGUMENT ->
                "Invalid data format. Please check your input values."
            else -> error.localizedMessage ?: "Cloud sync error occurred."
        }
    }
}
