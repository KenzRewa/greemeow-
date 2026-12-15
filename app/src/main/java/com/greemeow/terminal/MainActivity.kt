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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jcraft.jsch.JSch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader
import java.security.SecureRandom
import java.util.Base64
import java.util.Properties
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

private val Night = Color(0xFF0C0C0C)
private val Neon = Color(0xFFCCCCCC)
private val APP_VERSION = BuildConfig.VERSION_NAME
private const val RUNTIME_NAME = "Sxk9hu"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { GreemeowScreen(getSharedPreferences("sxk9hu_account", MODE_PRIVATE)) }
    }
}

private fun passwordHash(password: String, salt: ByteArray): ByteArray {
    val spec = PBEKeySpec(password.toCharArray(), salt, 150_000, 256)
    return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
}

private fun saveAccount(prefs: android.content.SharedPreferences, name: String, password: String) {
    val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
    prefs.edit().putString("username", name.trim())
        .putString("salt", Base64.getEncoder().encodeToString(salt))
        .putString("hash", Base64.getEncoder().encodeToString(passwordHash(password, salt)))
        .putBoolean("configured", true).apply()
}

private fun verifyPassword(prefs: android.content.SharedPreferences, password: String): Boolean {
    return try {
        val salt = Base64.getDecoder().decode(prefs.getString("salt", "") ?: "")
        val expected = Base64.getDecoder().decode(prefs.getString("hash", "") ?: "")
        val actual = passwordHash(password, salt)
        java.security.MessageDigest.isEqual(expected, actual)
    } catch (_: Exception) { false }
}

