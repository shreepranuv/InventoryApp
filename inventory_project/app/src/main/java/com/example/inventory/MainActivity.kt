package com.example.inventory

import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.collectAsState
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class Screen { ADD, VIEW, EXPORT }

class MainActivity : ComponentActivity() {
    private lateinit var db: AppDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        db = AppDatabase.getInstance(this)

        setContent {
            val dao = db.entryDao()
            var screen by remember { mutableStateOf(Screen.ADD) }

            Scaffold(
                topBar = {
                    TopAppBar(title = { Text("Inventory") })
                },
                bottomBar = {
                    BottomAppBar {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            Button(onClick = { screen = Screen.ADD }) { Text("Add Record") }
                            Button(onClick = { screen = Screen.VIEW }) { Text("View Records") }
                            Button(onClick = { screen = Screen.EXPORT }) { Text("Export") }
                        }
                    }
                }
            ) { padding ->
                Box(Modifier.padding(padding)) {
                    when (screen) {
                        Screen.ADD -> AddRecordScreen(dao)
                        Screen.VIEW -> ViewRecordsScreen(dao)
                        Screen.EXPORT -> ExportScreen(dao) { uri ->
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/csv"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            startActivity(Intent.createChooser(share, "Share CSV"))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AddRecordScreen(dao: EntryDao) {
    val scope = rememberCoroutineScope()
    var stock by remember { mutableStateOf("Item 1") }
    var supplier by remember { mutableStateOf("") }
    var bagsText by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }

    Column(Modifier.padding(16.dp)) {
        val items = (1..10).map { "Item ${'$'}it" }
        var expanded by remember { mutableStateOf(false) }
        OutlinedTextField(value = stock, onValueChange = {}, label = { Text("Stock") }, modifier = Modifier.fillMaxWidth(), readOnly = true)
        Box {
            Button(onClick = { expanded = true }) { Text("Select Stock") }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                items.forEach { it ->
                    DropdownMenuItem(onClick = { stock = it; expanded = false }) {
                        Text(it)
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = supplier, onValueChange = { input ->
            supplier = input.filter { it.isLetter() || it.isWhitespace() }
        }, label = { Text("Supplier") }, modifier = Modifier.fillMaxWidth())

        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = bagsText, onValueChange = { input -> bagsText = input.filter { it.isDigit() } }, label = { Text("Number of Bags") }, modifier = Modifier.fillMaxWidth())

        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = priceText, onValueChange = { input -> priceText = input.filter { it.isDigit() || it == '.' } }, label = { Text("Price") }, modifier = Modifier.fillMaxWidth())

        Spacer(Modifier.height(12.dp))
        Button(onClick = {
            val bags = bagsText.toIntOrNull() ?: 0
            val price = priceText.toDoubleOrNull() ?: 0.0
            val entry = Entry(stock = stock, supplier = supplier, bags = bags, price = price)
            scope.launch {
                dao.insert(entry)
                supplier = ""
                bagsText = ""
                priceText = ""
            }
        }) {
            Text("Save Record")
        }
    }
}

@Composable
fun ViewRecordsScreen(dao: EntryDao) {
    val entriesFlow = dao.allEntries()
    val entries by entriesFlow.collectAsState(initial = emptyList())
    val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

    var startDate by remember { mutableStateOf<Long?>(null) }
    var endDate by remember { mutableStateOf<Long?>(null) }
    val context = LocalContext.current

    Column(Modifier.padding(16.dp)) {
        Row {
            Button(onClick = {
                val cal = Calendar.getInstance()
                val dpd = DatePickerDialog(context, { _, y, m, d ->
                    val c = Calendar.getInstance(); c.set(y, m, d, 0,0,0); c.set(Calendar.MILLISECOND,0)
                    startDate = c.timeInMillis
                }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
                dpd.show()
            }) { Text(startDate?.let{ SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(it)) } ?: "Start Date") }

            Spacer(Modifier.width(8.dp))

            Button(onClick = {
                val cal = Calendar.getInstance()
                val dpd = DatePickerDialog(context, { _, y, m, d ->
                    val c = Calendar.getInstance(); c.set(y, m, d, 23,59,59); c.set(Calendar.MILLISECOND,999)
                    endDate = c.timeInMillis
                }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
                dpd.show()
            }) { Text(endDate?.let{ SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(it)) } ?: "End Date") }

            Spacer(Modifier.width(8.dp))
            Button(onClick = { startDate = null; endDate = null }) { Text("Clear") }
        }

        Spacer(Modifier.height(12.dp))

        val filtered = entries.filter { e ->
            val s = startDate ?: Long.MIN_VALUE
            val en = endDate ?: Long.MAX_VALUE
            e.timestamp in s..en
        }

        LazyColumn {
            items(filtered) { e ->
                Card(modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)) {
                    Column(Modifier.padding(8.dp)) {
                        Text("Stock: ${'$'}{e.stock}")
                        Text("Supplier: ${'$'}{e.supplier}")
                        Text("Bags: ${'$'}{e.bags}  Price: ${'$'}{e.price}")
                        Text(sdf.format(Date(e.timestamp)), style = MaterialTheme.typography.caption)
                    }
                }
            }
        }
    }
}

@Composable
fun ExportScreen(dao: EntryDao, onShare: (Uri) -> Unit) {
    val context = LocalContext.current
    var startDate by remember { mutableStateOf<Long?>(null) }
    var endDate by remember { mutableStateOf<Long?>(null) }
    var status by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    Column(Modifier.padding(16.dp)) {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        Row {
            Button(onClick = {
                val cal = Calendar.getInstance()
                val dpd = DatePickerDialog(context, { _, y, m, d ->
                    val c = Calendar.getInstance(); c.set(y, m, d, 0,0,0); c.set(Calendar.MILLISECOND,0)
                    startDate = c.timeInMillis
                }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
                dpd.show()
            }) { Text(startDate?.let{ sdf.format(Date(it)) } ?: "Start Date") }

            Spacer(Modifier.width(8.dp))

            Button(onClick = {
                val cal = Calendar.getInstance()
                val dpd = DatePickerDialog(context, { _, y, m, d ->
                    val c = Calendar.getInstance(); c.set(y, m, d, 23,59,59); c.set(Calendar.MILLISECOND,999)
                    endDate = c.timeInMillis
                }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
                dpd.show()
            }) { Text(endDate?.let{ sdf.format(Date(it)) } ?: "End Date") }
        }

        Spacer(Modifier.height(12.dp))

        Button(onClick = {
            if (startDate == null || endDate == null) {
                status = "Please choose start and end dates."
                return@Button
            }
            scope.launch {
                status = "Exporting..."
                val rows = withContext(Dispatchers.IO) {
                    dao.entriesBetween(startDate!!, endDate!!)
                }
                if (rows.isEmpty()) {
                    status = "No records in selected range."
                    return@launch
                }
                val file = withContext(Dispatchers.IO) {
                    FileUtils.writeCsv(context, rows, startDate!!, endDate!!)
                }
                val uri = FileUtils.getShareUri(context, file)
                status = "Exported: ${'$'}{file.name}"
                onShare(uri)
            }
        }) {
            Text("Export and Share")
        }

        Spacer(Modifier.height(12.dp))
        if (status.isNotEmpty()) Text(status)
    }
}
