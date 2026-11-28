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
    val stream = if (isStderr) System.err else System.out
    stream.write(bytes)
    stream.flush()
    return Result.Ok(data.size)
}
