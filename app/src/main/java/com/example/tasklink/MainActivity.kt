package com.example.tasklink

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.tasklink.ui.navigation.TaskLinkNavigation
import com.example.tasklink.ui.theme.TaskLinkTheme
import com.example.tasklink.util.AppRole
import com.example.tasklink.util.SessionManager
import com.google.firebase.auth.FirebaseAuth

class MainActivity : ComponentActivity() {

    private var openedRole: AppRole? = null
    private var openedUid: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val role = readLocalRole()

        if (role == null) {
            closeSession()
            return
        }

        openedRole = role
        openedUid = FirebaseAuth.getInstance().currentUser?.uid

        setContent {
            TaskLinkTheme {
                TaskLinkNavigation(
                    role = role,
                    onLogout = {
                        closeSession()
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()

        if (isFinishing) {
            return
        }

        val currentRole = readLocalRole()
        val currentUid = FirebaseAuth.getInstance().currentUser?.uid

        if (
            currentRole == null ||
            currentRole != openedRole ||
            currentUid != openedUid
        ) {
            closeSession()
        }
    }

    private fun readLocalRole(): AppRole? {
        val storage = TaskLinkApp.get().storage()

        if (storage.getToken().isNullOrBlank()) {
            return null
        }

        val user = FirebaseAuth.getInstance().currentUser
            ?: return null

        if (storage.getFirebaseUid() != user.uid) {
            return null
        }

        return AppRole.fromValue(storage.getRol())
    }

    private fun closeSession() {
        SessionManager.cerrarSesion(this)
        finish()
    }
}