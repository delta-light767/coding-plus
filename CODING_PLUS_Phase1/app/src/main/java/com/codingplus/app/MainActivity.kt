package com.codingplus.app

import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codingplus.app.ide.PythonRunner
import com.codingplus.app.ui.IdeScreen

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PythonRunner.initialize(this)
        setContent { CodingPlusTheme { IdeScreen() } }
    }
}

@Composable
private fun CodingPlusTheme(content: @Composable () -> Unit) {
    val colors = darkColorScheme(
        primary = Color(0xFF39C6FF),
        secondary = Color(0xFF00D4B8),
        background = Color(0xFF080D18),
        surface = Color(0xFF111A2B)
    )
    MaterialTheme(colorScheme = colors, content = content)
}
