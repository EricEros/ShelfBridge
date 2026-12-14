package com.example.shelfbridge

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShelfBridgeScreen(controller: DiscoveryController) {
    val focusManager = LocalFocusManager.current
    val hasQuery = controller.searchText.isNotBlank()

    if (controller.showAddLibraryDialog) {
        AddLibraryDialog(
            onDismiss = { controller.showAddLibraryDialog = false },
            onSave = { name, url -> controller.addCustomLibrary(name, url) },
            onFindWithAi = { name -> controller.findLibraryUrlWithAi(name) }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "ShelfBridge",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            // ================================================================
            // STEP 1: DISCOVER BOOKS (Topic Input + Paste + Search + Ask AI)
            // ================================================================
            Text(
                text = "1. Discover Books (Topic or Partial Title)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = controller.searchText,
                    onValueChange = { controller.searchText = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            focusManager.clearFocus()
                            controller.runKeywordSearch()
                        }
                    ),
                    trailingIcon = {
                        if (hasQuery) {
                            IconButton(onClick = { controller.searchText = "" }) {
                                Text("✕", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    },
                    placeholder = { Text("Topic or partial title...") }
                )
                OutlinedButton(
                    onClick = {
                        focusManager.clearFocus()
                        controller.pasteBooksFromClipboard()
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                ) {
                    Text("Paste", style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = {
                        focusManager.clearFocus()
                        controller.runKeywordSearch()
                    },
                    enabled = !controller.isSearching,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    Text("Search", style = MaterialTheme.typography.labelMedium)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ask AI:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                AppDefaults.AiTargets.forEach { aiTarget ->
                    FilledTonalButton(
                        onClick = {
                            focusManager.clearFocus()
                            controller.launchAiBookFinder(aiTarget)
                        },
                        enabled = hasQuery,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(aiTarget.name, style = MaterialTheme.typography.labelMedium)
                    }
                }
                OutlinedButton(
                    onClick = {
                        focusManager.clearFocus()
                        controller.copyPromptForExternalAi()
                    },
                    enabled = hasQuery,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("Copy", style = MaterialTheme.typography.labelMedium)
                }
            }

            if (controller.isSearching) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                )
            }

            // ================================================================
            // VISUAL SEPARATOR BETWEEN DISCOVERY AND LIBRARY LOOKUP
            // ================================================================
            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

            // ================================================================
            // STEP 2: CHECK LOCAL LIBRARY (Destination Library + Book Cards)
            // ================================================================
            Text(
                text = "2. Check Availability on Shelf",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(6.dp))

            LibrarySelectorBar(controller = controller)

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${controller.books.size} books — tap one to check ${controller.selectedLibrary.name}:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                if (controller.books.isNotEmpty()) {
                    TextButton(onClick = { controller.clearAllBooks() }) {
                        Text("Clear All", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                items(controller.books, key = { it.id }) { book ->
                    BookResultCard(
                        book = book,
                        isChecked = controller.checkedBookIds.contains(book.id),
                        onClick = { controller.openBookInLibrary(book) },
                        onRemove = { controller.removeBook(book) }
                    )
                }
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibrarySelectorBar(controller: DiscoveryController) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = controller.selectedLibrary.name,
            onValueChange = {},
            readOnly = true,
            label = { Text("Destination Library") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth(),
            singleLine = true
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            controller.libraries.forEach { lib ->
                DropdownMenuItem(
                    text = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(lib.name, modifier = Modifier.weight(1f))
                            if (lib.isCustom) {
                                TextButton(onClick = { controller.removeCustomLibrary(lib) }) {
                                    Text("Delete")
                                }
                            }
                        }
                    },
                    onClick = {
                        controller.selectedLibrary = lib
                        expanded = false
                    }
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = {
                    Text(
                        "+ Add a Library...",
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                onClick = {
                    expanded = false
                    controller.showAddLibraryDialog = true
                }
            )
        }
    }
}

@Composable
fun BookResultCard(
    book: BookItem,
    isChecked: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = book.metadata,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isChecked) {
                Text(
                    text = "✓",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
            IconButton(onClick = onRemove) {
                Text("✕", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
fun AddLibraryDialog(
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
    onFindWithAi: (String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var name by remember { mutableStateOf("") }
    var urlTemplate by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add a Destination Library") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Step 1: Type the library's name and let AI look up its search address:",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Library Name") },
                    placeholder = { Text("e.g., Palo Alto City Library") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { onFindWithAi(name) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("1. Find Library Address with AI")
                }

                HorizontalDivider()

                Text(
                    text = "Step 2: Paste the https:// address (must include {QUERY}):",
                    style = MaterialTheme.typography.bodySmall
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = urlTemplate,
                        onValueChange = { urlTemplate = it },
                        label = { Text("Catalog Web Address") },
                        placeholder = { Text("https://...{QUERY}") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            val pasted = ClipboardHelper.readText(context).trim()
                            if (pasted.isNotBlank()) {
                                urlTemplate = pasted
                            } else {
                                android.widget.Toast.makeText(
                                    context,
                                    "Clipboard is empty",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                    ) {
                        Text("Paste")
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, urlTemplate) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

