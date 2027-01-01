package com.haider.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.media3.exoplayer.ExoPlayer
import com.haider.tv.ui.HeiderTvApp

class MainActivity : ComponentActivity() {

    private lateinit var exoPlayer: ExoPlayer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        exoPlayer = ExoPlayer.Builder(this).build()

        setContent {
            HeiderTvApp(exoPlayer = exoPlayer)
        }
    }

    override fun onDestroy() {
        exoPlayer.release()
        super.onDestroy()
    }
}
