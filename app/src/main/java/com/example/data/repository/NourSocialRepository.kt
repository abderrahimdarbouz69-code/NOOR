package com.example.data.repository

import com.example.domain.NourPlatformRules
import com.example.model.BlockedUser
import com.example.model.ModerationReport
import com.example.model.NoorMessage
import com.example.model.NoorVideo
import com.example.model.PublicUserProfile
import com.example.model.QuranReadingRoom
import com.example.model.SocialPost
import com.example.model.SupportTicket
import com.example.model.VideoComment
import com.google.firebase.Firebase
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
import java.util.UUID

class NourSocialRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("يجب تسجيل الدخول عبر Google للوصول إلى مجتمع نور.")
    }

    private fun newSafeId(prefix: String): String {
        val suffix = UUID.randomUUID().toString().replace("-", "").take(16)
        return "${prefix}_$suffix"
    }

    // ---- Islamic Videos & Shorts ----

    fun observeVideos(): Flow<List<NoorVideo>> = flow {
        val expectedUid = auth.currentUser?.uid
        val path = "videos"
        emitAll(
            db.collection("videos")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(NoorVideo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, expectedUid)
                    throw error
                }
        )
    }

    suspend fun publishVideo(
        creatorName: String,
        title: String,
        description: String,
        category: String,
        formatType: String,
        orientation: String,
        mimeType: String,
        resolutionHeight: Int,
        fileSizeBytes: Long,
        mediaUrl: String,
        thumbnailLabel: String,
        sourceReference: String,
        contentLabel: String,
        noMusicAttested: Boolean,
        licenseAttested: Boolean,
        offlineSupported: Boolean
    ): Result<String> {
        val path = "videos"
        return try {
            val uid = requireUserId()
            val specCheck = NourPlatformRules.validateVideoUploadSpecs(
                mimeType = mimeType,
                fileSizeBytes = fileSizeBytes,
                heightPx = resolutionHeight,
                noMusicAttested = noMusicAttested,
                licenseAttested = licenseAttested
            )
            if (!specCheck.valid) {
                return Result.failure(IllegalArgumentException(specCheck.errorMessage ?: "مواصفات الفيديو غير مستوفاة"))
            }

            val policyCheck = NourPlatformRules.evaluateContentPolicy(title, description)
            val status = if (policyCheck.allowed) "approved" else "pending_review"
            val modReason = if (policyCheck.allowed) "" else policyCheck.reasonArabic.take(400)

            val docId = newSafeId("vid")
            val safeFormat = if (formatType == "short") "short" else "long"
            val safeOrientation = if (orientation == "portrait") "portrait" else "landscape"
            val safeContentLabel = if (contentLabel == "personal_reflection") "personal_reflection" else "verified_source"
            val payload = mapOf(
                "creatorId" to uid,
                "creatorName" to creatorName.trim().ifBlank { "صانع محتوى نور" }.take(80),
                "title" to title.trim().take(140),
                "description" to description.trim().take(1200),
                "category" to category.trim().ifBlank { "تفسير وتدبر" }.take(40),
                "formatType" to safeFormat,
                "orientation" to safeOrientation,
                "mimeType" to mimeType.lowercase(),
                "resolutionHeight" to resolutionHeight.coerceIn(361, 4320).toLong(),
                "fileSizeBytes" to fileSizeBytes.coerceIn(0L, NourPlatformRules.MAX_VIDEO_SIZE_BYTES),
                "mediaUrl" to mediaUrl.trim().take(600),
                "thumbnailLabel" to thumbnailLabel.trim().take(80),
                "sourceReference" to sourceReference.trim().take(200),
                "contentLabel" to safeContentLabel,
                "noMusicAttested" to true,
                "licenseAttested" to true,
                "moderationStatus" to status,
                "moderationReason" to modReason,
                "verifiedIslamicContent" to false,
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "viewsCount" to 0L,
                "offlineSupported" to offlineSupported,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("videos").document(docId).set(payload).await()
            Result.success(status)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleVideoLike(video: NoorVideo, increment: Boolean): Result<Unit> {
        val path = "videos/${video.id}"
        return try {
            requireUserId()
            val nextCount = if (increment) video.likesCount + 1L else (video.likesCount - 1L).coerceAtLeast(0L)
            db.collection("videos").document(video.id).update(
                mapOf(
                    "likesCount" to nextCount,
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

    suspend fun incrementVideoView(video: NoorVideo): Result<Unit> {
        val path = "videos/${video.id}"
        return try {
            requireUserId()
            db.collection("videos").document(video.id).update(
                mapOf(
                    "viewsCount" to (video.viewsCount + 1L),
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

    suspend fun moderateVideo(
        videoId: String,
        newStatus: String,
        reason: String,
        verifiedIslamicContent: Boolean
    ): Result<Unit> {
        val path = "videos/$videoId"
        return try {
            requireUserId()
            val safeStatus = if (newStatus in listOf("approved", "pending_review", "removed")) newStatus else "pending_review"
            db.collection("videos").document(videoId).update(
                mapOf(
                    "moderationStatus" to safeStatus,
                    "moderationReason" to reason.trim().take(400),
                    "verifiedIslamicContent" to verifiedIslamicContent,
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

    suspend fun deleteVideo(videoId: String): Result<Unit> {
        val path = "videos/$videoId"
        return try {
            requireUserId()
            db.collection("videos").document(videoId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Video Comments ----

    fun observeComments(videoId: String): Flow<List<VideoComment>> = flow {
        val expectedUid = auth.currentUser?.uid
        val path = "videos/$videoId/comments"
        emitAll(
            db.collection("videos").document(videoId).collection("comments")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(VideoComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, expectedUid)
                    throw error
                }
        )
    }

    suspend fun addComment(
        video: NoorVideo,
        authorName: String,
        authorVerified: Boolean,
        text: String
    ): Result<Unit> {
        val path = "videos/${video.id}/comments"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim()
            if (cleanText.isEmpty()) {
                return Result.failure(IllegalArgumentException("يرجى كتابة تعليق قبل الإرسال."))
            }
            val filter = NourPlatformRules.evaluateContentPolicy("تعليق", cleanText)
            if (!filter.allowed) {
                return Result.failure(IllegalArgumentException(filter.reasonArabic))
            }
            val commentId = newSafeId("cmt")
            db.collection("videos").document(video.id).collection("comments").document(commentId).set(
                mapOf(
                    "userId" to uid,
                    "authorName" to authorName.trim().ifBlank { "مسلم" }.take(60),
                    "authorVerified" to authorVerified,
                    "text" to cleanText.take(600),
                    "moderationStatus" to "approved",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            // Update parent comment counter (best effort)
            try {
                db.collection("videos").document(video.id).update(
                    mapOf(
                        "commentsCount" to (video.commentsCount + 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (_: Exception) { /* Counter can reconcile later */ }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteComment(videoId: String, commentId: String): Result<Unit> {
        val path = "videos/$videoId/comments/$commentId"
        return try {
            requireUserId()
            db.collection("videos").document(videoId).collection("comments").document(commentId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Quran Reading Rooms ----

    fun observeQuranRooms(): Flow<List<QuranReadingRoom>> = flow {
        val expectedUid = auth.currentUser?.uid
        val path = "quran_rooms"
        emitAll(
            db.collection("quran_rooms")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(QuranReadingRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, expectedUid)
                    throw error
                }
        )
    }

    suspend fun createQuranRoom(
        hostName: String,
        verifiedHost: Boolean,
        title: String,
        targetSurahNumber: Int,
        targetSurahName: String,
        scheduledLabel: String
    ): Result<Unit> {
        val path = "quran_rooms"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            if (cleanTitle.length < 3) {
                return Result.failure(IllegalArgumentException("يرجى إدخال عنوان للغرفة لا يقل عن ٣ أحرف."))
            }
            val filter = NourPlatformRules.evaluateContentPolicy(cleanTitle, scheduledLabel)
            if (!filter.allowed) {
                return Result.failure(IllegalArgumentException(filter.reasonArabic))
            }
            val roomId = newSafeId("room")
            db.collection("quran_rooms").document(roomId).set(
                mapOf(
                    "hostId" to uid,
                    "hostName" to hostName.trim().ifBlank { "مسلم" }.take(60),
                    "title" to cleanTitle.take(100),
                    "targetSurahNumber" to targetSurahNumber.coerceIn(1, 114).toLong(),
                    "targetSurahName" to targetSurahName.trim().ifBlank { "الفاتحة" }.take(40),
                    "scheduledLabel" to scheduledLabel.trim().ifBlank { "جلسة تلاوة الآن" }.take(80),
                    "participantCount" to 1L,
                    "roomStatus" to "active",
                    "verifiedHost" to verifiedHost,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinQuranRoom(room: QuranReadingRoom): Result<Unit> {
        val path = "quran_rooms/${room.id}"
        return try {
            requireUserId()
            val next = (room.participantCount + 1L).coerceAtMost(5000L)
            db.collection("quran_rooms").document(room.id).update(
                mapOf(
                    "participantCount" to next,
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

    suspend fun completeQuranRoom(roomId: String): Result<Unit> {
        val path = "quran_rooms/$roomId"
        return try {
            requireUserId()
            db.collection("quran_rooms").document(roomId).update(
                mapOf(
                    "roomStatus" to "completed",
                    "scheduledLabel" to "اكتملت الجلسة بحمد الله",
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

    suspend fun adminDeleteQuranRoom(roomId: String): Result<Unit> {
        val path = "quran_rooms/$roomId"
        return try {
            requireUserId()
            db.collection("quran_rooms").document(roomId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Participant-Scoped Messages ----

    fun observeMyMessages(userId: String): Flow<List<NoorMessage>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "messages"
        emitAll(
            db.collection("messages")
                .whereArrayContains("participantIds", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(NoorMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun sendMessage(
        senderName: String,
        recipientId: String,
        body: String,
        messageType: String = "community_note",
        replyToBody: String = "",
        voiceNotePath: String = ""
    ): Result<Unit> {
        val path = "messages"
        return try {
            val uid = requireUserId()
            val cleanBody = body.trim()
            if (cleanBody.isEmpty() && voiceNotePath.isBlank()) {
                return Result.failure(IllegalArgumentException("يرجى كتابة نص الرسالة أو تسجيل ملاحظة صوتية."))
            }
            val filter = NourPlatformRules.evaluateContentPolicy("رسالة", cleanBody)
            if (cleanBody.isNotEmpty() && !filter.allowed) {
                return Result.failure(IllegalArgumentException(filter.reasonArabic))
            }
            val safeRecipient = recipientId.trim().ifBlank { uid }.take(128)
            val participants = listOf(uid, safeRecipient).distinct()
            val threadId = participants.sorted().joinToString("_").take(128)
            val msgId = newSafeId("msg")
            db.collection("messages").document(msgId).set(
                mapOf(
                    "senderId" to uid,
                    "senderName" to senderName.trim().ifBlank { "مسلم" }.take(60),
                    "recipientId" to safeRecipient,
                    "participantIds" to participants,
                    "threadId" to threadId,
                    "body" to cleanBody.ifBlank { "ملاحظة صوتية محلية" }.take(800),
                    "messageType" to if (messageType == "direct") "direct" else "community_note",
                    "replyToBody" to replyToBody.trim().take(200),
                    "voiceNotePath" to voiceNotePath.trim().take(300),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markMessageRead(messageId: String): Result<Unit> {
        val path = "messages/$messageId"
        return try {
            requireUserId()
            db.collection("messages").document(messageId).update(
                mapOf("readAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMessage(messageId: String): Result<Unit> {
        val path = "messages/$messageId"
        return try {
            requireUserId()
            db.collection("messages").document(messageId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Moderation Reports, Copyright Infringement, Reference Corrections & Appeals ----

    fun observeMyReports(userId: String): Flow<List<ModerationReport>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "reports"
        emitAll(
            db.collection("reports")
                .whereEqualTo("reporterId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ModerationReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeAllReportsForAdmin(): Flow<List<ModerationReport>> = flow {
        val expectedUid = auth.currentUser?.uid
        val path = "reports"
        emitAll(
            db.collection("reports")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ModerationReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, expectedUid)
                    throw error
                }
        )
    }

    suspend fun submitReportOrAppeal(
        reporterName: String,
        targetType: String,
        targetId: String,
        targetTitle: String,
        reportKind: String,
        reason: String,
        evidenceReference: String
    ): Result<Unit> {
        val path = "reports"
        return try {
            val uid = requireUserId()
            val cleanReason = reason.trim()
            if (cleanReason.length < 5) {
                return Result.failure(IllegalArgumentException("يرجى توضيح السبب في ٥ أحرف على الأقل."))
            }
            val safeTargetType = if (targetType in listOf("video", "comment", "appeal", "reference_correction")) targetType else "video"
            val safeKind = if (reportKind in listOf("music", "inappropriate", "copyright", "inaccurate_ref", "appeal", "policy_violation")) reportKind else "policy_violation"
            val reportId = newSafeId("rep")
            db.collection("reports").document(reportId).set(
                mapOf(
                    "reporterId" to uid,
                    "reporterName" to reporterName.trim().ifBlank { "مسلم" }.take(60),
                    "targetType" to safeTargetType,
                    "targetId" to targetId.trim().ifBlank { "general" }.take(128),
                    "targetTitle" to targetTitle.trim().ifBlank { "محتوى نور" }.take(140),
                    "reportKind" to safeKind,
                    "reason" to cleanReason.take(600),
                    "evidenceReference" to evidenceReference.trim().take(300),
                    "status" to "pending",
                    "resolutionNote" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun resolveReport(reportId: String, status: String, resolutionNote: String): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            requireUserId()
            val safeStatus = if (status in listOf("reviewing", "resolved", "dismissed")) status else "resolved"
            db.collection("reports").document(reportId).update(
                mapOf(
                    "status" to safeStatus,
                    "resolutionNote" to resolutionNote.trim().take(400),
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

    // ---- Social Posts, Polls & Stories ----

    fun observePosts(): Flow<List<SocialPost>> = flow {
        val expectedUid = auth.currentUser?.uid
        val path = "posts"
        emitAll(
            db.collection("posts")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SocialPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<SocialPost> { it.pinned }
                                .thenByDescending { it.createdAt?.seconds ?: 0L }
                        )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, expectedUid)
                    throw error
                }
        )
    }

    suspend fun createPost(
        authorName: String,
        authorVerified: Boolean,
        postType: String,
        body: String,
        sourceReference: String,
        pollQuestion: String = "",
        pollOptions: List<String> = emptyList()
    ): Result<String> {
        val path = "posts"
        return try {
            val uid = requireUserId()
            val cleanBody = body.trim()
            val cleanQuestion = pollQuestion.trim()
            if (postType == "poll" && (cleanQuestion.length < 4 || pollOptions.count { it.isNotBlank() } < 2)) {
                return Result.failure(IllegalArgumentException("أدخل سؤال الاستطلاع وخيارين على الأقل."))
            }
            if (postType != "poll" && cleanBody.length < 3) {
                return Result.failure(IllegalArgumentException("يرجى كتابة نص المنشور (٣ أحرف على الأقل)."))
            }
            val policyCheck = NourPlatformRules.evaluateContentPolicy(cleanQuestion, cleanBody)
            val status = if (policyCheck.allowed) "approved" else "pending_review"
            val extractedTags = Regex("#[\\p{L}\\p{N}_]+").findAll(cleanBody).map { it.value.take(30) }.distinct().take(6).toList()
            val cleanOpts = pollOptions.map { it.trim().take(60) }.filter { it.isNotEmpty() }.take(4)
            val initialVotes = cleanOpts.indices.associate { it.toString() to 0L }
            val postId = newSafeId("post")
            db.collection("posts").document(postId).set(
                mapOf(
                    "authorId" to uid,
                    "authorName" to authorName.trim().ifBlank { "مسلم" }.take(60),
                    "authorVerified" to authorVerified,
                    "postType" to if (postType in listOf("text", "poll", "story_note")) postType else "text",
                    "body" to cleanBody.take(1200),
                    "hashtags" to extractedTags,
                    "pollQuestion" to cleanQuestion.take(200),
                    "pollOptions" to cleanOpts,
                    "pollVotes" to initialVotes,
                    "votedUserIds" to emptyList<String>(),
                    "pinned" to false,
                    "likesCount" to 0L,
                    "likedUserIds" to emptyList<String>(),
                    "sourceReference" to sourceReference.trim().take(200),
                    "moderationStatus" to status,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(status)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePostLike(post: SocialPost): Result<Unit> {
        val path = "posts/${post.id}"
        return try {
            val uid = requireUserId()
            val alreadyLiked = uid in post.likedUserIds
            val updatedUsers = if (alreadyLiked) post.likedUserIds - uid else (post.likedUserIds + uid).distinct()
            db.collection("posts").document(post.id).update(
                mapOf(
                    "likedUserIds" to updatedUsers,
                    "likesCount" to updatedUsers.size.toLong(),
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

    suspend fun votePoll(post: SocialPost, optionIndex: Int): Result<Unit> {
        val path = "posts/${post.id}"
        return try {
            val uid = requireUserId()
            if (uid in post.votedUserIds) {
                return Result.failure(IllegalStateException("لقد صوّتت بالفعل في هذا الاستطلاع."))
            }
            if (optionIndex !in post.pollOptions.indices) {
                return Result.failure(IllegalArgumentException("خيار غير صالح."))
            }
            val key = optionIndex.toString()
            val updatedVotes = post.pollVotes.toMutableMap()
            updatedVotes[key] = (updatedVotes[key] ?: 0L) + 1L
            val updatedVoters = (post.votedUserIds + uid).distinct()
            db.collection("posts").document(post.id).update(
                mapOf(
                    "pollVotes" to updatedVotes,
                    "votedUserIds" to updatedVoters,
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

    suspend fun deletePost(postId: String): Result<Unit> {
        val path = "posts/$postId"
        return try {
            requireUserId()
            db.collection("posts").document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminModeratePost(
        postId: String,
        moderationStatus: String,
        pinned: Boolean
    ): Result<Unit> {
        val path = "posts/$postId"
        return try {
            requireUserId()
            val safeStatus = if (moderationStatus in listOf("approved", "pending_review", "removed")) {
                moderationStatus
            } else {
                "approved"
            }
            db.collection("posts").document(postId).update(
                mapOf(
                    "moderationStatus" to safeStatus,
                    "pinned" to pinned,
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

    suspend fun adminPublishAnnouncement(
        authorName: String,
        body: String,
        sourceReference: String
    ): Result<Unit> {
        val path = "posts"
        return try {
            val uid = requireUserId()
            val cleanBody = body.trim()
            if (cleanBody.length < 3) {
                return Result.failure(IllegalArgumentException("يرجى كتابة نص الإعلان (٣ أحرف على الأقل)."))
            }
            val postId = newSafeId("ann")
            db.collection("posts").document(postId).set(
                mapOf(
                    "authorId" to uid,
                    "authorName" to authorName.trim().ifBlank { "إدارة نور" }.take(60),
                    "authorVerified" to true,
                    "postType" to "text",
                    "body" to cleanBody.take(1200),
                    "hashtags" to listOf("#إعلان_رسمي"),
                    "pollQuestion" to "",
                    "pollOptions" to emptyList<String>(),
                    "pollVotes" to emptyMap<String, Long>(),
                    "votedUserIds" to emptyList<String>(),
                    "pinned" to true,
                    "likesCount" to 0L,
                    "likedUserIds" to emptyList<String>(),
                    "sourceReference" to sourceReference.trim().ifBlank { "رسالة إدارة نور الرسمية" }.take(200),
                    "moderationStatus" to "approved",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // ---- Blocked Users ----

    fun observeBlockedUsers(userId: String): Flow<List<BlockedUser>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/blocks"
        emitAll(
            db.collection("users").document(userId).collection("blocks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(BlockedUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun toggleBlockUser(targetUserId: String, targetName: String, currentlyBlocked: Boolean): Result<Unit> {
        val safeTarget = targetUserId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128).ifBlank { return Result.failure(IllegalArgumentException("معرّف غير صالح")) }
        return try {
            val uid = requireUserId()
            if (safeTarget == uid) {
                return Result.failure(IllegalArgumentException("لا يمكنك حظر حسابك الشخصي."))
            }
            val ref = db.collection("users").document(uid).collection("blocks").document(safeTarget)
            if (currentlyBlocked) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "blockedUserId" to safeTarget,
                        "blockedUserName" to targetName.trim().ifBlank { "مستخدم" }.take(60),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/self/blocks/$safeTarget")
            Result.failure(e)
        }
    }

    // ---- Support Tickets, Complaints & Suggestions ----

    fun observeMySupportTickets(userId: String): Flow<List<SupportTicket>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "support_tickets"
        emitAll(
            db.collection("support_tickets")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun submitSupportTicket(
        userName: String,
        ticketType: String,
        subject: String,
        message: String
    ): Result<Unit> {
        val path = "support_tickets"
        return try {
            val uid = requireUserId()
            val cleanSubj = subject.trim()
            val cleanMsg = message.trim()
            if (cleanSubj.length < 3 || cleanMsg.length < 8) {
                return Result.failure(IllegalArgumentException("يرجى إدخال عنوان واضح وتفاصيل الرسالة (٨ أحرف على الأقل)."))
            }
            val safeType = if (ticketType in listOf("support", "complaint", "suggestion", "bug")) ticketType else "support"
            val id = newSafeId("tkt")
            db.collection("support_tickets").document(id).set(
                mapOf(
                    "userId" to uid,
                    "userName" to userName.trim().ifBlank { "مسلم" }.take(60),
                    "ticketType" to safeType,
                    "subject" to cleanSubj.take(120),
                    "message" to cleanMsg.take(1200),
                    "status" to "open",
                    "responseNote" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeAllSupportTicketsForAdmin(): Flow<List<SupportTicket>> = flow {
        val expectedUid = auth.currentUser?.uid
        val path = "support_tickets"
        emitAll(
            db.collection("support_tickets")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, expectedUid)
                    throw error
                }
        )
    }

    suspend fun adminResolveSupportTicket(
        ticketId: String,
        status: String,
        responseNote: String
    ): Result<Unit> {
        val path = "support_tickets/$ticketId"
        return try {
            requireUserId()
            val safeStatus = if (status in listOf("open", "in_progress", "resolved")) status else "resolved"
            db.collection("support_tickets").document(ticketId).update(
                mapOf(
                    "status" to safeStatus,
                    "responseNote" to responseNote.trim().take(600),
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

    fun observePublicProfiles(): Flow<List<PublicUserProfile>> = flow {
        val expectedUid = auth.currentUser?.uid
        val path = "public_profiles"
        emitAll(
            db.collection("public_profiles")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PublicUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, expectedUid)
                    throw error
                }
        )
    }

    private fun handleFlowError(error: Throwable, op: OperationType, path: String, expectedUid: String?) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}
