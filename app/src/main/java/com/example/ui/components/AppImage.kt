package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.util.ImageUtils
import coil.compose.AsyncImage
import java.io.File

@Composable
fun AppImage(
    imagePathOrRes: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current

    val initialModel: Any = remember(imagePathOrRes) {
        if (imagePathOrRes.isBlank()) {
            R.drawable.img_suit_ink_blue_1785379104461
        } else if (imagePathOrRes.startsWith("content://")) {
            android.net.Uri.parse(imagePathOrRes)
        } else if (imagePathOrRes.startsWith("file://")) {
            val path = imagePathOrRes.removePrefix("file://")
            val file = File(path)
            if (file.exists()) file else android.net.Uri.parse(imagePathOrRes)
        } else if (imagePathOrRes.startsWith("/")) {
            val file = File(imagePathOrRes)
            if (file.exists()) file else {
                val id = context.resources.getIdentifier(imagePathOrRes, "drawable", context.packageName)
                if (id != 0) id else R.drawable.img_suit_ink_blue_1785379104461
            }
        } else if (imagePathOrRes.startsWith("http://") || imagePathOrRes.startsWith("https://")) {
            imagePathOrRes
        } else {
            val id = context.resources.getIdentifier(imagePathOrRes, "drawable", context.packageName)
            if (id != 0) id else R.drawable.img_suit_ink_blue_1785379104461
        }
    }

    var currentModel by remember(imagePathOrRes) { mutableStateOf(initialModel) }

    LaunchedEffect(imagePathOrRes) {
        if (imagePathOrRes.startsWith("content://")) {
            val persistentPath = ImageUtils.getPersistentImagePath(context, imagePathOrRes)
            if (persistentPath.isNotBlank() && !persistentPath.startsWith("content://")) {
                currentModel = File(persistentPath)
            }
        }
    }

    if (currentModel is Int) {
        Image(
            painter = painterResource(id = currentModel as Int),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )
    } else {
        AsyncImage(
            model = currentModel,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale,
            error = painterResource(id = R.drawable.img_suit_ink_blue_1785379104461),
            placeholder = painterResource(id = R.drawable.img_suit_ink_blue_1785379104461)
        )
    }
}

@Composable
fun AppImage(
    imageModel: Any,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    if (imageModel is Int) {
        Image(
            painter = painterResource(id = imageModel),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )
    } else {
        AppImage(
            imagePathOrRes = imageModel.toString(),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )
    }
}

