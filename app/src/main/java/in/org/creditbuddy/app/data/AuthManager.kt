package `in`.org.creditbuddy.app.data

import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.tasks.await

object AuthManager {
    const val WEB_CLIENT_ID = "749085018510-118cnlkrdvgfqgjjufc9rhrimsh5g6ha.apps.googleusercontent.com"

    fun getGoogleSignInClient(context: Context): GoogleSignInClient {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(WEB_CLIENT_ID)
            .requestEmail()
            .build()
        return GoogleSignIn.getClient(context, gso)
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
     * Prevents dual-login account splitting where phone and Google end up on different Firestore docs.
     */
    suspend fun linkGoogleToCurrentUser(idToken: String): Result<FirebaseUser> {
        val current = FirebaseAuth.getInstance().currentUser
            ?: return Result.failure(Exception("Sign in first before linking Google."))
        return try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val authResult = current.linkWithCredential(credential).await()
            val linked = authResult.user ?: current
            Result.success(linked)
        } catch (e: FirebaseAuthUserCollisionException) {
            Result.failure(Exception("This Google account is already linked to another profile. Use a different Google account or enter your email manually."))
        } catch (e: Exception) {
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
