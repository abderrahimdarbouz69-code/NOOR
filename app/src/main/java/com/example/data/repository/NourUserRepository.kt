package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.domain.HijriCalendarEngine
import com.example.domain.NourPlatformRules
import com.example.model.BookmarkType
import com.example.model.CreatorSubscription
import com.example.model.DailyWorshipLog
import com.example.model.NoorVideo
import com.example.model.ReminderSettings
import com.example.model.TafsirScholar
import com.example.model.UserBookmark
import com.example.model.UserProfile
import com.example.model.WatchLibraryEntry
import com.google.firebase.Firebase
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class NourUserRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    fun observeBookmarks(userId: String): Flow<List<UserBookmark>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/bookmarks"
        emitAll(
            db.collection("users").document(userId).collection("bookmarks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserBookmark::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeTodayLog(userId: String, dateKey: String = HijriCalendarEngine.todayDateKey()): Flow<DailyWorshipLog?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/daily_logs/$dateKey"
        emitAll(
            db.collection("users").document(userId)
                .collection("daily_logs").document(dateKey)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(DailyWorshipLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    fun observeReminderSettings(userId: String): Flow<ReminderSettings?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/reminder_settings/default"
        emitAll(
            db.collection("users").document(userId)
                .collection("reminder_settings").document("default")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(ReminderSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    suspend fun ensureUserInitialized(displayName: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val verifiedUid = requireUserId()
            val safeName = displayName.trim().ifBlank { "مسلم" }.take(60)
            val userDoc = db.collection("users").document(verifiedUid)
            val existingUser = userDoc.get().await()
            if (!existingUser.exists()) {
                val payload = mapOf(
                    "userId" to verifiedUid,
                    "displayName" to safeName,
                    "cityName" to "مكة المكرمة",
                    "latitude" to 21.4225,
                    "longitude" to 39.8262,
                    "preferredTafsir" to TafsirScholar.IBN_KATHIR.firestoreKey,
                    "lastSurahNumber" to 1L,
                    "lastAyahNumber" to 1L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userDoc.set(payload).await()
            }

            val reminderDoc = userDoc.collection("reminder_settings").document("default")
            val existingRem = reminderDoc.get().await()
            if (!existingRem.exists()) {
                val remPayload = mapOf(
                    "userId" to verifiedUid,
                    "prayerAlertsEnabled" to true,
                    "morningAdhkarEnabled" to true,
                    "eveningAdhkarEnabled" to true,
                    "sleepAdhkarEnabled" to true,
                    "postPrayerAdhkarEnabled" to true,
                    "morningHour" to 6L,
                    "morningMinute" to 0L,
                    "eveningHour" to 17L,
                    "eveningMinute" to 0L,
                    "sleepHour" to 22L,
                    "sleepMinute" to 30L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                reminderDoc.set(remPayload).await()
            }
            // Ensure public discovery profile exists so friends can find this user via Search
            val refreshedUser = userDoc.get().await()
                .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            syncPublicProfileInternal(verifiedUid, refreshedUser, safeName)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLocation(cityName: String, latitude: Double, longitude: Double): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val verifiedUid = requireUserId()
            val safeCity = cityName.trim().ifBlank { "موقعي الحالي" }.take(60)
            require(latitude in -90.0..90.0 && longitude in -180.0..180.0) { "Invalid coordinates" }
            db.collection("users").document(verifiedUid).update(
                mapOf(
                    "displayName" to (auth.currentUser?.displayName?.trim()?.ifBlank { "مسلم" }?.take(60) ?: "مسلم"),
                    "cityName" to safeCity,
                    "latitude" to latitude,
                    "longitude" to longitude,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePreferredTafsir(scholar: TafsirScholar): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val verifiedUid = requireUserId()
            db.collection("users").document(verifiedUid).update(
                mapOf(
                    "preferredTafsir" to scholar.firestoreKey,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLastRead(surahNumber: Int, ayahNumber: Int): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val verifiedUid = requireUserId()
            val safeSurah = surahNumber.coerceIn(1, 114).toLong()
            val safeAyah = ayahNumber.coerceIn(1, 286).toLong()
            db.collection("users").document(verifiedUid).update(
                mapOf(
                    "lastSurahNumber" to safeSurah,
                    "lastAyahNumber" to safeAyah,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addBookmark(
        type: BookmarkType,
        refId: String,
        title: String,
        excerpt: String,
        scholarSource: String,
        note: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        var path = "users/${uid ?: "unauthenticated"}/bookmarks"
        return try {
            val verifiedUid = requireUserId()
            val safeRef = refId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(64).ifBlank { "item" }
            val docId = "${type.firestoreKey}_$safeRef".take(128)
            val docRef = db.collection("users").document(verifiedUid).collection("bookmarks").document(docId)
            path = docRef.path

            val payload = mapOf(
                "userId" to verifiedUid,
                "itemType" to type.firestoreKey,
                "refId" to refId.trim().take(64).ifBlank { safeRef },
                "title" to title.trim().take(120).ifBlank { "محفوظ" },
                "excerpt" to excerpt.trim().take(500).ifBlank { "..." },
                "scholarSource" to scholarSource.trim().take(100).ifBlank { "مكتبة نور" },
                "note" to note?.trim()?.take(400)?.takeIf { it.isNotEmpty() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeBookmark(bookmarkId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        var path = "users/${uid ?: "unauthenticated"}/bookmarks/$bookmarkId"
        return try {
            val verifiedUid = requireUserId()
            require(bookmarkId.isNotBlank()) { "Bookmark ID must not be blank" }
            val docRef = db.collection("users").document(verifiedUid).collection("bookmarks").document(bookmarkId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleDhikrCompletion(dhikrId: String, currentCompleted: List<String>, currentPrayers: List<String>): Result<Unit> {
        val uid = auth.currentUser?.uid
        val dateKey = HijriCalendarEngine.todayDateKey()
        val path = "users/${uid ?: "unauthenticated"}/daily_logs/$dateKey"
        return try {
            val verifiedUid = requireUserId()
            val docRef = db.collection("users").document(verifiedUid).collection("daily_logs").document(dateKey)
            val updatedList = if (dhikrId in currentCompleted) {
                currentCompleted - dhikrId
            } else {
                (currentCompleted + dhikrId).distinct().take(60)
            }
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to verifiedUid,
                        "dateKey" to dateKey,
                        "completedAdhkarIds" to updatedList,
                        "prayersLogged" to currentPrayers.take(10),
                        "quranVersesRead" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "completedAdhkarIds" to updatedList,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePrayerLogged(prayerKey: String, currentPrayers: List<String>, currentAdhkar: List<String>): Result<Unit> {
        val uid = auth.currentUser?.uid
        val dateKey = HijriCalendarEngine.todayDateKey()
        val path = "users/${uid ?: "unauthenticated"}/daily_logs/$dateKey"
        return try {
            val verifiedUid = requireUserId()
            val docRef = db.collection("users").document(verifiedUid).collection("daily_logs").document(dateKey)
            val updatedList = if (prayerKey in currentPrayers) {
                currentPrayers - prayerKey
            } else {
                (currentPrayers + prayerKey).distinct().take(10)
            }
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to verifiedUid,
                        "dateKey" to dateKey,
                        "completedAdhkarIds" to currentAdhkar.take(60),
                        "prayersLogged" to updatedList,
                        "quranVersesRead" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "prayersLogged" to updatedList,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementQuranVersesRead(
        delta: Int,
        currentVerses: Long,
        currentAdhkar: List<String>,
        currentPrayers: List<String>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val dateKey = HijriCalendarEngine.todayDateKey()
        val path = "users/${uid ?: "unauthenticated"}/daily_logs/$dateKey"
        return try {
            val verifiedUid = requireUserId()
            val docRef = db.collection("users").document(verifiedUid).collection("daily_logs").document(dateKey)
            val next = (currentVerses + delta.coerceIn(1, 50).toLong()).coerceAtMost(6236L)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to verifiedUid,
                        "dateKey" to dateKey,
                        "completedAdhkarIds" to currentAdhkar.take(60),
                        "prayersLogged" to currentPrayers.take(10),
                        "quranVersesRead" to next,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "quranVersesRead" to next,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun syncPolicyAndPreferences(
        acceptedPolicyVersion: String,
        acceptedPolicyAt: Long,
        appLanguage: String,
        fontScale: Double,
        allowDirectMessages: Boolean,
        profileVisibility: String,
        autoplayVideos: Boolean,
        dataSaverEnabled: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val verifiedUid = requireUserId()
            val safeLang = if (appLanguage in listOf("ar", "fr", "en")) appLanguage else "ar"
            val safeVis = if (profileVisibility in listOf("public", "private")) profileVisibility else "public"
            db.collection("users").document(verifiedUid).update(
                mapOf(
                    "acceptedPolicyVersion" to acceptedPolicyVersion.take(20),
                    "acceptedPolicyAt" to acceptedPolicyAt.coerceAtLeast(0L),
                    "appLanguage" to safeLang,
                    "fontScale" to fontScale.coerceIn(0.85, 1.35),
                    "allowDirectMessages" to allowDirectMessages,
                    "profileVisibility" to safeVis,
                    "autoplayVideos" to autoplayVideos,
                    "dataSaverEnabled" to dataSaverEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteUserProfileDoc(): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val verifiedUid = requireUserId()
            runCatching { db.collection("public_profiles").document(verifiedUid).delete().await() }
            db.collection("users").document(verifiedUid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun syncPublicProfile(profile: UserProfile): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "public_profiles/${uid ?: "unauthenticated"}"
        return try {
            val verifiedUid = requireUserId()
            syncPublicProfileInternal(verifiedUid, profile, profile.displayName)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun syncPublicProfileInternal(
        verifiedUid: String,
        profile: UserProfile?,
        fallbackDisplayName: String
    ) {
        val docRef = db.collection("public_profiles").document(verifiedUid)
        val snap = docRef.get().await()
        val displayName = (profile?.displayName?.trim()?.ifBlank { fallbackDisplayName } ?: fallbackDisplayName).take(60)
        val username = (profile?.username?.trim()?.lowercase()?.removePrefix("@") ?: "").take(24)
        val visibility = if (profile?.profileVisibility == "private") "private" else "public"
        val isPrivate = visibility == "private"
        val bio = if (isPrivate) "" else (profile?.bio?.trim() ?: "").take(240)
        val city = if (isPrivate) "" else (profile?.cityName?.trim() ?: "").take(60)
        val website = if (isPrivate) "" else (profile?.websiteUrl?.trim() ?: "").take(200)
        val avatarUrl = (profile?.avatarUrl?.trim() ?: "").take(400)
        val allowDms = profile?.allowDirectMessages ?: true
        val keywords = buildList {
            add(displayName.lowercase())
            if (username.isNotBlank()) add(username)
            if (!isPrivate && city.isNotBlank()) add(city.lowercase())
            if (!isPrivate && bio.isNotBlank()) add(bio.lowercase())
            if (!isPrivate && website.isNotBlank()) add(website.lowercase())
            add(verifiedUid.lowercase().take(16))
        }.joinToString(" ").take(500)

        if (!snap.exists()) {
            docRef.set(
                mapOf(
                    "userId" to verifiedUid,
                    "displayName" to displayName,
                    "username" to username,
                    "bio" to bio,
                    "cityName" to city,
                    "websiteUrl" to website,
                    "avatarUrl" to avatarUrl,
                    "verifiedBadge" to false,
                    "profileVisibility" to visibility,
                    "allowDirectMessages" to allowDms,
                    "followersCount" to 0L,
                    "followingCount" to 0L,
                    "searchKeywords" to keywords,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            docRef.update(
                mapOf(
                    "displayName" to displayName,
                    "username" to username,
                    "bio" to bio,
                    "cityName" to city,
                    "websiteUrl" to website,
                    "avatarUrl" to avatarUrl,
                    "profileVisibility" to visibility,
                    "allowDirectMessages" to allowDms,
                    "searchKeywords" to keywords,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun updateSocialProfileDetails(
        displayName: String,
        requestedUsername: String,
        currentUsername: String,
        bio: String,
        websiteUrl: String,
        profileVisibility: String
    ): Result<String> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val verifiedUid = requireUserId()
            val safeDisplay = displayName.trim().take(60)
            if (safeDisplay.length < 2) {
                return Result.failure(IllegalArgumentException("يرجى إدخال اسم ظاهر لا يقل عن حرفين."))
            }
            val normalizedNew = requestedUsername.trim().lowercase().removePrefix("@")
            if (normalizedNew.isNotEmpty()) {
                val validRegex = Regex("^[a-z0-9_]{3,24}$")
                if (!validRegex.matches(normalizedNew)) {
                    return Result.failure(IllegalArgumentException("اسم المستخدم يجب أن يكون بين ٣ و٢٤ حرفاً (أحرف إنجليزية صغيرة، أرقام، أو _ فقط)."))
                }
            }
            val safeBio = bio.trim().take(240)
            val safeWebsite = websiteUrl.trim().take(200).let { raw ->
                if (raw.isEmpty()) ""
                else if (raw.startsWith("https://") || raw.startsWith("http://")) raw
                else "https://$raw"
            }
            val safeVis = if (profileVisibility == "private") "private" else "public"
            val normalizedOld = currentUsername.trim().lowercase().removePrefix("@")

            val userRef = db.collection("users").document(verifiedUid)

            db.runTransaction { tx ->
                if (normalizedNew.isNotEmpty() && normalizedNew != normalizedOld) {
                    val newHandleRef = db.collection("usernames").document(normalizedNew)
                    val handleSnap = tx.get(newHandleRef)
                    if (handleSnap.exists() && handleSnap.getString("userId") != verifiedUid) {
                        throw IllegalStateException("اسم المستخدم @$normalizedNew محجوز بالفعل، اختر اسماً آخر.")
                    }
                    tx.set(
                        newHandleRef,
                        mapOf(
                            "userId" to verifiedUid,
                            "username" to normalizedNew,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (normalizedOld.isNotEmpty()) {
                        val oldHandleRef = db.collection("usernames").document(normalizedOld)
                        val oldSnap = tx.get(oldHandleRef)
                        if (oldSnap.exists() && oldSnap.getString("userId") == verifiedUid) {
                            tx.delete(oldHandleRef)
                        }
                    }
                }
                tx.update(
                    userRef,
                    mapOf(
                        "displayName" to safeDisplay,
                        "username" to normalizedNew,
                        "bio" to safeBio,
                        "websiteUrl" to safeWebsite,
                        "profileVisibility" to safeVis,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            val updatedUser = userRef.get().await()
                .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            runCatching { syncPublicProfileInternal(verifiedUid, updatedUser, safeDisplay) }

            Result.success(normalizedNew)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileMediaPaths(
        avatarLocalPath: String? = null,
        coverLocalPath: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val verifiedUid = requireUserId()
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (avatarLocalPath != null) updates["avatarLocalPath"] = avatarLocalPath.take(300)
            if (coverLocalPath != null) updates["coverLocalPath"] = coverLocalPath.take(300)
            if (updates.size == 1) return Result.success(Unit)
            db.collection("users").document(verifiedUid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveReminderSettings(settings: ReminderSettings): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/reminder_settings/default"
        return try {
            val verifiedUid = requireUserId()
            val docRef = db.collection("users").document(verifiedUid)
                .collection("reminder_settings").document("default")
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to verifiedUid,
                        "prayerAlertsEnabled" to settings.prayerAlertsEnabled,
                        "morningAdhkarEnabled" to settings.morningAdhkarEnabled,
                        "eveningAdhkarEnabled" to settings.eveningAdhkarEnabled,
                        "sleepAdhkarEnabled" to settings.sleepAdhkarEnabled,
                        "postPrayerAdhkarEnabled" to settings.postPrayerAdhkarEnabled,
                        "morningHour" to settings.morningHour.coerceIn(0, 23),
                        "morningMinute" to settings.morningMinute.coerceIn(0, 59),
                        "eveningHour" to settings.eveningHour.coerceIn(0, 23),
                        "eveningMinute" to settings.eveningMinute.coerceIn(0, 59),
                        "sleepHour" to settings.sleepHour.coerceIn(0, 23),
                        "sleepMinute" to settings.sleepMinute.coerceIn(0, 59),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "prayerAlertsEnabled" to settings.prayerAlertsEnabled,
                        "morningAdhkarEnabled" to settings.morningAdhkarEnabled,
                        "eveningAdhkarEnabled" to settings.eveningAdhkarEnabled,
                        "sleepAdhkarEnabled" to settings.sleepAdhkarEnabled,
                        "postPrayerAdhkarEnabled" to settings.postPrayerAdhkarEnabled,
                        "morningHour" to settings.morningHour.coerceIn(0, 23),
                        "morningMinute" to settings.morningMinute.coerceIn(0, 59),
                        "eveningHour" to settings.eveningHour.coerceIn(0, 23),
                        "eveningMinute" to settings.eveningMinute.coerceIn(0, 59),
                        "sleepHour" to settings.sleepHour.coerceIn(0, 23),
                        "sleepMinute" to settings.sleepMinute.coerceIn(0, 59),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---- Rewards, Streaks, Appearance, Wellbeing & Admin ----

    fun observeWatchLibrary(userId: String): Flow<List<WatchLibraryEntry>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/watch_library"
        emitAll(
            db.collection("users").document(userId).collection("watch_library")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WatchLibraryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeSubscriptions(userId: String): Flow<List<CreatorSubscription>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/subscriptions"
        emitAll(
            db.collection("users").document(userId).collection("subscriptions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CreatorSubscription::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun checkIsAdmin(userId: String): Boolean {
        return try {
            val current = auth.currentUser
            if (current != null && NourPlatformRules.isVerifiedOwner(current.email, current.isEmailVerified)) {
                return true
            }
            if (userId.isBlank()) return false
            db.collection("admins").document(userId).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    fun observeAllUsersForAdmin(): Flow<List<UserProfile>> = flow {
        val expectedUid = requireUserId()
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, expectedUid)
                    throw error
                }
        )
    }

    suspend fun adminSetUserBan(targetUserId: String, banned: Boolean, reason: String): Result<Unit> {
        val cleanTarget = targetUserId.trim()
        if (cleanTarget.isBlank()) {
            return Result.failure(IllegalArgumentException("معرّف الحساب غير صالح."))
        }
        val path = "users/$cleanTarget"
        return try {
            val verifiedUid = requireUserId()
            if (cleanTarget == verifiedUid && banned) {
                return Result.failure(IllegalArgumentException("لا يمكنك حظر حساب المالك نفسه."))
            }
            val nextStatus = if (banned) "banned" else "active"
            val cleanReason = if (banned) reason.trim().ifBlank { "مخالفة إرشادات مجتمع نور" }.take(300) else ""
            val payload = mapOf(
                "accountStatus" to nextStatus,
                "banReason" to cleanReason,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(cleanTarget).update(payload).await()
            try {
                db.collection("public_profiles").document(cleanTarget).update(payload).await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Public profile may not exist yet for newly created users
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSetUserVerified(targetUserId: String, verified: Boolean): Result<Unit> {
        val cleanTarget = targetUserId.trim()
        if (cleanTarget.isBlank()) {
            return Result.failure(IllegalArgumentException("معرّف الحساب غير صالح."))
        }
        val path = "users/$cleanTarget"
        return try {
            requireUserId()
            val payload = mapOf(
                "verifiedBadge" to verified,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(cleanTarget).update(payload).await()
            try {
                db.collection("public_profiles").document(cleanTarget).update(payload).await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Public profile may not exist yet
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteUserAccountData(targetUserId: String, username: String): Result<Unit> {
        val cleanTarget = targetUserId.trim()
        if (cleanTarget.isBlank()) {
            return Result.failure(IllegalArgumentException("معرّف الحساب غير صالح."))
        }
        val path = "users/$cleanTarget"
        return try {
            val verifiedUid = requireUserId()
            if (cleanTarget == verifiedUid) {
                return Result.failure(IllegalArgumentException("لا يمكنك حذف حساب المالك من لوحة التحكم."))
            }
            val cleanUsername = username.trim().lowercase().removePrefix("@")
            if (cleanUsername.isNotBlank() && cleanUsername.matches(Regex("^[a-z0-9_]{3,24}$"))) {
                try {
                    db.collection("usernames").document(cleanUsername).delete().await()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Username doc might not exist
                }
            }
            try {
                db.collection("public_profiles").document(cleanTarget).delete().await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Public profile might not exist
            }
            db.collection("users").document(cleanTarget).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun recordDailyCheckInAndStreak(currentProfile: UserProfile): Result<Long> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val verifiedUid = requireUserId()
            val todayKey = HijriCalendarEngine.todayDateKey()
            if (currentProfile.lastActiveDateKey == todayKey) {
                return Result.success(currentProfile.streakDays.coerceAtLeast(1L))
            }
            val nextStreak = computeNextStreak(currentProfile.lastActiveDateKey, currentProfile.streakDays, todayKey)
            db.collection("users").document(verifiedUid).update(
                mapOf(
                    "streakDays" to nextStreak,
                    "lastActiveDateKey" to todayKey,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(nextStreak)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun computeNextStreak(lastDateKey: String, currentStreak: Long, todayKey: String): Long {
        if (lastDateKey.isBlank()) return currentStreak.coerceAtLeast(1L)
        if (lastDateKey == todayKey) return currentStreak.coerceAtLeast(1L)
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
            val lastDate = fmt.parse(lastDateKey) ?: return 1L
            val todayDate = fmt.parse(todayKey) ?: return 1L
            val cal = Calendar.getInstance().apply {
                time = lastDate
                add(Calendar.DAY_OF_YEAR, 1)
            }
            val nextDayKey = fmt.format(cal.time)
            when {
                nextDayKey == todayKey -> (currentStreak + 1L).coerceAtMost(10000L)
                todayDate.before(lastDate) -> currentStreak.coerceAtLeast(1L)
                else -> 1L
            }
        } catch (_: Exception) {
            currentStreak.coerceAtLeast(1L)
        }
    }

    suspend fun claimMilestoneReward(
        milestoneId: String,
        requiredDays: Long,
        pointsAwarded: Long,
        currentProfile: UserProfile
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val verifiedUid = requireUserId()
            if (milestoneId in currentProfile.claimedMilestones) {
                return Result.failure(IllegalStateException("تم استلام هذه المكافأة مسبقاً."))
            }
            if (currentProfile.streakDays < requiredDays) {
                return Result.failure(IllegalStateException("تحتاج إلى $requiredDays يوماً متتالياً لاستلام هذه المكافأة."))
            }
            val cappedAward = pointsAwarded.coerceIn(0L, 500L)
            val newPoints = (currentProfile.rewardPoints + cappedAward).coerceAtMost(100000L)
            val updatedMilestones = (currentProfile.claimedMilestones + milestoneId).distinct().take(20)
            val todayKey = HijriCalendarEngine.todayDateKey()

            db.collection("users").document(verifiedUid).update(
                mapOf(
                    "rewardPoints" to newPoints,
                    "streakDays" to currentProfile.streakDays.coerceAtLeast(1L),
                    "verifiedBadge" to currentProfile.verifiedBadge,
                    "claimedMilestones" to updatedMilestones,
                    "lastActiveDateKey" to currentProfile.lastActiveDateKey.ifBlank { todayKey },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateWellbeingAndAppearance(
        cosmeticTheme: String,
        parentalModeEnabled: Boolean,
        dailyLimitMinutes: Long,
        darkModeEnabled: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val verifiedUid = requireUserId()
            val safeTheme = if (cosmeticTheme in listOf("emerald_sanctuary", "royal_gold", "night_sky", "madinah_rose", "x_classic")) {
                cosmeticTheme
            } else {
                "emerald_sanctuary"
            }
            db.collection("users").document(verifiedUid).update(
                mapOf(
                    "cosmeticTheme" to safeTheme,
                    "parentalModeEnabled" to parentalModeEnabled,
                    "dailyLimitMinutes" to dailyLimitMinutes.coerceIn(15L, 480L),
                    "darkModeEnabled" to darkModeEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertWatchLibraryEntry(video: NoorVideo, listType: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        var path = "users/${uid ?: "unauthenticated"}/watch_library"
        return try {
            val verifiedUid = requireUserId()
            val safeList = if (listType == "history") "history" else "watch_later"
            val safeVideoId = video.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(80).ifBlank { "vid" }
            val docId = "${safeList}_$safeVideoId".take(128)
            val docRef = db.collection("users").document(verifiedUid).collection("watch_library").document(docId)
            path = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to verifiedUid,
                        "videoId" to video.id.take(128),
                        "listType" to safeList,
                        "videoTitle" to video.title.take(140).ifBlank { "فيديو نور" },
                        "creatorName" to video.creatorName.take(80).ifBlank { "صانع محتوى" },
                        "formatType" to if (video.formatType == "short") "short" else "long",
                        "mediaUrl" to video.mediaUrl.take(600),
                        "sourceReference" to video.sourceReference.take(200),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "videoTitle" to video.title.take(140).ifBlank { "فيديو نور" },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeWatchLibraryEntry(entryId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/watch_library/$entryId"
        return try {
            val verifiedUid = requireUserId()
            db.collection("users").document(verifiedUid).collection("watch_library").document(entryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleSubscription(
        creatorId: String,
        creatorName: String,
        verifiedCreator: Boolean,
        currentlySubscribed: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val safeCreatorId = creatorId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128).ifBlank { "creator" }
        val path = "users/${uid ?: "unauthenticated"}/subscriptions/$safeCreatorId"
        return try {
            val verifiedUid = requireUserId()
            val docRef = db.collection("users").document(verifiedUid).collection("subscriptions").document(safeCreatorId)
            if (currentlySubscribed) {
                docRef.delete().await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to verifiedUid,
                        "creatorId" to safeCreatorId,
                        "creatorName" to creatorName.trim().take(80).ifBlank { "داعية / صانع محتوى" },
                        "verifiedCreator" to verifiedCreator,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun handleFlowError(error: Throwable, op: OperationType, path: String, expectedUid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}
