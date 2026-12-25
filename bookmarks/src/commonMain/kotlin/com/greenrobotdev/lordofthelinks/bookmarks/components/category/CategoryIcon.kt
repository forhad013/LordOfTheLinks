package com.greenrobotdev.lordofthelinks.bookmarks.components.category

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.ui.graphics.vector.ImageVector

/** The icon of a basic category; a folder for the user's own. */
internal fun categoryIcon(name: String): ImageVector = when (name.trim().lowercase()) {
    "work & study" -> Icons.Outlined.WorkOutline
    "bills & documents" -> Icons.Outlined.Receipt
    "shopping" -> Icons.Outlined.ShoppingCart
    "books & media" -> Icons.AutoMirrored.Outlined.MenuBook
    "travel & places" -> Icons.Outlined.Place
    "home & food" -> Icons.Outlined.Home
    "health & fitness" -> Icons.Outlined.FavoriteBorder
    "fun" -> Icons.Outlined.Mood
    "personal" -> Icons.Outlined.Person
    else -> Icons.Outlined.Folder
}
