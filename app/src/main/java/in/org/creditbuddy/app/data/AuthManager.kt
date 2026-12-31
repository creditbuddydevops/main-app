package `in`.org.creditbuddy.app.data

import android.content.Context
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.tasks.await

class GoogleAccountCollisionException(
    val idToken: String,
    message: String = "This Google account already exists; merging accounts."
) : Exception(message)

object AuthManager {
    const val WEB_CLIENT_ID = "749085018510-118cnlkrdvgfqgjjufc9rhrimsh5g6ha.apps.googleusercontent.com"

    fun getGoogleSignInClient(context: Context): GoogleSignInClient {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(WEB_CLIENT_ID)
            .requestEmail()
            .build()
        return GoogleSignIn.getClient(context, gso)
    }

    fun getLinkedEmail(user: FirebaseUser?): String {
        if (user == null) return ""
        val googleEmail = user.providerData
            .firstOrNull { it.providerId == "google.com" }
            ?.email
            ?.trim()
            .orEmpty()
        return googleEmail.ifBlank { user.email?.trim().orEmpty() }
    }

    fun hasGoogleProvider(user: FirebaseUser?): Boolean {
        return user?.providerData?.any { it.providerId == "google.com" } == true
    }

    fun getLinkedPhone(user: FirebaseUser?): String {
        val raw = user?.phoneNumber.orEmpty()
        val digits = raw.filter { it.isDigit() }
        return if (digits.length >= 10) digits.takeLast(10) else ""
    }

    suspend fun refreshCurrentUser(): FirebaseUser? {
        val current = FirebaseAuth.getInstance().currentUser ?: return null
        return runCatching {
            current.reload().await()
            FirebaseAuth.getInstance().currentUser
        }.getOrDefault(current)
    }

    suspend fun firebaseAuthWithGoogle(idToken: String): Result<FirebaseUser?> {
        return try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val authResult = FirebaseAuth.getInstance().signInWithCredential(credential).await()
            Result.success(authResult.user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Links a Google credential to the CURRENT signed-in Firebase user without switching UIDs.
     * Throws GoogleAccountCollisionException when this Google account already exists so the
     * ViewModel can merge both verified accounts on the server into one single UID.
     */
    suspend fun linkGoogleToCurrentUser(idToken: String): Result<FirebaseUser> {
        val current = FirebaseAuth.getInstance().currentUser
            ?: return Result.failure(Exception("Sign in first before linking Google."))
        return try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val authResult = current.linkWithCredential(credential).await()
            val linked = authResult.user ?: current
            Result.success(linked)
        } catch (_: FirebaseAuthUserCollisionException) {
            Result.failure(GoogleAccountCollisionException(idToken))
        } catch (_: Exception) {
            Result.failure(Exception("Could not link Google account right now."))
        }
    }

    suspend fun updateDisplayName(name: String) {
        val current = FirebaseAuth.getInstance().currentUser ?: return
        val clean = name.trim().take(120)
        if (clean.isBlank() || clean == "Member") return
        runCatching {
            val req = UserProfileChangeRequest.Builder()
                .setDisplayName(clean)
                .build()
            current.updateProfile(req).await()
        }
    }

    fun getCurrentUser(): FirebaseUser? {
        return FirebaseAuth.getInstance().currentUser
    }

    fun signOut(context: Context) {
        FirebaseAuth.getInstance().signOut()
        getGoogleSignInClient(context).signOut()
    }
}
