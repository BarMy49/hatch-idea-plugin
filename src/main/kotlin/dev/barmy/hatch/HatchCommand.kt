package dev.barmy.hatch

import com.intellij.execution.ExecutionException
import com.intellij.execution.configurations.GeneralCommandLine
import com.intellij.execution.process.CapturingProcessHandler
import com.intellij.execution.process.ProcessOutput
import java.nio.charset.StandardCharsets
import java.nio.file.Path

/** No shell interpolation: arguments are passed to Hatch separately. */
object HatchCommand {
    fun line(executable: String, directory: Path, args: List<String>): GeneralCommandLine =
        GeneralCommandLine(HatchExecutableResolver.resolve(executable, directory))
            .withWorkDirectory(directory.toFile())
            .withCharset(StandardCharsets.UTF_8)
            .withParameters(args)

    fun notFoundHint(executable: String, error: Throwable): String = (error.message ?: "Cannot run $executable") +
        "\nHatch was not found. Install it (for example `pipx install hatch` or `pip install hatch` in the project .venv), " +
        "or set the full path to hatch.exe in Settings > Tools > Hatch. If you just installed it, restart PyCharm."

    /** Must run on a background thread, never on Swing's EDT. */
    fun capture(executable: String, directory: Path, args: List<String>, timeoutMs: Int = 20_000): ProcessOutput {
        val handler = try { CapturingProcessHandler(line(executable, directory, args)) }
        catch (error: ExecutionException) { throw ExecutionException(notFoundHint(executable, error), error) }
        return handler.runProcess(timeoutMs)
    }
}
