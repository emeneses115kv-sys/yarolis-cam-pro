package com.example.ui.cloud

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.example.ui.camera.AspectRatioMode
import com.example.ui.camera.CameraUiState
import com.example.ui.camera.EditorAdjustments
import com.example.ui.camera.FilterPreset
import com.example.ui.camera.PhotoResolution
import com.example.ui.camera.TimerMode
import com.example.ui.camera.VideoResolution
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = Firebase.auth.currentUser
    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

@Keep
@IgnoreExtraProperties
data class CloudPreset(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val filterPreset: String = FilterPreset.ORIGINAL.name,
    val brightness: Double = 0.0,
    val contrast: Double = 1.0,
    val saturation: Double = 1.0,
    val warmth: Double = 0.0,
    val vignette: Double = 0.0,
    val iso: Long = 100L,
    val wbKelvin: Long = 5500L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolveFilterPreset(): FilterPreset =
        FilterPreset.entries.firstOrNull { it.name == filterPreset } ?: FilterPreset.ORIGINAL
}

@Keep
@IgnoreExtraProperties
data class CloudPreferences(
    @DocumentId val id: String = "",
    val userId: String = "",
    val gridEnabled: Boolean = true,
    val hevcEnabled: Boolean = true,
    val hrMotorEnabled: Boolean = true,
    val mirrorSelfie: Boolean = false,
    val histogramEnabled: Boolean = false,
    val cleanViewfinder: Boolean = false,
    val aspectRatio: String = AspectRatioMode.RATIO_4_3.name,
    val timerMode: String = TimerMode.OFF.name,
    val photoResolution: String = PhotoResolution.UHD_4K.name,
    val videoResolution: String = VideoResolution.UHD_60.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolveAspectRatio(): AspectRatioMode =
        AspectRatioMode.entries.firstOrNull { it.name == aspectRatio } ?: AspectRatioMode.RATIO_4_3

    fun resolveTimerMode(): TimerMode =
        TimerMode.entries.firstOrNull { it.name == timerMode } ?: TimerMode.OFF

    fun resolvePhotoResolution(): PhotoResolution =
        PhotoResolution.entries.firstOrNull { it.name == photoResolution } ?: PhotoResolution.UHD_4K

    fun resolveVideoResolution(): VideoResolution =
        VideoResolution.entries.firstOrNull { it.name == videoResolution } ?: VideoResolution.UHD_60
}

class CloudSyncRepository(private val db: FirebaseFirestore) {

    // Always resolve the provisioned named database ID (never parameterless getInstance())
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) {
            "User must be signed in with Google before accessing Firestore."
        }
        return uid
    }

    fun observePresets(): Flow<List<CloudPreset>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/presets"
        emitAll(
            db.collection("users").document(uid).collection("presets")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudPreset::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun savePreset(
        name: String,
        adjustments: EditorAdjustments,
        iso: Int,
        wbKelvin: Int
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/presets"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            require(cleanName.length in 1..50) {
                "El nombre del preset debe tener entre 1 y 50 caracteres."
            }
            val docRef = db.collection("users").document(uid).collection("presets").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "filterPreset" to adjustments.filterPreset.name,
                "brightness" to adjustments.brightness.toDouble().coerceIn(-0.4, 0.4),
                "contrast" to adjustments.contrast.toDouble().coerceIn(0.6, 1.6),
                "saturation" to adjustments.saturation.toDouble().coerceIn(0.0, 2.0),
                "warmth" to adjustments.warmth.toDouble().coerceIn(-1.0, 1.0),
                "vignette" to adjustments.vignette.toDouble().coerceIn(0.0, 0.75),
                "iso" to iso.coerceIn(50, 3200),
                "wbKelvin" to wbKelvin.coerceIn(2500, 8500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePreset(presetId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/presets/$presetId"
        return try {
            val uid = requireUserId()
            require(presetId.isNotBlank()) { "El ID del preset no puede estar vacío." }
            val docRef = db.collection("users").document(uid).collection("presets").document(presetId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun savePreferences(state: CameraUiState): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/preferences/default"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("preferences").document("default")
            docPath = docRef.path
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(
                    mapOf(
                        "gridEnabled" to state.isGridEnabled,
                        "hevcEnabled" to state.isHevcEnabled,
                        "hrMotorEnabled" to state.isHrMotorEnabled,
                        "mirrorSelfie" to state.isMirrorSelfie,
                        "histogramEnabled" to state.isHistogramEnabled,
                        "cleanViewfinder" to state.isCleanViewfinder,
                        "aspectRatio" to state.aspectRatio.name,
                        "timerMode" to state.timerMode.name,
                        "photoResolution" to state.photoResolution.name,
                        "videoResolution" to state.videoResolution.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "gridEnabled" to state.isGridEnabled,
                        "hevcEnabled" to state.isHevcEnabled,
                        "hrMotorEnabled" to state.isHrMotorEnabled,
                        "mirrorSelfie" to state.isMirrorSelfie,
                        "histogramEnabled" to state.isHistogramEnabled,
                        "cleanViewfinder" to state.isCleanViewfinder,
                        "aspectRatio" to state.aspectRatio.name,
                        "timerMode" to state.timerMode.name,
                        "photoResolution" to state.photoResolution.name,
                        "videoResolution" to state.videoResolution.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun fetchPreferences(): Result<CloudPreferences?> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/preferences/default"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("preferences").document("default")
            docPath = docRef.path
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                Result.success(null)
            } else {
                Result.success(
                    snapshot.toObject(
                        CloudPreferences::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }
}
