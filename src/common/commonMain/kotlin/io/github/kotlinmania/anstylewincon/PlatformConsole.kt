package io.github.kotlinmania.anstylewincon

import ai.solace.tui.anstyle.AnsiColor
import io.github.kotlinmania.anstylewincon.windows.IoError
import io.github.kotlinmania.rustlang.core.result.Result

internal expect fun platformStdHandle(isStderr: Boolean): Long

internal expect fun platformGetScreenBufferAttributes(handle: Long): Result<UShort, IoError>

internal expect fun platformSetConsoleTextAttributes(
    handle: Long,
    attributes: UShort,
): Result<Unit, IoError>

internal expect fun platformWriteStandardStream(
    isStderr: Boolean,
    fg: AnsiColor?,
    bg: AnsiColor?,
    data: ByteArray,
): Result<Int, WinconIoError>
