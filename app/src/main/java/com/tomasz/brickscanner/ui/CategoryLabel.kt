package com.tomasz.brickscanner.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.tomasz.brickscanner.R
import com.tomasz.brickscanner.data.ScanCategory

@Composable
fun ScanCategory.label(): String = when (this) {
    ScanCategory.AUTO -> stringResource(R.string.category_auto)
    ScanCategory.PARTS -> stringResource(R.string.category_parts)
    ScanCategory.SETS -> stringResource(R.string.category_sets)
    ScanCategory.FIGS -> stringResource(R.string.category_figs)
}
