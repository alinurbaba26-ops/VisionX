package com.visionx.app

import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Blue = Color(0xFF1E6BFF)
val BlueSoft = Color(0xFFEAF1FF)
val Ink = Color(0xFF0B1B3A)
val White = Color.White

data class Feature(val title: String, val desc: String, val icon: ImageVector, val needsPhoto: Boolean)

val features = listOf(
    Feature("Фото жасау", "Сипаттама бойынша жаңа сурет", Icons.Filled.AddPhotoAlternate, false),
    Feature("Фото өңдеу", "Түс, жарық, кесу, сүзгілер", Icons.Filled.Tune, true),
    Feature("Видео жасау", "Суреттен немесе мәтіннен видео", Icons.Filled.Videocam, false),
    Feature("Фотоны жандандыру", "Суретке қозғалыс қосу", Icons.Filled.Animation, true),
    Feature("Сапасын арттыру", "Анықтықты және ажыратымдылықты көтеру", Icons.Filled.HighQuality, true),
    Feature("Аниме жасау", "Суретті аниме стиліне келтіру", Icons.Filled.AutoAwesome, true),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(primary = Blue, onPrimary = White, background = White, surface = White)
            ) { App() }
        }
    }
}

@Composable
fun App() {
    var current by remember { mutableStateOf<Feature?>(null) }
    BackHandler(enabled = current != null) { current = null }
    Surface(Modifier.fillMaxSize(), color = White) {
        val f = current
        if (f == null) HomeScreen { current = it } else FeatureScreen(f) { current = null }
    }
}

@Composable
fun HomeScreen(onOpen: (Feature) -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(20.dp)) {
        Text("VISION X", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Blue)
        Text("Қандай шығармашылық жасаймыз?", fontSize = 15.sp, color = Ink.copy(alpha = .65f))
        Spacer(Modifier.height(20.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(features) { f ->
                Column(
                    Modifier.clip(RoundedCornerShape(20.dp)).background(BlueSoft)
                        .clickable { onOpen(f) }.padding(16.dp).heightIn(min = 140.dp)
                ) {
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Blue), contentAlignment = Alignment.Center) {
                        Icon(f.icon, null, tint = White)
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(f.title, fontWeight = FontWeight.Bold, color = Ink, fontSize = 16.sp)
                    Text(f.desc, color = Ink.copy(alpha = .65f), fontSize = 12.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeatureScreen(f: Feature, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var uri by remember { mutableStateOf<Uri?>(null) }
    var prompt by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri = it }
    val bitmap = remember(uri) {
        uri?.let { runCatching { ctx.contentResolver.openInputStream(it)?.use(BitmapFactory::decodeStream) }.getOrNull() }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        TopAppBar(
            title = { Text(f.title, fontWeight = FontWeight.Bold) },
            navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = White)
        )
        if (f.title == "Фото өңдеу") { EditorContent(); return@Column }
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (f.needsPhoto) {
                Box(
                    Modifier.fillMaxWidth().height(280.dp).clip(RoundedCornerShape(20.dp)).background(BlueSoft)
                        .clickable { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    contentAlignment = Alignment.Center
                ) {
                    if (bitmap != null) Image(bitmap.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                    else Text("Сурет таңдау үшін басыңыз", color = Blue, fontWeight = FontWeight.SemiBold)
                }
            }
            if (f.title == "Фото жасау" || f.title == "Видео жасау") {
                OutlinedTextField(prompt, { prompt = it }, Modifier.fillMaxWidth(), label = { Text("Не істеу керек?") })
            }
            Button(
                onClick = {
                    status = if (f.needsPhoto && uri == null) "Алдымен сурет таңдаңыз." else "Өңдеу қызметі әлі қосылмаған (келесі қадам)."
                },
                Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)
            ) { Text("Бастау", fontWeight = FontWeight.Bold) }
            if (status.isNotEmpty()) Text(status, color = Ink.copy(alpha = .7f))
        }
    }
}
