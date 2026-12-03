package com.ahs.cloud

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.ahs.cloud.ui.AhsCloudApp
import com.ahs.cloud.ui.theme.AhsCloudTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AhsCloudTheme {
                AhsCloudApp()
            }
        }
    }
}
