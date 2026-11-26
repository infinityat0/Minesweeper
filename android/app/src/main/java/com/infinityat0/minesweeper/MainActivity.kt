package com.infinityat0.minesweeper

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.infinityat0.minesweeper.ui.MinesweeperScreen
import com.infinityat0.minesweeper.ui.MinesweeperTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            MinesweeperTheme {
                MinesweeperScreen()
            }
        }
    }
}
