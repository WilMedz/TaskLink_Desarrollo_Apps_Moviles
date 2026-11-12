package com.example.tasklink

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import com.example.tasklink.ui.navigation.TaskLinkNavigation
import com.example.tasklink.util.AppRole
import com.example.tasklink.util.SessionManager
import com.example.tasklink.ui.theme.TaskLinkTheme
class MainActivity : ComponentActivity() {

    private var openedRole: AppRole? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val role = readLocalRole()

        if (role == null) {
            closeSession()
            return
        }

        openedRole = role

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

        if (!isFinishing && readLocalRole() != openedRole) {
            closeSession()
        }
    }

    private fun readLocalRole(): AppRole? {
        val storage = TaskLinkApp.get().storage()
        val token = storage.getToken()

        if (token.isNullOrBlank()) {
            return null
        }

        return AppRole.fromValue(storage.getRol())
    }

    private fun closeSession() {
        SessionManager.cerrarSesion(this)
        finish()
    }
}