package com.ultron.prime

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

private val Bg = Color(0xFF080A10)
private val Panel = Color(0xFF151923)
private val Red = Color(0xFFFF304F)
private val Cyan = Color(0xFF54DDE8)

class MainActivity : ComponentActivity() {
    private var tts: TextToSpeech? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) tts?.language = Locale("mr", "IN")
        }
        setContent { UltronApp(onSpeak = { tts?.speak(it, TextToSpeech.QUEUE_FLUSH, null, "ultron_reply") }) }
    }
    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}

data class ChatLine(val role: String, val text: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UltronApp(onSpeak: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var serverUrl by remember { mutableStateOf("") }
    var authToken by remember { mutableStateOf("") }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("सेटअप आवश्यक: तुमच्या HTTPS backend चा URL भरा.") }
    val messages = remember { mutableStateListOf(ChatLine("assistant", "नमस्कार! मी ULTRON PRIME आहे. माझ्याशी मराठीत बोला.")) }

    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) input = spoken
        }
    }

    fun sendMessage() {
        val prompt = input.trim()
        if (prompt.isEmpty() || busy) return
        messages.add(ChatLine("user", prompt))
        input = ""
        busy = true
        status = "ULTRON विचार करत आहे..."
        scope.launch {
            val answer = withContext(Dispatchers.IO) {
                try {
                    val base = serverUrl.trim().removeSuffix("/")
                    require(base.startsWith("https://")) { "सुरक्षित HTTPS Server URL द्या." }
                    val conn = (URL("$base/v1/chat").openConnection() as HttpURLConnection)
                    conn.requestMethod = "POST"
                    conn.connectTimeout = 15000
                    conn.readTimeout = 45000
                    conn.doOutput = true
                    conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    if (authToken.isNotBlank()) conn.setRequestProperty("Authorization", "Bearer $authToken")
                    val body = JSONObject().put("message", prompt).toString()
                    conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                    val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
                    val raw = stream.bufferedReader().use { it.readText() }
                    val json = JSONObject(raw)
                    if (conn.responseCode !in 200..299) throw Exception(json.optString("detail", "Server error"))
                    json.optString("reply", "उत्तर मिळाले नाही.")
                } catch (e: Exception) {
                    "कनेक्शन त्रुटी: ${e.message ?: "कृपया Server URL आणि backend तपासा."}"
                }
            }
            messages.add(ChatLine("assistant", answer))
            status = if (answer.startsWith("कनेक्शन त्रुटी:")) "कनेक्शन तपासा" else "ULTRON ऑनलाइन प्रतिसाद देत आहे"
            busy = false
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Red, secondary = Cyan, background = Bg, surface = Panel,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Scaffold(containerColor = Bg) { pad ->
            Column(Modifier.fillMaxSize().padding(pad).padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("ULTRON PRIME", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                        Text("ANDROID PERSONAL AI", style = MaterialTheme.typography.labelSmall, color = Cyan)
                    }
                    Surface(color = Panel, shape = RoundedCornerShape(20.dp)) {
                        Text(if (busy) " THINKING " else " READY ", modifier = Modifier.padding(10.dp), color = if (busy) Cyan else Red)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(status, color = Cyan, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = serverUrl, onValueChange = { serverUrl = it },
                    label = { Text("Backend HTTPS URL") }, placeholder = { Text("https://your-server.example") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true
                )
                OutlinedTextField(
                    value = authToken, onValueChange = { authToken = it },
                    label = { Text("App access token (optional in dev)") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth()
                        .background(Panel, RoundedCornerShape(16.dp)).padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(messages) { line ->
                        val user = line.role == "user"
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = if (user) Alignment.End else Alignment.Start) {
                            Text(if (user) "तुम्ही" else "ULTRON", color = if (user) Cyan else Red, style = MaterialTheme.typography.labelSmall)
                            Surface(color = if (user) Color(0xFF18323A) else Color(0xFF252A35), shape = RoundedCornerShape(12.dp)) {
                                Text(line.text, Modifier.padding(12.dp), color = Color.White)
                            }
                            if (!user && line.text.isNotBlank()) {
                                TextButton(onClick = { onSpeak(line.text) }) { Text("उत्तर ऐका") }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = input, onValueChange = { input = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("ULTRON ला संदेश लिहा...") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                        maxLines = 3
                    )
                    IconButton(onClick = {
                        try {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "mr-IN")
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "ULTRON साठी बोला")
                            }
                            speechLauncher.launch(intent)
                        } catch (_: Exception) { status = "या फोनवर Speech Recognition उपलब्ध नाही." }
                    }) { Icon(Icons.Default.Mic, contentDescription = "बोला", tint = Cyan) }
                    IconButton(onClick = { sendMessage() }, enabled = !busy) {
                        Icon(Icons.Default.Send, contentDescription = "पाठवा", tint = Red)
                    }
                }
                Text("टीप: AI वापरण्यासाठी सुरक्षित HTTPS backend आवश्यक आहे.", color = Color.Gray, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
