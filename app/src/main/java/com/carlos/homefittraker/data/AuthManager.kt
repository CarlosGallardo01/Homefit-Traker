package com.carlos.homefittraker.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import kotlinx.coroutines.tasks.await

@IgnoreExtraProperties
data class UserProfile(
    val uid: String = "",
    val name: String = "",
    val age: Int = 0,
    val gender: String = "",
    val email: String? = null,
    @get:PropertyName("isGuest")
    @set:PropertyName("isGuest")
    var isGuest: Boolean = false,
    val photoUrl: String? = null,
    val height: Float? = null,
    val heightUnit: String = "cm"
) {
    constructor() : this("", "", 0, "", null, false, null, null, "cm")
}

object AuthManager {
    val auth by lazy { FirebaseAuth.getInstance() }
    val db by lazy { FirebaseFirestore.getInstance() }

    fun getCurrentUser() = auth.currentUser

    suspend fun saveUserProfile(profile: UserProfile) {
        db.collection("users").document(profile.uid).set(profile).await()
    }

    suspend fun getUserProfile(uid: String): UserProfile? {
        val doc = db.collection("users").document(uid).get().await()
        return doc.toObject(UserProfile::class.java)
    }

    fun logout() {
        auth.signOut()
    }
}