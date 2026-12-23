package com.techlads.composetv

import androidx.activity.ComponentActivity
import androidx.activity.addCallback

fun ComponentActivity.registerOnBackPress(onBackPress: () -> Unit) {
    onBackPressedDispatcher.addCallback(this) {
        onBackPress()
    }
}