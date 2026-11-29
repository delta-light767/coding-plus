package com.codingplus.app.ide

import android.content.Context
import java.io.File
import java.util.UUID

data class ProjectFile(val name: String, val relativePath: String, val updatedAt: Long)

class ProjectRepository(context: Context) {
    private val root = File(context.filesDir, "workspace/projects").apply { mkdirs() }

    fun listProjects(): List<String> = root.listFiles()?.filter { it.isDirectory }?.map { it.name }?.sorted() ?: emptyList()

    fun createProject(name: String): String {
        val safe = validateName(name)
        val dir = File(root, safe)
        check(dir.mkdirs() || dir.isDirectory) { "Could not create project" }
        val main = File(dir, "main.py")
        if (!main.exists()) main.writeText("print(\"Hello from $safe\")\n")
        return safe
    }

    fun listFiles(project: String): List<ProjectFile> {
        val dir = projectDir(project)
        return dir.walkTopDown().filter { it.isFile }.map {
            ProjectFile(it.name, dir.toPath().relativize(it.toPath()).toString().replace(File.separatorChar, '/'), it.lastModified())
        }.sortedBy { it.relativePath }.toList()
    }

    fun read(project: String, path: String): String = resolve(project, path).readText(Charsets.UTF_8)

    fun write(project: String, path: String, content: String) {
        val target = resolve(project, path)
        target.parentFile?.mkdirs()
        val temp = File(target.parentFile, ".${target.name}.${UUID.randomUUID()}.tmp")
        try {
            temp.writeText(content, Charsets.UTF_8)
            if (target.exists() && !target.delete()) error("Could not replace existing file")
            check(temp.renameTo(target)) { "Could not commit saved file" }
        } finally { if (temp.exists()) temp.delete() }
    }

    fun createFile(project: String, path: String) {
        val target = resolve(project, path)
        target.parentFile?.mkdirs()
        check(target.createNewFile()) { "File already exists" }
    }

    fun deleteFile(project: String, path: String) {
        val target = resolve(project, path)
        check(target.isFile && target.delete()) { "Could not delete file" }
    }

    fun deleteProject(project: String) {
        val dir = projectDir(project)
        check(dir.deleteRecursively()) { "Could not delete project" }
    }

    private fun projectDir(project: String): File {
        val dir = File(root, validateName(project)).canonicalFile
        require(dir.parentFile == root.canonicalFile && dir.isDirectory) { "Project not found" }
        return dir
    }

    private fun resolve(project: String, path: String): File {
        require(path.isNotBlank() && !path.startsWith("/") && '\\' !in path) { "Invalid relative path" }
        val dir = projectDir(project)
        val target = File(dir, path).canonicalFile
        require(target.toPath().startsWith(dir.toPath())) { "Path escapes project directory" }
        return target
    }

    private fun validateName(name: String): String {
        val value = name.trim()
        require(value.matches(Regex("[A-Za-z0-9 _.-]{1,48}")) && value != "." && value != "..") { "Use 1-48 letters, numbers, spaces, dots, _ or -" }
        return value
    }
}
