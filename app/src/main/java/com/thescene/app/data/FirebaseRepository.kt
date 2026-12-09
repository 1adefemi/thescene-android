package com.thescene.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.firestore
import com.google.firebase.storage.storage
import com.google.firebase.storage.storageMetadata
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/**
 * Firestore layout
 *   usernames/{username}         { uid }                       — enforces unique usernames
 *   users/{uid}                  { name, username, email, followingOrgIds[], savedEventIds[], friendIds[] }
 *   users/{uid}/inbox/{id}       { fromUid, fromName, eventId, eventTitle, note, sentAt, read }
 *   orgs/{orgId}                 { name, description, category, adminIds[], followerCount }
 *   events/{eventId}             { orgId, orgName, title, description, category, location,
 *                                  startAt, endAt (epoch ms), freeFood, imageUrl, createdBy, savedCount }
 * Storage: eventImages/{eventId}  (flyers, resized to ≤1600px JPEG)
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FirebaseRepository(
    private val context: Context,
    scope: CoroutineScope,
) : SceneRepository {
    override val isDemo = false

    private val auth = Firebase.auth
    private val db = Firebase.firestore
    private val storage = Firebase.storage
    private val usersCol = db.collection("users")
    private val usernamesCol = db.collection("usernames")
    private val orgsCol = db.collection("orgs")
    private val eventsCol = db.collection("events")

    private val uid: StateFlow<String?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.uid) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }.stateIn(scope, SharingStarted.Eagerly, auth.currentUser?.uid)

    override val session: StateFlow<Session> = uid.flatMapLatest { id ->
        if (id == null) {
            flowOf<Session>(Session.SignedOut)
        } else {
            usersCol.document(id).listen().map { snap ->
                Session.SignedIn(snap?.takeIf { it.exists() }?.toUser() ?: fallbackUser(id))
            }
        }
    }.stateIn(scope, SharingStarted.Eagerly, if (auth.currentUser == null) Session.SignedOut else Session.Loading)

    override val events: StateFlow<List<Event>?> = uid.flatMapLatest { id ->
        if (id == null) {
            flowOf<List<Event>?>(null)
        } else {
            eventsCol.whereGreaterThanOrEqualTo("endAt", System.currentTimeMillis())
                .orderBy("endAt")
                .limit(500)
                .listen()
                .map { q -> q?.documents?.map { it.toEvent() }?.sortedBy { it.startAt } ?: emptyList() }
        }
    }.stateIn(scope, SharingStarted.Eagerly, null)

    override val orgs: StateFlow<List<Org>?> = uid.flatMapLatest { id ->
        if (id == null) {
            flowOf<List<Org>?>(null)
        } else {
            orgsCol.orderBy("name").listen().map { q -> q?.documents?.map { it.toOrg() } ?: emptyList() }
        }
    }.stateIn(scope, SharingStarted.Eagerly, null)

    override val friends: StateFlow<List<UserProfile>> = session
        .map { (it as? Session.SignedIn)?.user?.friendIds?.sorted() ?: emptyList() }
        .distinctUntilChanged()
        .flatMapLatest { ids ->
            if (ids.isEmpty()) {
                flowOf(emptyList<UserProfile>())
            } else {
                // Firestore "in" queries accept at most 30 values, so listen in chunks.
                val chunks = ids.chunked(30).map { chunk ->
                    usersCol.whereIn(FieldPath.documentId(), chunk).listen()
                        .map { q -> q?.documents?.map { it.toUser() } ?: emptyList() }
                }
                combine(chunks) { parts -> parts.toList().flatten().sortedBy { it.name.lowercase() } }
            }
        }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    override val inbox: StateFlow<List<InboxItem>> = uid.flatMapLatest { id ->
        if (id == null) {
            flowOf(emptyList<InboxItem>())
        } else {
            usersCol.document(id).collection("inbox")
                .orderBy("sentAt", Query.Direction.DESCENDING)
                .limit(100)
                .listen()
                .map { q -> q?.documents?.map { it.toInboxItem() } ?: emptyList() }
        }
    }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    // ---- Auth ------------------------------------------------------------------------------

    override suspend fun signIn(email: String, password: String) {
        require(email.isNotBlank() && password.isNotBlank()) { "Enter your email and password" }
        friendlyAuth { auth.signInWithEmailAndPassword(email.trim(), password).await() }
    }

    override suspend fun signUp(name: String, username: String, email: String, password: String) {
        require(name.isNotBlank()) { "Enter your name" }
        val handle = normalizeUsername(username)
        val user = friendlyAuth { auth.createUserWithEmailAndPassword(email.trim(), password).await() }.user
            ?: throw IllegalStateException("Sign up failed, try again")
        try {
            if (usernamesCol.document(handle).get().await().exists()) {
                throw IllegalArgumentException("@$handle is taken")
            }
            user.updateProfile(userProfileChangeRequest { displayName = name.trim() }).await()
            db.runBatch { batch ->
                batch.set(usernamesCol.document(handle), mapOf("uid" to user.uid))
                batch.set(
                    usersCol.document(user.uid),
                    mapOf(
                        "name" to name.trim(),
                        "username" to handle,
                        "email" to email.trim(),
                        "followingOrgIds" to emptyList<String>(),
                        "savedEventIds" to emptyList<String>(),
                        "friendIds" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
            }.await()
        } catch (e: Exception) {
            // Roll back the half-created account so the email can be reused.
            runCatching { user.delete().await() }
            throw e
        }
    }

    override suspend fun signOut() = auth.signOut()

    // ---- Saving & following ----------------------------------------------------------------

    override suspend fun toggleSave(eventId: String) {
        val me = requireUser()
        val saved = eventId in me.savedEventIds
        db.runBatch { batch ->
            batch.update(
                usersCol.document(me.uid), "savedEventIds",
                if (saved) FieldValue.arrayRemove(eventId) else FieldValue.arrayUnion(eventId),
            )
            batch.update(eventsCol.document(eventId), "savedCount", FieldValue.increment(if (saved) -1L else 1L))
        }.await()
    }

    override suspend fun toggleFollow(orgId: String) {
        val me = requireUser()
        val following = orgId in me.followingOrgIds
        db.runBatch { batch ->
            batch.update(
                usersCol.document(me.uid), "followingOrgIds",
                if (following) FieldValue.arrayRemove(orgId) else FieldValue.arrayUnion(orgId),
            )
            batch.update(orgsCol.document(orgId), "followerCount", FieldValue.increment(if (following) -1L else 1L))
        }.await()
    }

    // ---- Orgs & events ---------------------------------------------------------------------

    override suspend fun createOrg(name: String, description: String, category: Category): String {
        require(name.isNotBlank()) { "Give your org a name" }
        val me = requireUser()
        val ref = orgsCol.document()
        ref.set(
            mapOf(
                "name" to name.trim(),
                "description" to description.trim(),
                "category" to category.name,
                "adminIds" to listOf(me.uid),
                "followerCount" to 0,
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        return ref.id
    }

    override suspend fun postEvent(draft: EventDraft): String {
        val me = requireUser()
        val org = orgs.value?.firstOrNull { it.id == draft.orgId } ?: throw IllegalStateException("Pick an org")
        val ref = eventsCol.document()
        val imageUrl = draft.imageUri?.let { uri ->
            val imageRef = storage.reference.child("eventImages/${ref.id}")
            imageRef.putBytes(compress(uri), storageMetadata { contentType = "image/jpeg" }).await()
            imageRef.downloadUrl.await().toString()
        }
        ref.set(
            mapOf(
                "orgId" to org.id,
                "orgName" to org.name,
                "title" to draft.title.trim(),
                "description" to draft.description.trim(),
                "category" to draft.category.name,
                "location" to draft.location.trim(),
                "startAt" to draft.startAt,
                "endAt" to draft.endAt,
                "freeFood" to draft.freeFood,
                "imageUrl" to imageUrl,
                "createdBy" to me.uid,
                "savedCount" to 0,
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        return ref.id
    }

    override suspend fun deleteEvent(eventId: String) {
        eventsCol.document(eventId).delete().await()
        runCatching { storage.reference.child("eventImages/$eventId").delete().await() }
    }

    // ---- Friends & inbox -------------------------------------------------------------------

    override suspend fun addFriend(username: String) {
        val me = requireUser()
        val handle = normalizeUsername(username)
        val friendUid = usernamesCol.document(handle).get().await().getString("uid")
            ?: throw IllegalArgumentException("No one goes by @$handle")
        require(friendUid != me.uid) { "That's you!" }
        usersCol.document(me.uid).update("friendIds", FieldValue.arrayUnion(friendUid)).await()
    }

    override suspend fun removeFriend(uid: String) {
        val me = requireUser()
        usersCol.document(me.uid).update("friendIds", FieldValue.arrayRemove(uid)).await()
    }

    override suspend fun sendToFriends(event: Event, friendIds: List<String>, note: String) {
        require(friendIds.isNotEmpty()) { "Pick at least one friend" }
        val me = requireUser()
        val now = System.currentTimeMillis()
        db.runBatch { batch ->
            friendIds.forEach { friendId ->
                batch.set(
                    usersCol.document(friendId).collection("inbox").document(),
                    mapOf(
                        "fromUid" to me.uid,
                        "fromName" to me.name,
                        "eventId" to event.id,
                        "eventTitle" to event.title,
                        "note" to note,
                        "sentAt" to now,
                        "read" to false,
                    )
                )
            }
        }.await()
    }

    override suspend fun markRead(itemId: String) {
        val me = requireUser()
        usersCol.document(me.uid).collection("inbox").document(itemId).update("read", true).await()
    }

    // ---- Helpers ---------------------------------------------------------------------------

    private fun requireUser(): UserProfile =
        (session.value as? Session.SignedIn)?.user ?: throw IllegalStateException("Sign in first")

    private fun fallbackUser(id: String): UserProfile {
        val u = auth.currentUser
        return UserProfile(
            uid = id,
            name = u?.displayName ?: u?.email?.substringBefore("@") ?: "You",
            username = "",
            email = u?.email.orEmpty(),
        )
    }

    private suspend fun <T> friendlyAuth(block: suspend () -> T): T = try {
        block()
    } catch (e: FirebaseAuthWeakPasswordException) {
        throw IllegalArgumentException("Use a password with at least 6 characters")
    } catch (e: FirebaseAuthUserCollisionException) {
        throw IllegalArgumentException("That email already has an account. Try signing in.")
    } catch (e: FirebaseAuthInvalidUserException) {
        throw IllegalArgumentException("No account with that email")
    } catch (e: FirebaseAuthInvalidCredentialsException) {
        throw IllegalArgumentException("Wrong email or password")
    }

    /** Downscales a picked photo so flyers upload fast on campus Wi-Fi. */
    private suspend fun compress(uri: Uri): ByteArray = withContext(Dispatchers.IO) {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val longest = maxOf(info.size.width, info.size.height)
            if (longest > MAX_IMAGE_PX) {
                val scale = MAX_IMAGE_PX.toFloat() / longest
                decoder.setTargetSize((info.size.width * scale).toInt(), (info.size.height * scale).toInt())
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            out.toByteArray()
        }
    }

    private fun DocumentReference.listen(): Flow<DocumentSnapshot?> = callbackFlow {
        val registration = addSnapshotListener { snap, error ->
            if (error != null) Log.w(TAG, "Listen failed: $path", error)
            trySend(snap)
        }
        awaitClose { registration.remove() }
    }

    private fun Query.listen(): Flow<QuerySnapshot?> = callbackFlow {
        val registration = addSnapshotListener { snap, error ->
            if (error != null) Log.w(TAG, "Query listen failed", error)
            trySend(snap)
        }
        awaitClose { registration.remove() }
    }

    private companion object {
        const val TAG = "FirebaseRepository"
        const val MAX_IMAGE_PX = 1600
    }
}

