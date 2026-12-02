@file:Suppress("FunctionNaming", "ktlint:standard:function-naming")

package com.github.adriianh.melo.util

import androidx.compose.runtime.Composable

@Composable
expect fun rememberIsScreenReaderEnabled(): Boolean
