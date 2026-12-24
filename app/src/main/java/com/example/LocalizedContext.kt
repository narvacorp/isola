package com.example

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources

/** Tracks resource configuration changes even when strings are read inside callbacks or semantics. */
@Composable
internal fun localizedContext(): Context {
    LocalResources.current
    return LocalContext.current
}
