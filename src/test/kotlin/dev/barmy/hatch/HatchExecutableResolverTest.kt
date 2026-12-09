package dev.barmy.hatch

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.nio.file.Path

class HatchExecutableResolverTest {
    private val project = Path.of("work", "demo").toAbsolutePath()
    private val separator = if (java.io.File.separatorChar == '\\') ";" else ":"

    private fun resolve(executable: String, path: List<Path> = emptyList(), known: List<Path> = emptyList(), files: Set<Path>) =
        HatchExecutableResolver.resolve(executable, project, true, path.joinToString(separator), known) { it in files }

    @Test fun `explicit paths are left untouched`() {
        assertEquals("D:\\tools\\hatch.exe", resolve("D:\\tools\\hatch.exe", files = emptySet()))
    }

    @Test fun `PATH wins over the project environment`() {
        val global = Path.of("bin").toAbsolutePath().resolve("hatch.exe")
        val venv = project.resolve(".venv").resolve("Scripts").resolve("hatch.exe")
        assertEquals(global.toString(), resolve("hatch", listOf(Path.of("other").toAbsolutePath(), global.parent), files = setOf(global, venv)))
    }

    @Test fun `hatch installed only into the project venv is found`() {
        val venv = project.resolve(".venv").resolve("Scripts").resolve("hatch.exe")
        assertEquals(venv.toString(), resolve("hatch", listOf(Path.of("other").toAbsolutePath()), files = setOf(venv)))
    }

    @Test fun `per-user install locations are searched after PATH and venv`() {
        val user = Path.of("home", ".local", "bin", "hatch.exe").toAbsolutePath()
        assertEquals(user.toString(), resolve("hatch", known = listOf(user.parent), files = setOf(user)))
    }

    @Test fun `unresolved names fall back to the bare name`() {
        assertEquals("hatch", resolve("hatch", listOf(Path.of("other").toAbsolutePath()), files = emptySet()))
    }
}
