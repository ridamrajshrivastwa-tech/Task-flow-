package com.example.auth

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

const val LOCAL_OFFLINE_UID = "local_offline"

fun isFirebaseAvailable(context: Context): Boolean = runCatching {
    val appCtx = context.applicationContext
    if (FirebaseApp.getApps(appCtx).isNotEmpty()) return@runCatching true
    FirebaseApp.initializeApp(appCtx) != null
}.getOrDefault(false)

fun safeFirebaseAuth(context: Context): FirebaseAuth? {
    if (!isFirebaseAvailable(context)) return null
    return runCatching { Firebase.auth }.getOrNull()
}

fun safeCurrentUser(context: Context): FirebaseUser? = safeFirebaseAuth(context)?.currentUser