@Composable
private fun GreemeowScreen(prefs: android.content.SharedPreferences) {
    var page by remember { mutableStateOf("Terminal") }
    var command by remember { mutableStateOf("") }
    var log by remember { mutableStateOf("GREEMEOW! $APP_VERSION\nRuntime: $RUNTIME_NAME\nType help.\n") }
    var host by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("22") }
    var user by remember { mutableStateOf("") }
    var sshPassword by remember { mutableStateOf("") }
    var remoteCommand by remember { mutableStateOf("whoami") }
    var shizuku by remember { mutableStateOf("Not checked") }
    var configured by remember { mutableStateOf(prefs.getBoolean("configured", false)) }
    var loggedIn by remember { mutableStateOf(false) }
    var accountName by remember { mutableStateOf(prefs.getString("username", "") ?: "") }
    var nameInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var confirmInput by remember { mutableStateOf("") }
    var authError by remember { mutableStateOf("") }
    var sudoDialog by remember { mutableStateOf(false) }
    var sudoPassword by remember { mutableStateOf("") }
    var pendingCommand by remember { mutableStateOf("") }
    var sudoError by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    fun add(s: String) { log = if (s == "__CLEAR__") "" else log + s + "\n" }

    MaterialTheme(colorScheme = darkColorScheme(background = Night, surface = Color(0xFF1F1F1F), primary = Neon)) {
        if (!configured) {
            Column(Modifier.fillMaxSize().background(Night).padding(24.dp), verticalArrangement = Arrangement.Center) {
                Text("GREEMEOW!", color = Neon, fontSize = 30.sp, fontFamily = FontFamily.Monospace)
                Text("Create your Sxk9hu account", color = Color.White)
                Spacer(Modifier.height(18.dp))
                OutlinedTextField(nameInput, { nameInput = it }, label = { Text("Username") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(passwordInput, { passwordInput = it }, label = { Text("Create password") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(confirmInput, { confirmInput = it }, label = { Text("Confirm password") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                Text(authError, color = Color(0xFFFF8A80))
                Button(onClick = {
                    when {
                        nameInput.trim().length < 3 -> authError = "Username must be at least 3 characters."
                        passwordInput.length < 8 -> authError = "Use at least 8 characters for your password."
                        passwordInput != confirmInput -> authError = "Passwords do not match."
                        else -> {
                            saveAccount(prefs, nameInput, passwordInput)
                            accountName = nameInput.trim()
                            configured = true
                            loggedIn = true
                            passwordInput = ""; confirmInput = ""; nameInput = ""
                        }
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("CREATE ACCOUNT") }
                Text("Password is hidden while typing and stored as a salted password hash, not plain text.", color = Color.LightGray, fontSize = 11.sp)
            }
        } else if (!loggedIn) {
            Column(Modifier.fillMaxSize().background(Night).padding(24.dp), verticalArrangement = Arrangement.Center) {
                Text("GREEMEOW!", color = Neon, fontSize = 30.sp, fontFamily = FontFamily.Monospace)
                Text("Sign in to Sxk9hu", color = Color.White)
                Spacer(Modifier.height(16.dp))
                Text("User: $accountName", color = Color.LightGray)
                OutlinedTextField(passwordInput, { passwordInput = it }, label = { Text("Password") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                Text(authError, color = Color(0xFFFF8A80))
                Button(onClick = {
                    if (verifyPassword(prefs, passwordInput)) {
                        loggedIn = true; authError = ""; passwordInput = ""
                    } else { authError = "Incorrect password."; passwordInput = "" }
                }, modifier = Modifier.fillMaxWidth()) { Text("SIGN IN") }
            }
        } else {
            Column(Modifier.fillMaxSize().background(Night).padding(12.dp)) {
                Text("GREEMEOW! Command Prompt", color = Color(0xFFCCCCCC), fontSize = 18.sp, fontFamily = FontFamily.Monospace)
                Text("Sxk9hu • Android shell • v$APP_VERSION", color = Color(0xFFAAAAAA), fontSize = 10.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("Terminal", "SSH / CMD", "Linux", "Shizuku", "Account").forEach {
                        FilterChip(selected = page == it, onClick = { page = it }, label = { Text(it, fontSize = 10.sp) })
                    }
                }
                Spacer(Modifier.height(10.dp))
                when (page) {
                    "Terminal" -> {
                        Text(log, color = Color(0xFFCCCCCC), fontFamily = FontFamily.Monospace, fontSize = 12.sp,
                            modifier = Modifier.weight(1f).fillMaxWidth().background(Color(0xFF0C0C0C)).padding(10.dp).verticalScroll(rememberScrollState()))
                        Row {
                            OutlinedTextField(command, { command = it }, modifier = Modifier.weight(1f), singleLine = true, label = { Text("C:\\>") })
                            Button(onClick = {
                                val c = command.trim()
                                if (c.isNotEmpty()) {
                                    add("$ $c"); command = ""
                                    if (c == "clear") add("__CLEAR__")
                                    else if (c == "sudo" || c.startsWith("sudo ")) {
                                        pendingCommand = c.removePrefix("sudo").trim()
                                        if (pendingCommand.isBlank()) add("Usage: sudo <command>")
                                        else { sudoPassword = ""; sudoError = ""; sudoDialog = true }
                                    } else scope.launch { add(runShell(c, accountName)) }
                                }
                            }) { Text("Enter") }
                        }
                    }
                    "SSH / CMD" -> {
                        Text("Remote Windows CMD / PowerShell / Linux via SSH", color = Neon)
                        OutlinedTextField(host, { host = it }, label = { Text("Laptop IP / host") }, modifier = Modifier.fillMaxWidth())
                        Row {
                            OutlinedTextField(port, { port = it }, label = { Text("Port") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(user, { user = it }, label = { Text("Username") }, modifier = Modifier.weight(2f))
                        }
                        OutlinedTextField(sshPassword, { sshPassword = it }, label = { Text("SSH password") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(remoteCommand, { remoteCommand = it }, label = { Text("Remote command") }, modifier = Modifier.fillMaxWidth())
                        Button(onClick = { scope.launch {
                            add("SSH $user@$host")
                            add(runSsh(host, port.toIntOrNull() ?: 22, user, sshPassword, remoteCommand))
                        } }, enabled = host.isNotBlank() && user.isNotBlank() && sshPassword.isNotBlank()) { Text("CONNECT & RUN") }
                        Text("Enable Windows OpenSSH Server and configure its default shell to cmd.exe for CMD. Strict host-key checking is enabled.", color = Color.LightGray, fontSize = 11.sp)
                    }
                    "Linux" -> {
                        Text("LINUX DISTRO CATALOG", color = Neon, fontSize = 18.sp)
                        listOf("Alpine Linux — lightweight", "Debian — general purpose", "Ubuntu — broad ecosystem").forEach { Text(it, color = Color.White, modifier = Modifier.padding(10.dp)) }
                        Text("Catalog preview only. A working Linux userland needs bundled proot + downloaded root filesystem; it is not installed in this build.", color = Color.LightGray, fontSize = 12.sp)
                    }
                    "Shizuku" -> {
                        Text("SHIZUKU", color = Neon, fontSize = 18.sp)
                        Text(shizuku, color = Color.White)
                        Button(onClick = {
                            shizuku = when {
                                !Shizuku.pingBinder() -> "Shizuku service is not running."
                                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED -> "Permission granted; command bridge is not implemented yet."
                                else -> { Shizuku.requestPermission(77); "Permission request sent. Approve it in Shizuku." }
                            }
                        }) { Text("CHECK / REQUEST PERMISSION") }
                        Text("Shizuku must be installed and started separately. Permission alone does not grant root.", color = Color.LightGray, fontSize = 12.sp)
                    }
                    "Account" -> {
                        Text("Sxk9hu account", color = Neon, fontSize = 18.sp)
                        Text("Signed in as $accountName", color = Color.White)
                        Button(onClick = { loggedIn = false; page = "Terminal" }) { Text("SIGN OUT") }
                    }
                }
            }
        }
    }

    if (sudoDialog) {
        AlertDialog(
            onDismissRequest = { sudoDialog = false; sudoPassword = "" },
            title = { Text("Sxk9hu authorization") },
            text = {
                Column {
                    Text("Enter your account password to authorize this command:\n$pendingCommand")
                    OutlinedTextField(sudoPassword, { sudoPassword = it }, label = { Text("Password") }, visualTransformation = PasswordVisualTransformation())
                    Text(sudoError, color = Color(0xFFFF8A80))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (verifyPassword(prefs, sudoPassword)) {
                        val c = pendingCommand
                        sudoDialog = false; sudoPassword = ""
                        scope.launch { add(runPrivilegedShell(c)) }
                    } else { sudoError = "Incorrect password."; sudoPassword = "" }
                }) { Text("AUTHORIZE") }
            },
            dismissButton = { TextButton(onClick = { sudoDialog = false; sudoPassword = "" }) { Text("CANCEL") }
            }
        )
    }
}

private suspend fun runShell(cmd: String, username: String): String = withContext(Dispatchers.IO) {
    when (cmd) {
        "help" -> return@withContext "help | clear | apk --info | whoami | pwd | uname -a | id | date | ls | cat <file>\nUse sudo <command> for password-protected root attempt."
        "apk --info" -> return@withContext "GREEMEOW! APK SYSTEM INFO\nApp: GREEMEOW!\nApp version: $APP_VERSION\nRuntime: $RUNTIME_NAME\nRuntime version: 1.0\nUser: $username\nPlatform: Android\nMinimum Android: 10 (API 29)\nShell: /system/bin/sh\nPrivilege: Android app sandbox\nPackage manager: not installed in this build"
        "clear" -> return@withContext "__CLEAR__"
    }
    try {
        val p = ProcessBuilder("/system/bin/sh", "-c", cmd).redirectErrorStream(true).start()
        val output = BufferedReader(InputStreamReader(p.inputStream)).use { it.readText() }
        val code = p.waitFor()
        (output.ifBlank { "(no output)" }) + "\n[exit $code]"
    } catch (e: Exception) { "ERROR: ${e.message}" }
}

private suspend fun runPrivilegedShell(cmd: String): String = withContext(Dispatchers.IO) {
    try {
        val p = ProcessBuilder("su", "-c", cmd).redirectErrorStream(true).start()
        val output = BufferedReader(InputStreamReader(p.inputStream)).use { it.readText() }
        val code = p.waitFor()
        (output.ifBlank { "(no output)" }) + "\n[root exit $code]"
    } catch (e: Exception) {
        "sudo: root access unavailable. Android normally blocks root; password verification succeeded but this device/app has no working su binary. Details: ${e.message}"
    }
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
