// port-lint: source src/ansi.rs
package io.github.kotlinmania.anstylewincon.ansi

import ai.solace.tui.anstyle.AnsiColor
import ai.solace.tui.anstyle.Reset
import io.github.kotlinmania.anstylewincon.SinkWriteStream
import io.github.kotlinmania.anstylewincon.WinconIoError
import io.github.kotlinmania.anstylewincon.WriteStream
import io.github.kotlinmania.io.Buffer
import io.github.kotlinmania.io.Sink
import io.github.kotlinmania.io.readByteArray
import io.github.kotlinmania.rustlang.core.result.Result

// Low-level ANSI-styling

/**
 * Write ANSI colored text to [stream].
 */
public fun <S : WriteStream> writeColored(
    stream: S,
    fg: AnsiColor?,
    bg: AnsiColor?,
    data: ByteArray,
): Result<Int, WinconIoError> {
    val nonDefault = fg != null || bg != null

    if (nonDefault) {
        if (fg != null) {
            val fgBytes = fg.renderFg().toString().encodeToByteArray()
            when (val res = stream.write(fgBytes)) {
                is Result.Ok -> Unit
                is Result.Err -> return Result.Err(res.value)
            }
        }
        if (bg != null) {
            val bgBytes = bg.renderBg().toString().encodeToByteArray()
            when (val res = stream.write(bgBytes)) {
                is Result.Ok -> Unit
                is Result.Err -> return Result.Err(res.value)
            }
        }
    }
    val written =
        when (val res = stream.write(data)) {
            is Result.Ok -> res.value
            is Result.Err -> return Result.Err(res.value)
        }
    if (nonDefault) {
        val resetBytes = Reset.render().toString().encodeToByteArray()
        when (val res = stream.write(resetBytes)) {
            is Result.Ok -> Unit
            is Result.Err -> return Result.Err(res.value)
        }
    }
    return Result.Ok(written)
}

/**
 * Write ANSI colored text to a [Sink].
 */
public fun writeColored(
    stream: Sink,
    fg: AnsiColor?,
    bg: AnsiColor?,
    data: ByteArray,
): Result<Int, WinconIoError> = writeColored(SinkWriteStream(stream), fg, bg, data)

internal fun formatAnsiColoredBytes(
    fg: AnsiColor?,
    bg: AnsiColor?,
    data: ByteArray,
): ByteArray {
    val buffer = Buffer()
    writeColored(buffer, fg, bg, data)
    return buffer.readByteArray()
}
