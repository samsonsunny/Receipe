package com.samson.receipe.ui

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatRecipeDate(epochMillis: Long): String =
    SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(epochMillis))
