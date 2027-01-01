package com.jarvis.ai

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private data class ChatLine(val fromUser: Boolean, val text: String)
private val characters = listOf("Sakura" to "🌸", "Luna" to "🌙", "Yuki" to "❄️", "Mia" to "💗")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { JarvisScreen() }
    }
}

@Composable
private fun JarvisScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("jarvis", 0) }
    var character by remember { mutableStateOf(prefs.getString("character", "Sakura") ?: "Sakura") }
    var provider by remember { mutableStateOf(prefs.getString("provider", "Gemini") ?: "Gemini") }
    var openAiKey by remember { mutableStateOf(prefs.getString("openai", "") ?: "") }
    var geminiKey by remember { mutableStateOf(prefs.getString("gemini", "") ?: "") }
    var showSettings by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val messages = remember { mutableStateListOf(ChatLine(false, "Hi! I'm $character 💕 Your AI companion. What shall we do today?")) }
    val scope = rememberCoroutineScope()
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(Unit) {
        val engine = TextToSpeech(context) { status -> if (status == TextToSpeech.SUCCESS) tts?.language = Locale.US }
        tts = engine
        onDispose { engine.stop(); engine.shutdown() }
    }
    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) input = spoken
    }
    val gradient = Brush.linearGradient(listOf(Color(0xFF17152C), Color(0xFF30204A), Color(0xFF151B32)))
    MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFFE7A9D8), background = Color(0xFF17152C), surface = Color(0xFF26233D))) {
        Column(Modifier.fillMaxSize().background(gradient).padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text("JARVIS", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Black)
                    Text("YOUR AI COMPANION", color = Color(0xFFD8B5E8), fontSize = 10.sp, letterSpacing = 3.sp)
                }
                Text("⚙️", fontSize = 25.sp, modifier = Modifier.clickable { showSettings = true }.padding(8.dp))
            }
            Spacer(Modifier.height(14.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Color(0x552F294A)), shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("MEET YOUR COMPANION", color = Color(0xFFE8BDEB), fontSize = 10.sp, letterSpacing = 2.sp)
                    Text(characters.firstOrNull { it.first == character }?.second ?: "🌸", fontSize = 76.sp)
                    Text(character, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text("I'm here whenever you need me ✨", color = Color.LightGray, fontSize = 12.sp)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        characters.forEach { (name, emoji) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f).background(if (name == character) Color(0xFF75527F) else Color(0x443F3A58), RoundedCornerShape(14.dp)).clickable {
                                character = name; prefs.edit().putString("character", name).apply()
                            }.padding(8.dp)) {
                                Text(emoji, fontSize = 23.sp); Text(name, color = Color.White, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("CONVERSATION", color = Color(0xFFE8BDEB), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text(provider, color = Color(0xFFB7A7D5), fontSize = 11.sp)
            }
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
                items(messages) { line ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (line.fromUser) Arrangement.End else Arrangement.Start) {
                        Surface(color = if (line.fromUser) Color(0xFF684A79) else Color(0xFF302C49), shape = RoundedCornerShape(16.dp), modifier = Modifier.widthIn(max = 300.dp)) {
                            Text(line.text, color = Color.White, modifier = Modifier.padding(12.dp), fontSize = 14.sp)
                        }
                    }
                }
                if (busy) item { Text("$character is thinking…", color = Color.LightGray) }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Surface(color = Color(0xFF29253F), shape = RoundedCornerShape(18.dp), modifier = Modifier.weight(1f)) {
                    BasicTextField(value = input, onValueChange = { input = it }, modifier = Modifier.padding(14.dp).fillMaxWidth(), textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 14.sp), decorationBox = { inner -> if (input.isEmpty()) Text("Message your assistant…", color = Color.Gray); inner() })
                }
                IconButton(onClick = {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
                    runCatching { speechLauncher.launch(intent) }
                }) { Icon(Icons.Default.Mic, "Speak", tint = Color.White) }
                IconButton(enabled = !busy && input.isNotBlank(), onClick = {
                    val question = input.trim(); input = ""; messages.add(ChatLine(true, question)); busy = true
                    scope.launch {
                        try {
                            val key = if (provider == "OpenAI") openAiKey else geminiKey
                            val answer = withContext(Dispatchers.IO) { AssistantApi.ask(provider, key, question) }
                            messages.add(ChatLine(false, answer)); tts?.speak(answer, TextToSpeech.QUEUE_FLUSH, null, "jarvis-reply")
                        } catch (e: Exception) { messages.add(ChatLine(false, e.message ?: "Something went wrong.")) }
                        busy = false
                    }
                }) { Icon(Icons.Default.Send, "Send", tint = Color(0xFFE7A9D8)) }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = {
                if (!Settings.canDrawOverlays(context)) {
                    context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")))
                } else context.startService(Intent(context, AssistantOverlayService::class.java))
            }, modifier = Modifier.fillMaxWidth()) { Text("✨  Enable floating companion") }
        }
        if (showSettings) AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text("Jarvis settings") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("AI provider")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Gemini", "OpenAI").forEach { p -> FilterChip(selected = provider == p, onClick = { provider = p; prefs.edit().putString("provider", p).apply() }, label = { Text(p) }) }
                    }
                    Text("Gemini API key")
                    OutlinedTextField(geminiKey, { geminiKey = it }, singleLine = true, placeholder = { Text("Paste Gemini key") })
                    Text("OpenAI API key")
                    OutlinedTextField(openAiKey, { openAiKey = it }, singleLine = true, placeholder = { Text("Paste OpenAI key") })
                    Text("Keys are stored on this device. Do not share your APK with keys saved.", fontSize = 11.sp)
                }
            },
            confirmButton = { TextButton(onClick = { prefs.edit().putString("gemini", geminiKey).putString("openai", openAiKey).putString("provider", provider).apply(); showSettings = false }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { showSettings = false }) { Text("Cancel") } }
        )
    }
}
