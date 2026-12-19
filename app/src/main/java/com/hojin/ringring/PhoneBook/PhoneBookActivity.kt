package com.hojin.ringring.PhoneBook

import android.Manifest
import android.content.Context
import android.os.Bundle
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hojin.ringring.activity.RingRingTheme
import com.hojin.ringring.model.Phone
import com.hojin.ringring.util.DBHelper
import com.hojin.ringring.util.UTIL

class PhoneBookActivity : ComponentActivity() {
    private val dbHelper by lazy { DBHelper(this) }
    private val util = UTIL()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RingRingTheme {
                PhoneBookScreen(dbHelper, util) { finish() }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhoneBookScreen(dbHelper: DBHelper, util: UTIL, onBack: () -> Unit) {
    val context = LocalContext.current
    var phoneList by remember { mutableStateOf(dbHelper.getPhoneBookLIST()) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showImportConfirm by remember { mutableStateOf(false) }
    var showDeleteAllConfirm by remember { mutableStateOf(false) }

    fun refreshList() {
        phoneList = dbHelper.getPhoneBookLIST()
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("친구 목록 관리", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "뒤로가기")
                    }
                },
                actions = {
                    IconButton(onClick = { showDeleteAllConfirm = true }) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "전체 삭제")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "연락처 추가")
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            Button(
                onClick = { showImportConfirm = true },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Default.Contacts, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("전화번호부 전체 불러오기")
            }

            if (phoneList.isEmpty()) {
                Text(
                    "등록된 연락처가 없습니다.\n전화번호부 전체 불러오기 또는\n우측 하단 + 버튼으로 추가하세요.",
                    modifier = Modifier.align(Alignment.Center),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    color = Color.Gray
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 64.dp, bottom = 80.dp)
                ) {
                    itemsIndexed(phoneList) { index, phone ->
                        PhoneItem(
                            index = index + 1,
                            phone = phone,
                            onToggle = { isChecked ->
                                val status = if (isChecked) "true" else "false"
                                phone.setUsing(status)
                                dbHelper.updateUsingPhoneItem(phone)
                            },
                            onDelete = {
                                dbHelper.deletePhoneItem(phone.getName() ?: "")
                                refreshList()
                            }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp)
                    }
                }
            }

            Surface(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                shadowElevation = 4.dp
            ) {
                Text(
                    "총 ${phoneList.size} 명의 친구가 등록되어 있습니다.",
                    modifier = Modifier.padding(16.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }

    if (showAddDialog) {
        AddPhoneDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { name, number ->
                val formatted = util.formatNumber(number)
                dbHelper.insertPhoneLIST(dbHelper.getCountBookList() + 1, name, formatted)
                refreshList()
                showAddDialog = false
            }
        )
    }

    if (showImportConfirm) {
        AlertDialog(
            onDismissRequest = { showImportConfirm = false },
            title = { Text("전화번호부 불러오기") },
            text = { Text("전화번호부의 번호를 불러옵니다. 기존 친구 목록은 유지하고, 아직 등록되지 않은 번호만 추가합니다.") },
            confirmButton = {
                TextButton(onClick = {
                    try {
                        val importedCount = importContacts(context, dbHelper, util)
                        refreshList()
                        val message = if (importedCount == 0) {
                            "새로 추가할 연락처가 없습니다."
                        } else {
                            "${importedCount}개 연락처를 불러왔습니다."
                        }
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    } catch (_: SecurityException) {
                        Toast.makeText(context, "연락처 권한을 허용해 주세요.", Toast.LENGTH_LONG).show()
                    }
                    showImportConfirm = false
                }) { Text("불러오기") }
            },
            dismissButton = { TextButton(onClick = { showImportConfirm = false }) { Text("취소") } }
        )
    }

    if (showDeleteAllConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteAllConfirm = false },
            title = { Text("전체 삭제") },
            text = { Text("모든 연락처를 삭제하시겠습니까?") },
            confirmButton = {
                TextButton(onClick = {
                    dbHelper.deletePhoneList()
                    refreshList()
                    showDeleteAllConfirm = false
                }) { Text("삭제", color = Color.Red) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllConfirm = false }) { Text("취소") }
            }
        )
    }
}

@Composable
fun PhoneItem(index: Int, phone: Phone, onToggle: (Boolean) -> Unit, onDelete: () -> Unit) {
    var isChecked by remember { mutableStateOf(phone.getUsing() == "true") }

    Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("$index", fontWeight = FontWeight.Bold, modifier = Modifier.width(32.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(phone.getName() ?: "이름 없음", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(phone.getNumber() ?: "", color = Color.Gray, fontSize = 14.sp)
        }
        Switch(
            checked = isChecked,
            onCheckedChange = {
                isChecked = it
                onToggle(it)
            }
        )
        IconButton(onClick = onDelete) {
            Icon(Icons.Default.Delete, contentDescription = "삭제", tint = Color.Gray)
        }
    }
}

@Composable
fun AddPhoneDialog(onDismiss: () -> Unit, onConfirm: (String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var number by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("연락처 직접 추가") },
        text = {
            Column {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("이름") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = number, onValueChange = { number = it }, label = { Text("전화번호") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = { if (name.isNotEmpty() && number.isNotEmpty()) onConfirm(name, number) }) {
                Text("추가")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소") }
        }
    )
}

private fun importContacts(context: Context, dbHelper: DBHelper, util: UTIL): Int {
    var importedCount = 0
    val cursor = context.contentResolver.query(
        ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
        null, null, null, null
    )
    cursor?.use {
        while (it.moveToNext()) {
            val name = it.getString(it.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME))
            var number = it.getString(it.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER))
            number = number.replace("+82", "0").replace("-", "").replace(" ", "")
            val formatted = util.formatNumber(number)
            if (formatted != "error" && !dbHelper.isKnownNumber(formatted)) {
                dbHelper.insertPhoneLIST(dbHelper.getCountBookList() + 1, name, formatted)
                importedCount++
            }
        }
    }
    return importedCount
}
