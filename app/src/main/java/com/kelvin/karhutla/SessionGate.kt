package com.kelvin.karhutla

import android.content.Context
import com.google.firebase.auth.FirebaseAuth

object SessionGate {

    private const val PREFS = "local_session"

    private val demoEmails = setOf(
        "warga@demo.example",
        "admin@demo.example",
        "petugas@demo.example"
    )

    fun current(
        context: Context,
        db: FireDatabase
    ): User? {
        val prefs = context.getSharedPreferences(
            PREFS,
            Context.MODE_PRIVATE
        )

        val id = prefs.getLong("user_id", -1L)
        val user = db.getUser(id) ?: return null
        val firebaseUid = prefs.getString("firebase_uid", null)

        if (firebaseUid != null) {
            val authenticatedUid =
                FirebaseAuth.getInstance().currentUser?.uid

            return if (
                authenticatedUid == firebaseUid &&
                user.role == "Masyarakat"
            ) {
                user
            } else {
                null
            }
        }

        // Sesi tanpa Firebase hanya untuk akun demo.
        return if (user.email in demoEmails) user else null
    }

    fun saveFirebase(
        context: Context,
        user: User,
        uid: String
    ) {
        context.getSharedPreferences(
            PREFS,
            Context.MODE_PRIVATE
        ).edit()
            .putLong("user_id", user.id)
            .putString("firebase_uid", uid)
            .apply()
    }

    fun saveDemo(
        context: Context,
        user: User
    ) {
        context.getSharedPreferences(
            PREFS,
            Context.MODE_PRIVATE
        ).edit()
            .putLong("user_id", user.id)
            .remove("firebase_uid")
            .apply()
    }

    fun logout(context: Context) {
        FirebaseAuth.getInstance().signOut()

        context.getSharedPreferences(
            PREFS,
            Context.MODE_PRIVATE
        ).edit().clear().apply()
    }
}
