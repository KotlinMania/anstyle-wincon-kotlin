// port-lint: source src/stream.rs
package io.github.kotlinmania.anstylewincon

import ai.solace.tui.anstyle.AnsiColor
import io.github.kotlinmania.anstylewincon.ansi.formatAnsiColoredBytes
import io.github.kotlinmania.anstylewincon.ansi.writeColored as writeAnsiColored
import io.github.kotlinmania.io.Buffer
import io.github.kotlinmania.io.Sink
import io.github.kotlinmania.io.readByteArray
import io.github.kotlinmania.io.readString
import io.github.kotlinmania.rustlang.core.result.Result

/**
 * Extend byte output streams and standard console streams with wincon styling.
 */
public interface WinconStream {
    /**
     * Write colored text to the stream.
     */
    public fun writeColored(
        fg: AnsiColor?,
        bg: AnsiColor?,
        data: ByteArray,
    ): Result<Int, WinconIoError>
}

/**
 * [WinconStream] backed by a [WriteStream].
 */
public class WriteStreamWinconStream(
    public val stream: WriteStream,
) : WinconStream {
    override fun writeColored(
        fg: AnsiColor?,
        bg: AnsiColor?,
        data: ByteArray,
    ): Result<Int, WinconIoError> = writeAnsiColored(stream, fg, bg, data)
}

/**
 * [WinconStream] backed by a [Buffer].
 */
public class BufferWinconStream(
    public val buffer: Buffer = Buffer(),
) : WinconStream {
    override fun writeColored(
        fg: AnsiColor?,
        bg: AnsiColor?,
        data: ByteArray,
    ): Result<Int, WinconIoError> = writeAnsiColored(buffer, fg, bg, data)

    /**
     * Drains the buffered bytes as a [ByteArray].
     */
    public fun readBytes(): ByteArray = buffer.readByteArray()

    /**
     * Drains the buffered bytes as UTF-8 text.
     */
    public fun readUtf8(): String = buffer.readString()
}

/**
 * [WinconStream] writing ANSI escape sequences into a [Sink].
 */
public class SinkWinconStream(
    public val sink: Sink,
) : WinconStream {
    override fun writeColored(
        fg: AnsiColor?,
        bg: AnsiColor?,
        data: ByteArray,
    ): Result<Int, WinconIoError> = writeAnsiColored(sink, fg, bg, data)
}

/**
 * Locked standard output [WinconStream].
 */
public object StdoutLockWinconStream : WinconStream {
    override fun writeColored(
        fg: AnsiColor?,
        bg: AnsiColor?,
        data: ByteArray,
    ): Result<Int, WinconIoError> = platformWriteStandardStream(isStderr = false, fg = fg, bg = bg, data = data)
}

/**
 * Locked standard error [WinconStream].
 */
public object StderrLockWinconStream : WinconStream {
    override fun writeColored(
        fg: AnsiColor?,
        bg: AnsiColor?,
        data: ByteArray,
    ): Result<Int, WinconIoError> = platformWriteStandardStream(isStderr = true, fg = fg, bg = bg, data = data)
}

/**
 * [WinconStream] writing colored output to standard output.
 */
public object StdoutWinconStream : WinconStream {
    /**
     * Acquires the standard output lock handle.
     */
    public fun lock(): StdoutLockWinconStream = StdoutLockWinconStream

    override fun writeColored(
        fg: AnsiColor?,
        bg: AnsiColor?,
        data: ByteArray,
    ): Result<Int, WinconIoError> {
        // Ensure exclusive access
        return lock().writeColored(fg, bg, data)
    }
}

/**
 * [WinconStream] writing colored output to standard error.
 */
public object StderrWinconStream : WinconStream {
    /**
     * Acquires the standard error lock handle.
     */
    public fun lock(): StderrLockWinconStream = StderrLockWinconStream

    override fun writeColored(
        fg: AnsiColor?,
        bg: AnsiColor?,
        data: ByteArray,
    ): Result<Int, WinconIoError> {
        // Ensure exclusive access
        return lock().writeColored(fg, bg, data)
    }
}

/**
 * Write colored text to this [WriteStream] via [io.github.kotlinmania.anstylewincon.ansi.writeColored].
 */
public fun WriteStream.writeColored(
    fg: AnsiColor?,
    bg: AnsiColor?,
    data: ByteArray,
): Result<Int, WinconIoError> = writeAnsiColored(this, fg, bg, data)

/**
 * Write colored text to this [Sink] via [io.github.kotlinmania.anstylewincon.ansi.writeColored].
 */
public fun Sink.writeColored(
    fg: AnsiColor?,
    bg: AnsiColor?,
    data: ByteArray,
): Result<Int, WinconIoError> = writeAnsiColored(this, fg, bg, data)

/**
 * Write colored text to this [Buffer] via [io.github.kotlinmania.anstylewincon.ansi.writeColored].
 */
public fun Buffer.writeColored(
    fg: AnsiColor?,
    bg: AnsiColor?,
    data: ByteArray,
): Result<Int, WinconIoError> = writeAnsiColored(this, fg, bg, data)

/**
 * Write colored text into this mutable unsigned byte buffer.
 */
public fun MutableList<UByte>.writeColored(
    fg: AnsiColor?,
    bg: AnsiColor?,
    data: ByteArray,
): Result<Int, WinconIoError> {
    val formatted = formatAnsiColoredBytes(fg = fg, bg = bg, data = data)
    for (b in formatted) {
        add(b.toUByte())
    }
    return Result.Ok(data.size)
}
