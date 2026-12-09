package dev.barmy.hatch

import java.io.File
import java.nio.file.Files
import java.nio.file.Path

/**
 * Resolves a bare command name such as `hatch` to a real file.
 *
 * The IDE's PATH is captured when PyCharm starts, so Hatch installed afterwards (or installed only into the
 * project's virtual environment with `pip install hatch`) is not found by a plain PATH lookup. This checks the
 * IDE PATH first, then the project's virtual environments, then the usual per-user install locations.
 */
object HatchExecutableResolver {
    private val isWindows = File.separatorChar == '\\'

    fun resolve(executable: String, directory: Path?): String = resolve(
        executable, directory, isWindows, System.getenv("PATH").orEmpty(), knownDirectories(), Files::isRegularFile,
    )

    internal fun resolve(
        executable: String, directory: Path?, windows: Boolean, path: String,
        known: List<Path>, exists: (Path) -> Boolean,
    ): String {
        // Explicit paths are the user's choice; only bare names are searched for.
        if (executable.isBlank() || executable.contains('/') || executable.contains('\\')) return executable
        val names = if (!windows || executable.contains('.')) listOf(executable)
            else listOf("$executable.exe", "$executable.cmd", "$executable.bat", executable)
        val pathDirs = path.split(if (windows) ';' else ':').map { it.trim().trim('"') }.filter { it.isNotEmpty() }
            .mapNotNull { runCatching { Path.of(it) }.getOrNull() }
        val venvDirs = generateSequence(directory) { it.parent }.take(3).flatMap { root ->
            listOf(".venv", "venv", "env").map { root.resolve(it).resolve(if (windows) "Scripts" else "bin") }
        }.toList()
        for (dir in pathDirs + venvDirs + known) for (name in names) {
            val candidate = runCatching { dir.resolve(name) }.getOrNull() ?: continue
            if (exists(candidate)) return candidate.toString()
        }
        return executable
    }

    private fun knownDirectories(): List<Path> {
        val home = System.getProperty("user.home")?.let(Path::of)
        val dirs = mutableListOf<Path>()
        if (home != null) dirs.add(home.resolve(".local").resolve("bin")) // pipx, uv tool, Hatch installer on Unix
        if (isWindows) {
            System.getenv("LOCALAPPDATA")?.let(Path::of)?.let { local ->
                dirs.add(local.resolve("Programs").resolve("Hatch"))
                dirs.add(local.resolve("Microsoft").resolve("WinGet").resolve("Links"))
                dirs.addAll(children(local.resolve("Programs").resolve("Python")).map { it.resolve("Scripts") })
            }
            System.getenv("APPDATA")?.let(Path::of)?.let { roaming ->
                // pip install --user
                dirs.addAll(children(roaming.resolve("Python")).map { it.resolve("Scripts") })
            }
            System.getenv("ProgramFiles")?.let { dirs.add(Path.of(it, "Hatch")) }
            val drive = Path.of((System.getenv("SystemDrive") ?: "C:") + "\\")
            dirs.addAll(children(drive).filter { it.fileName?.toString()?.startsWith("Python", true) == true }
                .map { it.resolve("Scripts") })
        } else {
            dirs.addAll(listOf(Path.of("/usr/local/bin"), Path.of("/opt/homebrew/bin")))
        }
        return dirs
    }

    private fun children(dir: Path): List<Path> = runCatching {
        Files.list(dir).use { stream -> stream.filter(Files::isDirectory).sorted(Comparator.reverseOrder()).toList() }
    }.getOrDefault(emptyList())
}
