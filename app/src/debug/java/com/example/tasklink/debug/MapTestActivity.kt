package com.example.tasklink.debug

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.tasklink.ui.location.LocationScreen
import com.example.tasklink.ui.theme.TaskLinkTheme

class MapTestActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            TaskLinkTheme {
                LocationScreen()
            }
        }
    }
}