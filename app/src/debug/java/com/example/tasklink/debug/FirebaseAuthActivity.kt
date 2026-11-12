package com.example.tasklink.debug

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import com.example.tasklink.ui.auth.FirebaseAuthScreen
import com.example.tasklink.ui.theme.TaskLinkTheme
class FirebaseAuthTestActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            TaskLinkTheme {
                FirebaseAuthScreen()
            }
        }
    }
}