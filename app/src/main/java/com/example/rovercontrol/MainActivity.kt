package com.example.rovercontrol

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    RoverControlScreen()
                }
            }
        }
    }
}

@Composable
fun RoverControlScreen() {
    val scope = rememberCoroutineScope()

    // テザリング接続時の Orange Pi 5 のアドレスに合わせて変更
    var baseUrl by remember { mutableStateOf("http://192.168.43.10:8080") }
    var currentState by remember { mutableStateOf("UNKNOWN") }
    var statusMessage by remember { mutableStateOf("待機中") }
    var isSending by remember { mutableStateOf(false) }

    fun sendCommand(command: String) {
        if (isSending) return
        val trimmedUrl = baseUrl.trim().removeSuffix("/")
        if (trimmedUrl.isEmpty()) {
            statusMessage = "URLを入力してください"
            return
        }

        isSending = true
        statusMessage = "$command 送信中..."

        scope.launch {
            val result = postMissionCommand(trimmedUrl, command)
            isSending = false
            result.onSuccess { responseText ->
                val parsedState = runCatching {
                    JSONObject(responseText).optString("state", command)
                }.getOrDefault(command)
                currentState = parsedState
                statusMessage = "成功: $responseText"
            }.onFailure { err ->
                statusMessage = "失敗: ${err.message ?: "通信エラー"}"
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "ROS2 Rover コントローラ",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        OutlinedTextField(
            value = baseUrl,
            onValueChange = { baseUrl = it },
            label = { Text("Python HTTP Server URL") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = "推定ロボット状態", style = MaterialTheme.typography.labelMedium)
                Text(
                    text = currentState,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = { sendCommand("START") },
                enabled = !isSending,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B7F3A)),
                modifier = Modifier
                    .weight(1f)
                    .height(84.dp)
            ) {
                Text("START", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = { sendCommand("STOP") },
                enabled = !isSending,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
                modifier = Modifier
                    .weight(1f)
                    .height(84.dp)
            ) {
                Text("STOP", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = "通信ステータス", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = statusMessage)
            }
        }

        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (isSending) {
                CircularProgressIndicator()
            }
        }
    }
}

private suspend fun postMissionCommand(
    baseUrl: String,
    command: String
): Result<String> = withContext(Dispatchers.IO) {
    var conn: HttpURLConnection? = null
    try {
        val url = URL("$baseUrl/control")
        conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 2000
            readTimeout = 2000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }

        val body = JSONObject().put("command", command).toString()
        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
            writer.write(body)
            writer.flush()
        }

        val code = conn.responseCode
        val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader()
            ?.use { it.readText() }
            .orEmpty()

        if (code in 200..299) {
            Result.success(text)
        } else {
            Result.failure(Exception("HTTP $code: $text"))
        }
    } catch (e: Exception) {
        Result.failure(e)
    } finally {
        conn?.disconnect()
    }
}
