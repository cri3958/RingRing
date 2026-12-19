package com.hojin.ringring.activity

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.hojin.ringring.PhoneBook.PhoneBookActivity
import com.hojin.ringring.service.RingService
import com.hojin.ringring.util.DBHelper

class MainActivity : ComponentActivity() {
    private val dbHelper by lazy { DBHelper(this) }

    private val requiredPermissions = mutableListOf(
        Manifest.permission.READ_CONTACTS,
        Manifest.permission.READ_PHONE_STATE,
        Manifest.permission.READ_CALL_LOG
    ).apply {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }.toTypedArray()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RingRingTheme {
                MainScreen(dbHelper)
            }
        }
    }
}

@Composable
fun RingRingTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = androidx.compose.ui.graphics.Color(0xFF6200EE),
            secondary = androidx.compose.ui.graphics.Color(0xFF03DAC5),
            tertiary = androidx.compose.ui.graphics.Color(0xFF3700B3)
        ),
        typography = Typography(),
        content = content
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(dbHelper: DBHelper) {
    val context = LocalContext.current
    var isServiceRunning by remember { mutableStateOf(dbHelper.getStatus() == "ON") }
    var timerText by remember { mutableStateOf(getTimerStatusText(dbHelper)) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showTimerDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.entries.all { it.value }
        if (!allGranted) {
            Toast.makeText(context, "필수 권한이 거부되었습니다.", Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(Unit) {
        val permissionsToRequest = requiredPermissions(context).filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
        if (permissionsToRequest.isNotEmpty()) {
            permissionLauncher.launch(permissionsToRequest.toTypedArray())
        }
        checkNotificationPolicyPermission(context)
        
        if (isServiceRunning) {
            startRingService(context)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("RingRing", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { showHelpDialog = true }) {
                        Icon(Icons.Default.Help, contentDescription = "도움말")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .padding(20.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = if (isServiceRunning) "서비스 활성화됨" else "서비스 비활성화됨",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "무음 모드 자동 해제 작동 중",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isServiceRunning,
                        onCheckedChange = { checked ->
                            isServiceRunning = checked
                            if (checked) {
                                startRingService(context)
                                dbHelper.SettingStatus("ON")
                            } else {
                                context.stopService(Intent(context, RingService::class.java))
                                dbHelper.SettingStatus("OFF")
                            }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            if (isServiceRunning) {
                ActionButton(
                    text = timerText,
                    icon = Icons.Default.Timer,
                    onClick = {
                        if (!dbHelper.isWaitingService()) {
                            showTimerDialog = true
                        } else {
                            dbHelper.SettingTimer(-1)
                            timerText = getTimerStatusText(dbHelper)
                            Toast.makeText(context, "서비스 대기가 취소되었습니다.", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            ActionButton(
                text = "친구 목록 관리",
                icon = Icons.Default.People,
                onClick = {
                    context.startActivity(Intent(context, PhoneBookActivity::class.java))
                }
            )

            Spacer(modifier = Modifier.weight(1f))
            
            Text(
                text = "Android 17 대응 및 최신화 완료",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text("도움말") },
            text = {
                Text("1. '친구 목록 관리'에서 연락처를 가져오세요.\n2. 서비스를 시작하고 '방해 금지 권한'을 허용하세요.\n3. 등록된 번호로 전화가 오면 무음이어도 소리로 변경됩니다.")
            },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) { Text("확인") }
            }
        )
    }

    if (showTimerDialog) {
        TimerSelectionDialog(
            onDismiss = { showTimerDialog = false },
            onConfirm = { minutes ->
                dbHelper.SettingTimer(minutes * 60000)
                timerText = getTimerStatusText(dbHelper)
                showTimerDialog = false
                Toast.makeText(context, "${minutes}분 동안 감시를 중단합니다.", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@Composable
fun ActionButton(text: String, icon: ImageVector, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 24.dp)
    ) {
        Icon(icon, contentDescription = null)
        Spacer(modifier = Modifier.width(12.dp))
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun TimerSelectionDialog(onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    val times = listOf(10, 30, 60, 120, 180)
    val labels = listOf("10분", "30분", "1시간", "2시간", "3시간")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("서비스 일시 정지") },
        text = {
            Column {
                labels.forEachIndexed { index, label ->
                    TextButton(
                        onClick = { onConfirm(times[index]) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(label, textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소") }
        }
    )
}

private fun requiredPermissions(context: Context): List<String> {
    return mutableListOf(
        Manifest.permission.READ_CONTACTS,
        Manifest.permission.READ_PHONE_STATE,
        Manifest.permission.READ_CALL_LOG
    ).apply {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

private fun checkNotificationPolicyPermission(context: Context) {
    val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    if (!notificationManager.isNotificationPolicyAccessGranted) {
        android.app.AlertDialog.Builder(context)
            .setTitle("무음 제어 권한 필요")
            .setMessage("무음 상태에서 소리 모드로 변경하려면 '방해 금지 모드 권한'이 필요합니다.")
            .setPositiveButton("설정으로 이동") { _, _ ->
                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
            }
            .setNegativeButton("취소", null)
            .show()
    }
}

private fun startRingService(context: Context) {
    val intent = Intent(context, RingService::class.java)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.startForegroundService(intent)
    } else {
        context.startService(intent)
    }
}

private fun getTimerStatusText(dbHelper: DBHelper): String {
    return if (dbHelper.isWaitingService()) {
        val endTime = dbHelper.getTimer()
        if (endTime != "error") "$endTime 까지 대기 중" else "서비스 잠시 멈추기"
    } else {
        "서비스 잠시 멈추기"
    }
}
