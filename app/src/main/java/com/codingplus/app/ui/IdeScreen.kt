package com.codingplus.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.codingplus.app.ide.PythonRunner
import com.codingplus.app.ide.ProjectRepository
import com.codingplus.app.ide.logic.Formatting
import com.codingplus.app.ide.logic.SearchReplace
import com.codingplus.app.security.SecurityCenterScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun IdeScreen() {
    val context = LocalContext.current
    val repository = remember { ProjectRepository(context) }
    var projects by remember { mutableStateOf(repository.listProjects()) }
    var project by remember { mutableStateOf(projects.firstOrNull() ?: repository.createProject("MyProject")) }
    var fileName by remember { mutableStateOf("main.py") }
    var code by remember { mutableStateOf(runCatching { repository.read(project, fileName) }.getOrDefault("print(\"Hello from CODING PLUS\")\n")) }
    var output by remember { mutableStateOf("Python 3.12 runtime - Ready") }
    var running by remember { mutableStateOf(false) }
    var dirty by remember { mutableStateOf(false) }
    var showCreate by remember { mutableStateOf(false) }
    var newProject by remember { mutableStateOf("") }
    var showFiles by remember { mutableStateOf(false) }
    var showSecurity by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun save() {
        repository.write(project, fileName, code)
        dirty = false
        output = "Saved $project/$fileName"
    }
    fun openFile(name: String) {
        runCatching { repository.read(project, name) }
            .onSuccess { code = it; fileName = name; dirty = false; showFiles = false }
            .onFailure { output = "Open failed: ${it.message}" }
    }

    if (showSecurity) {
        SecurityCenterScreen(onBack = { showSecurity = false })
    } else {
    Column(Modifier.fillMaxSize().background(Color(0xFF080D18)).padding(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("CODING PLUS", color = Color(0xFF39C6FF), fontSize = 20.sp)
                Text("PYTHON IDE  ÔÇó  PROJECT WORKSPACE", color = Color(0xFF8093AD), fontSize = 10.sp)
            }
            OutlinedButton(onClick = { showSecurity = true }) { Text("Security") }
            Button(enabled = !running, onClick = {
                runCatching { save() }.onFailure { output = "Save failed: ${it.message}" }
                running = true
                output = "Running..."
                val snapshot = code
                scope.launch {
                    output = try {
                        withContext(Dispatchers.IO) { PythonRunner.run(snapshot) }
                    } catch (e: Exception) {
                        "Runtime error: ${e.message ?: e::class.java.simpleName}"
                    }
                    running = false
                }
            }) { Text(if (running) "RUNNING" else "RUN") }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = { showFiles = true }) { Text("Files") }
            OutlinedButton(onClick = { runCatching { save() }.onFailure { output = it.message ?: "Save failed" } }) { Text(if (dirty) "Save *" else "Save") }
            OutlinedButton(onClick = { showCreate = true }) { Text("New project") }
            OutlinedButton(onClick = { code = Formatting.formatPython(code); dirty = true }) { Text("Format") }
            OutlinedButton(onClick = { showSecurity = true }) { Text("Security") }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text("$project / $fileName", color = Color(0xFF9AB0CC), fontSize = 12.sp, modifier = Modifier.weight(1f))
            if (dirty) Text("UNSAVED", color = Color(0xFFFFC857), fontSize = 10.sp)
        }
        Spacer(Modifier.height(6.dp))
        Surface(Modifier.weight(1f).fillMaxWidth(), color = Color(0xFF101827), shape = MaterialTheme.shapes.medium) {
            BasicTextField(
                value = code,
                onValueChange = { code = it; dirty = true },
                modifier = Modifier.fillMaxSize().padding(12.dp),
                textStyle = TextStyle(color = Color(0xFFE2ECF8), fontSize = 14.sp, lineHeight = 21.sp),
                decorationBox = { inner -> Box { if (code.isEmpty()) Text("Write Python...", color = Color.Gray); inner() } }
            )
        }
        Spacer(Modifier.height(8.dp))
        Text("OUTPUT / CONSOLE", color = Color(0xFF39C6FF), fontSize = 11.sp)
        Surface(Modifier.fillMaxWidth().heightIn(min = 90.dp, max = 150.dp), color = Color(0xFF050A12)) {
            Text(output, Modifier.padding(10.dp).verticalScroll(rememberScrollState()), color = Color(0xFFB8C9DD), fontSize = 12.sp)
        }
    }

    }

    if (!showSecurity && showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Project files - $project") },
            text = { OutlinedTextField(value = newProject, onValueChange = { newProject = it }, label = { Text("Project name") }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    runCatching {
                        project = repository.createProject(newProject)
                        fileName = "main.py"
                        code = repository.read(project, fileName)
                        dirty = false
                        projects = repository.listProjects()
                        newProject = ""
                        showCreate = false
                    }.onFailure { output = "Create failed: ${it.message}" }
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }

    if (!showSecurity && showFiles) {
        AlertDialog(
            onDismissRequest = { showFiles = false },
            title = { Text("Project files - $project") },
            text = {
                Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                    repository.listFiles(project).forEach { item ->
                        TextButton(onClick = { openFile(item.relativePath) }, modifier = Modifier.fillMaxWidth()) {
                            Text(item.relativePath, color = Color(0xFF39C6FF))
                        }
                    }
                    TextButton(onClick = {
                        runCatching { repository.createFile(project, "script_${System.currentTimeMillis()}.py") }
                            .onSuccess { output = "Created new Python file. Reopen Files to select it." }
                            .onFailure { output = it.message ?: "Create failed" }
                    }) { Text("+ New Python file") }
                }
            },
            confirmButton = { TextButton(onClick = { showFiles = false }) { Text("Close") } }
        )
    }
}