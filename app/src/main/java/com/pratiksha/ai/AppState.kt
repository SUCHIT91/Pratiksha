package com.pratiksha.ai

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Screen ke status ke liye: Paruu sun rahi hai ya bol rahi hai. */
object AppState {
    var listening by mutableStateOf(false)
    var speaking by mutableStateOf(false)
}
