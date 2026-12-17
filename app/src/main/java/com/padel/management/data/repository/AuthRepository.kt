package com.padel.management.data.repository

import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.padel.management.data.model.User
import com.padel.management.data.model.UserRole
import com.padel.management.data.remote.FirebaseProvider
import com.padel.management.utils.Constants

/** Email/password sign-in, sign-up and the signed-in user's profile (users/{uid}). */
class AuthRepository(
    private val auth: FirebaseAuth = FirebaseProvider.auth,
    private val db: FirebaseFirestore = FirebaseProvider.firestore
) {

    val isSignedIn: Boolean get() = auth.currentUser != null

    /** Signs in and resolves to the user's profile (needed for the role). */
    fun login(email: String, password: String): Task<User> =
        auth.signInWithEmailAndPassword(email.trim(), password)
            .onSuccessTask { getProfile() }

    /**
     * Creates the Firebase account, then its users/{uid} document.
     * Security rules only accept role = player here; owners are promoted in the console.
     * If the profile cannot be written the new account is deleted, so the user can retry.
     */
    fun signUp(name: String, email: String, phone: String, birthdate: Long, password: String): Task<User> =
        auth.createUserWithEmailAndPassword(email.trim(), password)
            .onSuccessTask { result ->
                val firebaseUser = result.user!!
                val user = User(
                    uid = firebaseUser.uid,
                    name = name.trim(),
                    // Rules compare this to the token's email, so use Firebase's copy.
                    email = firebaseUser.email ?: email.trim(),
                    phone = phone.trim(),
                    birthdate = birthdate,
                    role = UserRole.PLAYER
                )
                db.collection(Constants.USERS).document(user.uid).set(user)
                    .continueWithTask { write ->
                        if (write.isSuccessful) {
                            Tasks.forResult(user)
                        } else {
                            val error = write.exception!!
                            firebaseUser.delete().continueWithTask { Tasks.forException<User>(error) }
                        }
                    }
            }

    /** Firebase sends the reset link; it does not reveal whether the email exists. */
    fun sendPasswordReset(email: String): Task<Void> =
        auth.sendPasswordResetEmail(email.trim())

    /** The signed-in user's profile. A missing document counts as a player. */
    fun getProfile(): Task<User> {
        val firebaseUser = auth.currentUser
            ?: return Tasks.forException(IllegalStateException("Sign in first"))
        return db.collection(Constants.USERS).document(firebaseUser.uid).get()
            .onSuccessTask { snapshot ->
                val user = snapshot.toObject(User::class.java)
                    ?: User(uid = firebaseUser.uid, email = firebaseUser.email.orEmpty())
                Tasks.forResult(user)
            }
    }

    fun logout() = auth.signOut()
}
