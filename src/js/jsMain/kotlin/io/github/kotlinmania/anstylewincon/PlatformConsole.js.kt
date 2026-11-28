package io.github.kotlinmania.anstylewincon

import ai.solace.tui.anstyle.AnsiColor
import io.github.kotlinmania.anstylewincon.ansi.formatAnsiColoredBytes
import io.github.kotlinmania.anstylewincon.windows.IoError
import io.github.kotlinmania.rustlang.core.result.Result

internal actual fun platformStdHandle(isStderr: Boolean): Long = 0L

internal actual fun platformGetScreenBufferAttributes(handle: Long): Result<UShort, IoError> =
    Result.Err(IoError.BrokenPipe)

internal actual fun platformSetConsoleTextAttributes(
    handle: Long,
    attributes: UShort,
): Result<Unit, IoError> = Result.Err(IoError.BrokenPipe)

internal actual fun platformWriteStandardStream(
    isStderr: Boolean,
    fg: AnsiColor?,
    bg: AnsiColor?,
    data: ByteArray,
): Result<Int, WinconIoError> {
    val bytes = formatAnsiColoredBytes(fg = fg, bg = bg, data = data)
    val text = bytes.decodeToString()
    if (!jsWriteStandardStream(isStderr = isStderr, text = text)) {
        print(text)
    }
    return Result.Ok(data.size)
}

private fun jsWriteStandardStream(
    isStderr: Boolean,
    text: String,
): Boolean =
    js(
        "(typeof process !== 'undefined' && process && ((isStderr ? process.stderr : process.stdout) && typeof (isStderr ? process.stderr : process.stdout).write === 'function') ? ((isStderr ? process.stderr : process.stdout).write(text), true) : false)",
    ).unsafeCast<Boolean>()
