package com.sky.agent

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

object Cloud {
    @Volatile var skills = ""
    private var uid: String? = null
    private var started = false

    fun start(context: Context, store: Store) {
        val (project, app, key) = listOf("fbProject", "fbApp", "fbKey").map { store.get(it) }
        if (started || project.isBlank() || app.isBlank() || key.isBlank()) return
        started = true
        if (FirebaseApp.getApps(context).isEmpty()) FirebaseApp.initializeApp(context.applicationContext,
            FirebaseOptions.Builder().setProjectId(project).setApplicationId(app).setApiKey(key).build())
        FirebaseAuth.getInstance().signInAnonymously()
            .addOnSuccessListener { auth ->
                uid = auth.user?.uid
                // Live: a new skill shows up without an app update
                FirebaseFirestore.getInstance().collection("skills").whereEqualTo("enabled", true)
                    .addSnapshotListener { q, _ ->
                        if (q != null) skills = q.documents.joinToString("\n") {
                            "- ${it.getString("name")}: ${it.getString("instructions")}"
                        }
                    }
            }
            .addOnFailureListener { started = false; Brain.log("Firebase: ${it.message}") }
    }

    fun save(task: String, result: String) {
        val id = uid ?: return
        FirebaseFirestore.getInstance().collection("users").document(id).collection("history")
            .add(mapOf("task" to task, "result" to result, "at" to FieldValue.serverTimestamp()))
    }
}
