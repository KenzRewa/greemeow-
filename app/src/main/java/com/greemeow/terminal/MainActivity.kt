package com.greemeow.terminal

import android.os.Bundle
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jcraft.jsch.JSch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.Properties

private val Night = Color(0xFF08110D)
private val Neon = Color(0xFF63F59A)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { GreemeowScreen() }
    }
}

@Composable
private fun GreemeowScreen() {
    var page by remember { mutableStateOf("Terminal") }
    var command by remember { mutableStateOf("") }
    var log by remember { mutableStateOf("GREEMEOW! 1.0.0\nAndroid shell ready. Type help.\n") }
    var host by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("22") }
    var user by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var remoteCommand by remember { mutableStateOf("whoami") }
    var shizuku by remember { mutableStateOf("Not checked") }
    val scope = rememberCoroutineScope()
    fun add(s: String) { log = if (s == "__CLEAR__") "" else log + s + "\n" }

    MaterialTheme(colorScheme = darkColorScheme(background = Night, surface = Color(0xFF13221A), primary = Neon)) {
        Column(Modifier.fillMaxSize().background(Night).padding(12.dp)) {
            Text("GREEMEOW!", color = Neon, fontSize = 26.sp, fontFamily = FontFamily.Monospace)
            Text("ANDROID TERMINAL ENVIRONMENT • ANDROID 10+", color = Color.LightGray, fontSize = 10.sp)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("Terminal", "SSH / CMD", "Linux", "Shizuku").forEach {
                    FilterChip(selected = page == it, onClick = { page = it }, label = { Text(it, fontSize = 10.sp) })
                }
            }
            Spacer(Modifier.height(10.dp))
            when (page) {
                "Terminal" -> {
                    Text(log, color = Color(0xFFE5F5E9), fontFamily = FontFamily.Monospace, fontSize = 12.sp,
                        modifier = Modifier.weight(1f).fillMaxWidth().background(Color(0xFF101B14)).padding(10.dp).verticalScroll(rememberScrollState()))
                    Row {
                        OutlinedTextField(command, { command = it }, modifier = Modifier.weight(1f), singleLine = true, label = { Text("$ command") })
                        Button(onClick = {
                            val c = command.trim()
                            if (c.isNotEmpty()) {
                                add("$ $c"); command = ""
                                scope.launch { add(runShell(c)) }
                            }
                        }) { Text("RUN") }
                    }
                }
                "SSH / CMD" -> {
                    Text("Remote Windows CMD / PowerShell / Linux via SSH", color = Neon)
                    OutlinedTextField(host, { host = it }, label = { Text("Laptop IP / host") }, modifier = Modifier.fillMaxWidth())
                    Row {
                        OutlinedTextField(port, { port = it }, label = { Text("Port") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(user, { user = it }, label = { Text("Username") }, modifier = Modifier.weight(2f))
                    }
                    OutlinedTextField(password, { password = it }, label = { Text("Password") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(remoteCommand, { remoteCommand = it }, label = { Text("Remote command") }, modifier = Modifier.fillMaxWidth())
                    Button(onClick = { scope.launch {
                        add("SSH $user@$host")
                        add(runSsh(host, port.toIntOrNull() ?: 22, user, password, remoteCommand))
                    } }, enabled = host.isNotBlank() && user.isNotBlank() && password.isNotBlank()) { Text("CONNECT & RUN") }
                    Text("Windows OpenSSH must be enabled and configured with cmd.exe or PowerShell as its default shell. Strict host-key checking is enabled.", color = Color.LightGray, fontSize = 11.sp)
                }
                "Linux" -> {
                    Text("LINUX DISTRO CATALOG", color = Neon, fontSize = 18.sp)
                    listOf("Alpine Linux — lightweight", "Debian — general purpose", "Ubuntu — broad ecosystem").forEach {
                        Text(it, color = Color.White, modifier = Modifier.padding(10.dp))
                    }
                    Text("Runtime status: catalog only. proot binaries, rootfs installation and package bootstrap are not included in this MVP yet.", color = Color.LightGray, fontSize = 12.sp)
                }
                "Shizuku" -> {
                    Text("SHIZUKU", color = Neon, fontSize = 18.sp)
                    Text(shizuku, color = Color.White)
                    Button(onClick = {
                        shizuku = when {
                            !Shizuku.pingBinder() -> "Shizuku service is not running."
                            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED -> "Permission granted."
                            else -> {
                                Shizuku.requestPermission(77)
                                "Permission request sent. Approve it in Shizuku."
                            }
                        }
                    }) { Text("CHECK / REQUEST PERMISSION") }
                    Text("Shizuku must be installed and started separately. It does not automatically grant root.", color = Color.LightGray, fontSize = 12.sp)
                }
            }
        }
    }
}

private suspend fun runShell(cmd: String): String = withContext(Dispatchers.IO) {
    if (cmd == "help") return@withContext "help, clear, pwd, whoami, uname -a; other commands use Android /system/bin/sh"
    if (cmd == "clear") return@withContext "__CLEAR__"
    try {
        val p = ProcessBuilder("/system/bin/sh", "-c", cmd).redirectErrorStream(true).start()
        val text = BufferedReader(InputStreamReader(p.inputStream)).use { it.readText() }
        val code = p.waitFor()
        (text.ifBlank { "(no output)" }) + "\n[exit $code]"
    } catch (e: Exception) { "ERROR: ${e.message}" }
}

private suspend fun runSsh(host: String, port: Int, user: String, password: String, cmd: String): String =
    withContext(Dispatchers.IO) {
        var session: com.jcraft.jsch.Session? = null
        try {
            val jsch = JSch()
            session = jsch.getSession(user, host, port)
            session.setPassword(password)
            val cfg = Properties()
            cfg["StrictHostKeyChecking"] = "yes"
            session.setConfig(cfg)
            session.connect(12000)
            val channel = session.openChannel("exec") as com.jcraft.jsch.ChannelExec
            channel.setCommand(cmd)
            channel.setInputStream(null)
            val input = channel.inputStream
            channel.connect(10000)
            val result = input.bufferedReader().use { it.readText() }
            channel.disconnect()
            result.ifBlank { "(remote command returned no output)" }
        } catch (e: Exception) {
            "SSH ERROR: ${e.message}. Check network, OpenSSH service and trusted host key."
        } finally { session?.disconnect() }
    }