// ---- Document mapping ------------------------------------------------------------------------

private fun DocumentSnapshot.stringSet(field: String): Set<String> =
    (get(field) as? List<*>)?.filterIsInstance<String>()?.toSet() ?: emptySet()

private fun DocumentSnapshot.toUser() = UserProfile(
    uid = id,
    name = getString("name").orEmpty(),
    username = getString("username").orEmpty(),
    email = getString("email").orEmpty(),
    followingOrgIds = stringSet("followingOrgIds"),
    savedEventIds = stringSet("savedEventIds"),
    friendIds = stringSet("friendIds"),
)

private fun DocumentSnapshot.toOrg() = Org(
    id = id,
    name = getString("name").orEmpty(),
    description = getString("description").orEmpty(),
    category = Category.from(getString("category")),
    adminIds = stringSet("adminIds").toList(),
    followerCount = (getLong("followerCount") ?: 0L).toInt().coerceAtLeast(0),
)

private fun DocumentSnapshot.toEvent() = Event(
    id = id,
    orgId = getString("orgId").orEmpty(),
    orgName = getString("orgName").orEmpty(),
    title = getString("title").orEmpty(),
    description = getString("description").orEmpty(),
    category = Category.from(getString("category")),
    location = getString("location").orEmpty(),
    startAt = getLong("startAt") ?: 0L,
    endAt = getLong("endAt") ?: 0L,
    freeFood = getBoolean("freeFood") == true,
    imageUrl = getString("imageUrl"),
    createdBy = getString("createdBy").orEmpty(),
    savedCount = (getLong("savedCount") ?: 0L).toInt().coerceAtLeast(0),
)

private fun DocumentSnapshot.toInboxItem() = InboxItem(
    id = id,
    fromUid = getString("fromUid").orEmpty(),
    fromName = getString("fromName").orEmpty(),
    eventId = getString("eventId").orEmpty(),
    eventTitle = getString("eventTitle").orEmpty(),
    note = getString("note").orEmpty(),
    sentAt = getLong("sentAt") ?: 0L,
    read = getBoolean("read") == true,
)
