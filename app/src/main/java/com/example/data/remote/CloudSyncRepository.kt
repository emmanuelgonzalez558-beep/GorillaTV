package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.local.PlaylistEntity
import com.example.model.CloudPlaylistDoc
import com.example.model.ShareCodeDoc
import com.example.model.ShareCodeEntry
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.security.SecureRandom

class CloudSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val random = SecureRandom()

    suspend fun ensureUserProfile(uid: String, displayName: String): Result<Unit> {
        val safeName = displayName.trim().ifBlank { "Usuario GorillaTV" }.take(120)
        val docRef = db.collection("users").document(uid)
        return try {
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "displayName" to safeName,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "displayName" to safeName,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeCloudPlaylists(uid: String): Flow<List<CloudPlaylistDoc>> =
        db.collection("users")
            .document(uid)
            .collection("cloudPlaylists")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    CloudPlaylistDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
            }

    suspend fun syncLocalPlaylistsToCloud(
        uid: String,
        localPlaylists: List<PlaylistEntity>,
    ): Result<Int> {
        val currentUid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Inicia sesión con Google primero."))
        if (currentUid != uid) {
            return Result.failure(IllegalStateException("La sesión cambió; vuelve a intentarlo."))
        }

        val portable = localPlaylists.filter {
            (it.sourceType == "XTREAM" && it.xtreamServer.isNotBlank() && it.xtreamUser.isNotBlank() && it.xtreamPass.isNotBlank()) ||
                (it.sourceType == "URL" && it.sourceUri.isNotBlank())
        }
        if (portable.isEmpty()) {
            return Result.failure(
                IllegalArgumentException("Solo se sincronizan listas por URL M3U o cuentas Xtream Codes.")
            )
        }

        val colRef = db.collection("users").document(uid).collection("cloudPlaylists")
        return try {
            var synced = 0
            portable.take(25).forEach { playlist ->
                val docId = stablePlaylistDocId(playlist)
                val docRef = colRef.document(docId)
                val existing = docRef.get().await()
                val safeName = playlist.name.trim().ifBlank { "Lista GorillaTV" }.take(120)
                val safeServer = playlist.xtreamServer.trim().take(512)
                val safeSourceUri = playlist.sourceUri.trim()
                    .ifBlank { safeServer }
                    .take(2048)
                val safeEpg = playlist.epgUrl.trim().take(2048)
                val safeUser = playlist.xtreamUser.trim().take(256)
                val safePass = playlist.xtreamPass.take(256)

                if (existing.exists()) {
                    docRef.update(
                        mapOf(
                            "name" to safeName,
                            "sourceType" to playlist.sourceType,
                            "sourceUri" to safeSourceUri,
                            "epgUrl" to safeEpg,
                            "xtreamServer" to safeServer,
                            "xtreamUser" to safeUser,
                            "xtreamPass" to safePass,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                } else {
                    docRef.set(
                        mapOf(
                            "ownerUid" to uid,
                            "name" to safeName,
                            "sourceType" to playlist.sourceType,
                            "sourceUri" to safeSourceUri,
                            "epgUrl" to safeEpg,
                            "xtreamServer" to safeServer,
                            "xtreamUser" to safeUser,
                            "xtreamPass" to safePass,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
                synced++
            }
            Result.success(synced)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, colRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudPlaylist(uid: String, playlistDocId: String): Result<Unit> {
        val docRef = db.collection("users").document(uid)
            .collection("cloudPlaylists").document(playlistDocId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeMyShareCodes(uid: String): Flow<List<ShareCodeDoc>> =
        db.collection("shareCodes")
            .whereEqualTo("ownerUid", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    ShareCodeDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    suspend fun createShareCode(
        uid: String,
        title: String,
        localPlaylists: List<PlaylistEntity>,
    ): Result<String> {
        val currentUid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Inicia sesión con Google primero."))
        if (currentUid != uid) {
            return Result.failure(IllegalStateException("La sesión cambió; vuelve a intentarlo."))
        }

        val portable = localPlaylists.filter {
            (it.sourceType == "XTREAM" && it.xtreamServer.isNotBlank() && it.xtreamUser.isNotBlank() && it.xtreamPass.isNotBlank()) ||
                (it.sourceType == "URL" && it.sourceUri.isNotBlank())
        }.take(20)

        if (portable.isEmpty()) {
            return Result.failure(
                IllegalArgumentException("Agrega primero una lista M3U por URL o una cuenta Xtream Codes para generar un código.")
            )
        }

        val codeId = generateShareCodeId()
        val docRef = db.collection("shareCodes").document(codeId)
        val entriesList = portable.map { playlist ->
            mapOf(
                "name" to playlist.name.trim().ifBlank { "Lista GorillaTV" }.take(120),
                "sourceType" to playlist.sourceType,
                "sourceUri" to playlist.sourceUri.trim().take(2048),
                "epgUrl" to playlist.epgUrl.trim().take(2048),
                "xtreamServer" to playlist.xtreamServer.trim().take(512),
                "xtreamUser" to playlist.xtreamUser.trim().take(256),
                "xtreamPass" to playlist.xtreamPass.take(256),
            )
        }
        val resolvedTitle = title.trim().ifBlank {
            if (portable.size == 1) portable.first().name else "Mis listas (${portable.size})"
        }.take(120)

        return try {
            docRef.set(
                mapOf(
                    "ownerUid" to uid,
                    "title" to resolvedTitle,
                    "itemCount" to entriesList.size,
                    "entries" to entriesList,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(codeId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun redeemShareCode(rawCode: String): Result<ShareCodeDoc> {
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("Inicia sesión con Google para cargar listas con código."))
        val normalized = normalizeShareCode(rawCode)
        if (normalized.length !in 8..24 || !normalized.matches(Regex("^[a-zA-Z0-9._-]+$"))) {
            return Result.failure(IllegalArgumentException("Formato de código inválido. Ejemplo: GT-7K4M-9P2X"))
        }

        val docRef = db.collection("shareCodes").document(normalized)
        return try {
            val snap = docRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("No se encontró ningún listado con el código $normalized."))
            }
            val parsed = snap.toObject(
                ShareCodeDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            if (parsed == null || parsed.entries.isEmpty()) {
                return Result.failure(IllegalStateException("El código no contiene listas válidas."))
            }
            Result.success(parsed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "${docRef.path} (by ${currentUser.uid})")
            Result.failure(e)
        }
    }

    suspend fun deleteShareCode(codeId: String): Result<Unit> {
        val docRef = db.collection("shareCodes").document(codeId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    companion object {
        private const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

        fun normalizeShareCode(raw: String): String =
            raw.trim().uppercase().replace(" ", "")

        fun stablePlaylistDocId(playlist: PlaylistEntity): String {
            val seed = "${playlist.sourceType}|${playlist.sourceUri.trim()}|${playlist.xtreamUser.trim()}"
            val digest = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray(Charsets.UTF_8))
            val hex = digest.take(12).joinToString("") { "%02x".format(it) }
            return "pl_$hex"
        }

        fun entryMatchesLocal(entry: ShareCodeEntry, local: PlaylistEntity): Boolean {
            if (entry.sourceType != local.sourceType) return false
            return if (entry.sourceType == "XTREAM") {
                entry.xtreamServer.trim().equals(local.xtreamServer.trim(), ignoreCase = true) &&
                    entry.xtreamUser.trim() == local.xtreamUser.trim()
            } else {
                entry.sourceUri.trim() == local.sourceUri.trim()
            }
        }
    }

    private fun generateShareCodeId(): String {
        val part1 = (1..4).map { CODE_ALPHABET[random.nextInt(CODE_ALPHABET.length)] }.joinToString("")
        val part2 = (1..4).map { CODE_ALPHABET[random.nextInt(CODE_ALPHABET.length)] }.joinToString("")
        return "GT-$part1-$part2"
    }
}
