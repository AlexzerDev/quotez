package com.example.quotesoffline.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.quotesoffline.data.Interval
import com.example.quotesoffline.data.QuoteEntity
import com.example.quotesoffline.notify.canPostNotifications

private enum class Tab(val label: String, val icon: ImageVector) {
    QUOTES("Quotes", Icons.Filled.FormatQuote),
    REMINDERS("Reminders", Icons.Filled.Notifications),
}

@Composable
fun QuotesApp(vm: AppViewModel = viewModel()) {
    var tab by rememberSaveable { mutableStateOf(Tab.QUOTES) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = { tab = item },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) },
                    )
                }
            }
        },
    ) { padding ->
        when (tab) {
            Tab.QUOTES -> QuotesScreen(vm, Modifier.padding(padding))
            Tab.REMINDERS -> RemindersScreen(vm, Modifier.padding(padding))
        }
    }
}

@Composable
private fun QuotesScreen(vm: AppViewModel, modifier: Modifier = Modifier) {
    val quotes by vm.quotes.collectAsStateWithLifecycle()
    val search by vm.search.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<QuoteEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    Box(modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item {
                Text("My quotes", style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = search,
                    onValueChange = vm::onSearch,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search text or author") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                )
            }

            if (quotes.isEmpty()) {
                item {
                    Text(
                        if (search.isBlank()) "No quotes yet. Tap “New quote” to add one."
                        else "No matches.",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(top = 24.dp),
                    )
                }
            }

            items(quotes, key = { it.id }) { quote ->
                QuoteCard(quote) {
                    editing = quote
                    showEditor = true
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }

        ExtendedFloatingActionButton(
            onClick = {
                editing = null
                showEditor = true
            },
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text("New quote") },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
        )
    }

    if (showEditor) {
        val current = editing
        QuoteEditorDialog(
            initial = current,
            onDismiss = { showEditor = false },
            onSave = { text, author, source ->
                vm.save(current, text, author, source)
                showEditor = false
            },
            onDelete = current?.let { quote ->
                {
                    vm.delete(quote)
                    showEditor = false
                }
            },
        )
    }
}

@Composable
private fun QuoteCard(quote: QuoteEntity, onClick: () -> Unit) {
    val attribution = listOf(quote.author, quote.source)
        .filter { it.isNotBlank() }
        .joinToString(" · ")

    ElevatedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(
                "“${quote.text}”",
                style = MaterialTheme.typography.titleMedium,
            )
            if (attribution.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "— $attribution",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun QuoteEditorDialog(
    initial: QuoteEntity?,
    onDismiss: () -> Unit,
    onSave: (text: String, author: String, source: String) -> Unit,
    onDelete: (() -> Unit)?,
) {
    var text by remember { mutableStateOf(initial?.text.orEmpty()) }
    var author by remember { mutableStateOf(initial?.author.orEmpty()) }
    var source by remember { mutableStateOf(initial?.source.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New quote" else "Edit quote") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Quote *") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = author,
                    onValueChange = { author = it },
                    label = { Text("Author") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = source,
                    onValueChange = { source = it },
                    label = { Text("Source (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(text.trim(), author.trim(), source.trim()) },
                enabled = text.isNotBlank(),
            ) { Text("Save") }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RemindersScreen(vm: AppViewModel, modifier: Modifier = Modifier) {
    val reminders by vm.reminders.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) vm.setEnabled(true)
    }

    fun onToggle(on: Boolean) {
        if (on && !canPostNotifications(context)) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            vm.setEnabled(on)
        }
    }

    Column(
        modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Reminders", style = MaterialTheme.typography.headlineLarge)

        Card(shape = MaterialTheme.shapes.extraLarge, modifier = Modifier.fillMaxWidth()) {
            Row(
                Modifier.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Random quote notifications", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Shows a random quote from your collection",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = reminders.enabled, onCheckedChange = ::onToggle)
            }
        }

        Text("How often", style = MaterialTheme.typography.titleMedium)

        val options = Interval.entries
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            options.forEachIndexed { index, interval ->
                SegmentedButton(
                    selected = reminders.interval == interval,
                    onClick = { vm.setInterval(interval) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                    label = { Text(interval.short) },
                )
            }
        }

        Text(
            "Current: every ${reminders.interval.label.lowercase()}" +
                if (reminders.enabled) "" else " (off)",
            style = MaterialTheme.typography.bodyMedium,
        )

        Button(
            onClick = { vm.sendTestQuote() },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Send a test quote now") }

        Text(
            "Android may delay reminders slightly to save battery. " +
                "Intervals are approximate.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
