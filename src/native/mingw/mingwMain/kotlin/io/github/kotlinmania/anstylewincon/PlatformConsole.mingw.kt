package io.github.kotlinmania.anstylewincon

import ai.solace.tui.anstyle.AnsiColor
import io.github.kotlinmania.anstylewincon.windows.IoError
import io.github.kotlinmania.anstylewincon.windows.stderrInitialColors
import io.github.kotlinmania.anstylewincon.windows.stdoutInitialColors
import io.github.kotlinmania.libc.windows.fdopen
import io.github.kotlinmania.libc.windows.fflush
import io.github.kotlinmania.libc.windows.fputc
import io.github.kotlinmania.libc.windows.putchar
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.windowssys.windows.win32.foundation.GetLastError
import io.github.kotlinmania.windowssys.windows.win32.storage.filesystem.FlushFileBuffers
import io.github.kotlinmania.windowssys.windows.win32.system.console.CONSOLE_SCREEN_BUFFER_INFO
import io.github.kotlinmania.windowssys.windows.win32.system.console.GetConsoleScreenBufferInfo
import io.github.kotlinmania.windowssys.windows.win32.system.console.GetStdHandle
import io.github.kotlinmania.windowssys.windows.win32.system.console.STD_ERROR_HANDLE
import io.github.kotlinmania.windowssys.windows.win32.system.console.STD_OUTPUT_HANDLE
import io.github.kotlinmania.windowssys.windows.win32.system.console.SetConsoleTextAttribute
import io.github.kotlinmania.anstylewincon.windows.writeColored as writeWindowsColored

private val cachedStderrFile by lazy { fdopen(2, "wb") }

private class MingwStandardStream(
    private val isStderr: Boolean,
    private val rawHandle: Long,
) : AsHandle,
    WriteStream {
    override fun asRawHandle(): Long = rawHandle

    override fun write(buf: ByteArray): Result<Int, WinconIoError> {
        if (!isStderr) {
            for (byte in buf) {
                if (putchar(byte.toInt() and 0xFF) < 0) {
                    return Result.Err(WinconIoError.writeFailed("stdout write failed"))
                }
            }
        } else {
            val stderrFile = cachedStderrFile
            if (stderrFile != null) {
                for (byte in buf) {
                    if (fputc(byte.toInt() and 0xFF, stderrFile) < 0) {
                        return Result.Err(WinconIoError.writeFailed("stderr write failed"))
                    }
                }
                fflush(stderrFile)
            } else {
                print(buf.decodeToString())
            }
        }
        return Result.Ok(buf.size)
    }

    override fun flush(): Result<Unit, WinconIoError> {
        if (!isStderr) {
            fflush(null)
        } else {
            val stderrFile = cachedStderrFile
            if (stderrFile != null) {
                fflush(stderrFile)
            }
        }
        FlushFileBuffers(rawHandle)
        return Result.Ok(Unit)
    }
}

internal actual fun platformStdHandle(isStderr: Boolean): Long =
    GetStdHandle(if (isStderr) STD_ERROR_HANDLE else STD_OUTPUT_HANDLE)

internal actual fun platformGetScreenBufferInfo(handle: Long): Result<UShort, IoError> {
    if (handle == 0L) {
        return Result.Err(IoError.BrokenPipe)
    }
    val info = CONSOLE_SCREEN_BUFFER_INFO()
    if (GetConsoleScreenBufferInfo(handle, info) == 0) {
        return Result.Err(IoError.lastOsError(GetLastError().toInt()))
    }
    return Result.Ok(info.wAttributes)
}

internal actual fun platformSetConsoleTextAttributes(
    handle: Long,
    attributes: UShort,
): Result<Unit, IoError> {
    if (handle == 0L) {
        return Result.Err(IoError.BrokenPipe)
    }
    if (SetConsoleTextAttribute(handle, attributes) == 0) {
        return Result.Err(IoError.lastOsError(GetLastError().toInt()))
    }
    return Result.Ok(Unit)
}

internal actual fun platformWriteStandardStream(
    isStderr: Boolean,
    fg: AnsiColor?,
    bg: AnsiColor?,
    data: ByteArray,
): Result<Int, WinconIoError> {
    val initial = if (isStderr) stderrInitialColors() else stdoutInitialColors()
    val handle = platformStdHandle(isStderr = isStderr)
    val stream = MingwStandardStream(isStderr = isStderr, rawHandle = handle)
    return writeWindowsColored(stream = stream, fg = fg, bg = bg, data = data, initial = initial)
}
