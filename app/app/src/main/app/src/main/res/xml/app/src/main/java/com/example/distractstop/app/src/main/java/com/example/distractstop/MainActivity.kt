package com.example.distractstop

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val ProDarkColors = darkColorScheme(
    primary = Color(0xFFFACC15),
    onPrimary = Color(0xFF111827),
    secondary = Color(0xFF38BDF8),
    background = Color(0xFF0B0F17),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF131A26),
    onSurface = Color(0xFFF8FAFC)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = ProDarkColors) {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxSize()
                ) { innerPadding ->
                    DistractStopProDashboard(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(Color(0xFF0B0F17), RoundedCornerShape(14.dp))
            .border(1.dp, Color(0xFF263248), RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = Color(0xFF94A3B8))
        Text(
            value,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFFFACC15)
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = Color(0xFFF8FAFC), modifier = Modifier.weight(1f))
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun DistractStopProDashboard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val prefs = remember {
        context.getSharedPreferences("distract_stop_prefs", Context.MODE_PRIVATE)
    }

    val channelName = "Mr RC ZING"
    val channelUrl = "https://youtube.com/@mrrczing?si=JIXFi8YkyII_4pVo"

    val quotes = remember {
        listOf(
            "Kya kar raha hai bhai?! Aaj ka time kal wapas nahi aayega!",
            "Shorts aur reels dekhne se goals poore nahi hote—kaam par lag!",
            "Exam aur apni mehnat ke beech distraction ko mat aane de!"
        )
    }
    var quoteIndex by remember { mutableIntStateOf(0) }

    var shieldEnabled by remember { mutableStateOf(prefs.getBoolean("shield_enabled", true)) }
    var blockYtShorts by remember { mutableStateOf(prefs.getBoolean("block_yt_shorts", true)) }
    var blockIgReels by remember { mutableStateOf(prefs.getBoolean("block_ig_reels", true)) }
    var blockAdultBrowser by remember { mutableStateOf(prefs.getBoolean("block_adult_browser", true)) }
    var blockChrome by remember { mutableStateOf(prefs.getBoolean("block_chrome", false)) }
    var blockedCount by remember { mutableIntStateOf(prefs.getInt("blocked_count", 0)) }

    var examLockEnabled by remember { mutableStateOf(prefs.getBoolean("exam_lock_enabled", false)) }
    var examEndDateInput by remember {
        mutableStateOf(prefs.getString("exam_end_date", "2027-02-28") ?: "2027-02-28")
    }
    var examStatusMessage by remember { mutableStateOf("") }

    var showUninstallNoteDialog by remember { mutableStateOf(false) }
    var showExamLockedDialog by remember { mutableStateOf(false) }

    var remainingSeconds by remember { mutableIntStateOf(25 * 60) }
    var isTimerRunning by remember { mutableStateOf(false) }

    fun isExamPeriodActive(): Boolean {
        if (!examLockEnabled) return false
        val savedDate = prefs.getString("exam_end_date", examEndDateInput) ?: return false
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val endDate = sdf.parse(savedDate) ?: return false
            val today = sdf.parse(sdf.format(Date())) ?: return false
            !today.after(endDate)
        } catch (_: Exception) {
            false
        }
    }

    LaunchedEffect(isTimerRunning) {
        while (isTimerRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds -= 1
        }
        if (remainingSeconds == 0) isTimerRunning = false
    }

    LaunchedEffect(Unit) {
        while (true) {
            blockedCount = prefs.getInt("blocked_count", 0)
            quoteIndex = (quoteIndex + 1) % quotes.size
            delay(3500L)
        }
    }

    val examActiveNow = isExamPeriodActive()
    val formattedTime = String.format(
        Locale.getDefault(),
        "%02d:%02d",
        remainingSeconds / 60,
        remainingSeconds % 60
    )

    if (showExamLockedDialog) {
        AlertDialog(
            onDismissRequest = { showExamLockedDialog = false },
            containerColor = Color(0xFF131A26),
            title = { Text("EXAM LOCK ACTIVE", color = Color(0xFFFACC15), fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Exam End Date ($examEndDateInput) tak shield band nahi hoga.",
                    color = Color(0xFFF8FAFC)
                )
            },
            confirmButton = {
                Button(onClick = { showExamLockedDialog = false }) { Text("OK") }
            }
        )
    }

    if (showUninstallNoteDialog) {
        AlertDialog(
            onDismissRequest = { showUninstallNoteDialog = false },
            containerColor = Color(0xFF131A26),
            title = { Text("DELETE KARNE SE PEHLE", color = Color(0xFFFACC15), fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Distract Stop delete kar doge to distractions wapas aa jayengi. Sach mein delete karna hai?",
                    color = Color(0xFFF8FAFC)
                )
            },
            confirmButton = {
                OutlinedButton(
                    onClick = {
                        showUninstallNoteDialog = false
                        context.startActivity(
                            Intent(Intent.ACTION_DELETE, Uri.parse("package:${context.packageName}"))
                        )
                    }
                ) { Text("Delete", color = Color(0xFFF8FAFC)) }
            },
            dismissButton = {
                Button(onClick = { showUninstallNoteDialog = false }) { Text("Focus Rakhoonga") }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF131A26)),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Surface(color = Color(0xFF1E293B), shape = RoundedCornerShape(50)) {
                        Text(
                            "DISTRACT STOP",
                            color = Color(0xFFFACC15),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    Surface(
                        color = if (shieldEnabled || examActiveNow) Color(0xFF14532D) else Color(0xFF3F1D1D),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            if (shieldEnabled || examActiveNow) "SHIELD ON" else "SHIELD OFF",
                            color = if (shieldEnabled || examActiveNow) Color(0xFF86EFAC) else Color(0xFFFCA5A5),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0B0F17), RoundedCornerShape(14.dp))
                        .border(1.dp, Color(0xFF263248), RoundedCornerShape(14.dp))
                        .padding(14.dp)
                ) {
                    Text(quotes[quoteIndex], color = Color(0xFFFACC15), fontWeight = FontWeight.SemiBold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile("Blocked Today", "$blockedCount", Modifier.weight(1f))
                    StatTile("Focus Timer", formattedTime, Modifier.weight(1f))
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF131A26)),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Permissions", fontWeight = FontWeight.Bold, color = Color(0xFFF8FAFC))
                Button(
                    onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("1. Open Accessibility Settings") }
                OutlinedButton(
                    onClick = {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("2. Overlay Permission", color = Color(0xFFF8FAFC)) }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF131A26)),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Shield Master", fontWeight = FontWeight.Bold, color = Color(0xFFF8FAFC))
                    Switch(
                        checked = shieldEnabled,
                        onCheckedChange = {
                            if (!it && examActiveNow) showExamLockedDialog = true
                            else {
                                shieldEnabled = it
                                prefs.edit().putBoolean("shield_enabled", it).apply()
                            }
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = Color(0xFFFACC15))
                    )
                }
                ToggleRow("Block YouTube Shorts", blockYtShorts) {
                    blockYtShorts = it
                    prefs.edit().putBoolean("block_yt_shorts", it).apply()
                }
                ToggleRow("Block Instagram Reels", blockIgReels) {
                    blockIgReels = it
                    prefs.edit().putBoolean("block_ig_reels", it).apply()
                }
                ToggleRow("Block Chrome", blockChrome) {
                    blockChrome = it
                    prefs.edit().putBoolean("block_chrome", it).apply()
                }
                ToggleRow("Adult Browser Filter", blockAdultBrowser) {
                    blockAdultBrowser = it
                    prefs.edit().putBoolean("block_adult_browser", it).apply()
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF131A26)),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Exam Lock", fontWeight = FontWeight.Bold, color = Color(0xFFF8FAFC))
                OutlinedTextField(
                    value = examEndDateInput,
                    onValueChange = { examEndDateInput = it.trim() },
                    label = { Text("End Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        try {
                            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).apply { isLenient = false }
                            sdf.parse(examEndDateInput)
                            prefs.edit()
                                .putString("exam_end_date", examEndDateInput)
                                .putBoolean("exam_lock_enabled", true)
                                .apply()
                            examLockEnabled = true
                            examStatusMessage = "Saved till $examEndDateInput"
                        } catch (_: Exception) {
                            examStatusMessage = "Format: YYYY-MM-DD"
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save Exam Lock") }
                if (examStatusMessage.isNotBlank()) {
                    Text(examStatusMessage, color = Color(0xFF38BDF8))
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF131A26)),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { isTimerRunning = !isTimerRunning }, modifier = Modifier.weight(1f)) {
                        Text(if (isTimerRunning) "Pause" else "Start 25m")
                    }
                    OutlinedButton(
                        onClick = {
                            isTimerRunning = false
                            remainingSeconds = 25 * 60
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Reset", color = Color(0xFFF8FAFC)) }
                }
                OutlinedButton(
                    onClick = { showUninstallNoteDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Uninstall Guard", color = Color(0xFFFACC15)) }
                OutlinedButton(
                    onClick = { uriHandler.openUri(channelUrl) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Channel: $channelName", color = Color(0xFFF8FAFC)) }
            }
        }
    }
}
