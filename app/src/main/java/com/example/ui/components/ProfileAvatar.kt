package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Face3
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AvatarPreset
import java.io.File
import java.io.FileOutputStream

@Composable
fun ProfileAvatarView(
    avatarUri: String,
    displayName: String,
    size: Dp = 52.dp,
    borderColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
    modifier: Modifier = Modifier
) {
    val preset = AvatarPreset.entries.firstOrNull { it.key == avatarUri }
    val showImage = avatarUri.isNotBlank() && preset == null

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                if (preset != null) IconCatalog.parseColor(preset.bgHex).copy(alpha = 0.16f)
                else MaterialTheme.colorScheme.primaryContainer
            )
            .border(1.5.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (showImage) {
            AsyncImage(
                model = avatarUri,
                contentDescription = "Ảnh đại diện của ${displayName.ifBlank { "bạn" }}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val icon = when (preset) {
                AvatarPreset.ELDER_MAN -> Icons.Rounded.Face
                AvatarPreset.ELDER_WOMAN -> Icons.Rounded.Face3
                AvatarPreset.OFFICE -> Icons.Rounded.Work
                AvatarPreset.BUSINESS -> Icons.Rounded.Storefront
                AvatarPreset.FAMILY -> Icons.Rounded.VolunteerActivism
                AvatarPreset.SAVINGS -> Icons.Rounded.Savings
                null -> Icons.Rounded.Person
            }
            val tint = if (preset != null) {
                IconCatalog.parseColor(preset.bgHex)
            } else {
                MaterialTheme.colorScheme.primary
            }
            Icon(
                imageVector = icon,
                contentDescription = "Ảnh đại diện",
                tint = tint,
                modifier = Modifier.size(size * 0.56f)
            )
        }
    }
}

fun persistAvatarToInternalStorage(context: Context, sourceUri: Uri): String? {
    return try {
        val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, sourceUri)
            ImageDecoder.decodeBitmap(source)
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(context.contentResolver, sourceUri)
        }
        val maxDim = 512
        val scaled = if (raw.width > maxDim || raw.height > maxDim) {
            val ratio = minOf(maxDim.toFloat() / raw.width, maxDim.toFloat() / raw.height)
            Bitmap.createScaledBitmap(
                raw,
                (raw.width * ratio).toInt().coerceAtLeast(1),
                (raw.height * ratio).toInt().coerceAtLeast(1),
                true
            )
        } else {
            raw
        }
        context.filesDir.listFiles { f -> f.name.startsWith("profile_avatar_") }?.forEach { it.delete() }
        val outFile = File(context.filesDir, "profile_avatar_${System.currentTimeMillis()}.jpg")
        FileOutputStream(outFile).use { fos ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 88, fos)
        }
        Uri.fromFile(outFile).toString()
    } catch (_: Exception) {
        null
    }
}
