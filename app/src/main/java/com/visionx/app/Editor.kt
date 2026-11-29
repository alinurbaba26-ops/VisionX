package com.visionx.app

import android.content.ContentValues
import android.content.Context
import android.graphics.*
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

enum class Filter(val label: String) { NONE("Қалыпты"), BW("Ақ-қара"), WARM("Жылы"), COOL("Салқын"), SEPIA("Сепия") }

class EditState(
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val saturation: Float = 1f,
    val rotation: Int = 0,
    val filter: Filter = Filter.NONE
)

fun render(src: Bitmap, s: EditState): Bitmap {
    val m = Matrix().apply { postRotate(s.rotation.toFloat()) }
    val rotated = Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
    val out = Bitmap.createBitmap(rotated.width, rotated.height, Bitmap.Config.ARGB_8888)

    val cm = ColorMatrix()
    cm.setSaturation(if (s.filter == Filter.BW) 0f else s.saturation)
    val c = s.contrast
    val t = (1f - c) * 128f + s.brightness
    cm.postConcat(ColorMatrix(floatArrayOf(
        c, 0f, 0f, 0f, t,
        0f, c, 0f, 0f, t,
        0f, 0f, c, 0f, t,
        0f, 0f, 0f, 1f, 0f)))
    when (s.filter) {
        Filter.WARM -> cm.postConcat(ColorMatrix(floatArrayOf(
            1.1f, 0f, 0f, 0f, 8f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 0.9f, 0f, -8f, 0f, 0f, 0f, 1f, 0f)))
        Filter.COOL -> cm.postConcat(ColorMatrix(floatArrayOf(
            0.9f, 0f, 0f, 0f, -8f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1.1f, 0f, 8f, 0f, 0f, 0f, 1f, 0f)))
        Filter.SEPIA -> cm.postConcat(ColorMatrix(floatArrayOf(
            0.393f, 0.769f, 0.189f, 0f, 0f, 0.349f, 0.686f, 0.168f, 0f, 0f,
            0.272f, 0.534f, 0.131f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)))
        else -> {}
    }
    val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = ColorMatrixColorFilter(cm) }
    Canvas(out).drawBitmap(rotated, 0f, 0f, paint)
    return out
}

fun saveToGallery(ctx: Context, bmp: Bitmap): Boolean = runCatching {
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "VisionX_${System.currentTimeMillis()}.jpg")
        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
        if (Build.VERSION.SDK_INT >= 29) put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/VisionX")
    }
    val uri = ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)!!
    ctx.contentResolver.openOutputStream(uri)!!.use { bmp.compress(Bitmap.CompressFormat.JPEG, 95, it) }
    true
}.getOrDefault(false)

@Composable
fun EditorContent() {
    val ctx = LocalContext.current
    var uri by remember { mutableStateOf<Uri?>(null) }
    var brightness by remember { mutableStateOf(0f) }
    var contrast by remember { mutableStateOf(1f) }
    var saturation by remember { mutableStateOf(1f) }
    var rotation by remember { mutableStateOf(0) }
    var filter by remember { mutableStateOf(Filter.NONE) }
    var showOriginal by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) {
        uri = it; brightness = 0f; contrast = 1f; saturation = 1f; rotation = 0; filter = Filter.NONE
    }
    val original = remember(uri) {
        uri?.let {
            runCatching {
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                ctx.contentResolver.openInputStream(it)?.use { s -> BitmapFactory.decodeStream(s, null, opts) }
            }.getOrNull()
        }
    }
    val state = EditState(brightness, contrast, saturation, rotation, filter)
    val shown = remember(original, brightness, contrast, saturation, rotation, filter, showOriginal) {
        original?.let { if (showOriginal) render(it, EditState(rotation = rotation)) else render(it, state) }
    }

    Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier.fillMaxWidth().height(320.dp).clip(RoundedCornerShape(20.dp)).background(BlueSoft)
                .clickable { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            contentAlignment = Alignment.Center
        ) {
            if (shown != null) Image(shown.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            else Text("Сурет таңдау үшін басыңыз", color = Blue, fontWeight = FontWeight.SemiBold)
        }
        if (original != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton({ rotation = (rotation + 90) % 360 }, Modifier.weight(1f)) { Text("Бұру") }
                OutlinedButton({ showOriginal = !showOriginal }, Modifier.weight(1f)) {
                    Text(if (showOriginal) "Кейін" else "Дейін")
                }
            }
            Text("Жарықтық", fontWeight = FontWeight.SemiBold)
            Slider(brightness, { brightness = it }, valueRange = -100f..100f)
            Text("Контраст", fontWeight = FontWeight.SemiBold)
            Slider(contrast, { contrast = it }, valueRange = 0.5f..1.5f)
            Text("Қанықтық", fontWeight = FontWeight.SemiBold)
            Slider(saturation, { saturation = it }, valueRange = 0f..2f)
            Text("Сүзгілер", fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Filter.values().forEach { f ->
                    FilterChip(filter == f, { filter = f }, { Text(f.label, maxLines = 1) })
                }
            }
            Button(
                onClick = {
                    msg = if (saveToGallery(ctx, render(original, state))) "Галереяға сақталды (Pictures/VisionX)." else "Сақтау сәтсіз болды."
                },
                Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)
            ) { Text("Галереяға сақтау", fontWeight = FontWeight.Bold) }
            if (msg.isNotEmpty()) Text(msg)
        }
    }
}
