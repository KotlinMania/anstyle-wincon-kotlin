// port-lint: source src/windows.rs
package io.github.kotlinmania.anstylewincon.windows

import ai.solace.tui.anstyle.AnsiColor
import io.github.kotlinmania.anstylewincon.AsHandle
import io.github.kotlinmania.anstylewincon.ConsoleStreamHandle
import io.github.kotlinmania.anstylewincon.WinconIoError
import io.github.kotlinmania.anstylewincon.WriteStream
import io.github.kotlinmania.anstylewincon.platformGetScreenBufferInfo
import io.github.kotlinmania.anstylewincon.platformSetConsoleTextAttributes
import io.github.kotlinmania.anstylewincon.platformStdHandle
import io.github.kotlinmania.rustlang.core.clone.Clone
import io.github.kotlinmania.rustlang.core.convert.From
import io.github.kotlinmania.rustlang.core.convert.Into
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.std.sync.oncelock.OnceLock

// Low-level wincon-styling

public typealias StdioColorResult = Result<Pair<AnsiColor, AnsiColor>, WinconIoError>

internal typealias StdioColorInnerResult = Result<Pair<AnsiColor, AnsiColor>, IoError>

internal const val FOREGROUND_BLUE: UShort = 1u
internal const val FOREGROUND_GREEN: UShort = 2u
internal const val FOREGROUND_RED: UShort = 4u
internal const val FOREGROUND_INTENSITY: UShort = 8u
internal const val FOREGROUND_CYAN: UShort = 3u
internal const val FOREGROUND_MAGENTA: UShort = 5u
internal const val FOREGROUND_YELLOW: UShort = 6u
internal const val FOREGROUND_WHITE: UShort = 7u

private val stdoutInitialColorsCell: OnceLock<StdioColorInnerResult> = OnceLock.new()
private val stderrInitialColorsCell: OnceLock<StdioColorInnerResult> = OnceLock.new()

internal sealed class IoError :
    Clone<IoError>,
    Into<WinconIoError> {
    data object BrokenPipe : IoError()

    data class RawOs(
        val code: Int,
    ) : IoError()

    override fun clone(): IoError = this

    override fun into(): WinconIoError = WinconIoErrorConverter.from(this)

    companion object {
        fun lastOsError(code: Int): IoError = RawOs(code)
    }
}

internal object WinconIoErrorConverter : From<IoError, WinconIoError> {
    override fun from(value: IoError): WinconIoError =
        when (value) {
            IoError.BrokenPipe -> WinconIoError.brokenPipe()
            is IoError.RawOs -> WinconIoError.fromRawOsError(value.code)
        }
}

/**
 * Cached [getColors] call for standard output.
 */
public fun stdoutInitialColors(): StdioColorResult =
    stdoutInitialColorsCell
        .getOrInit { getColorsInner(ConsoleStreamHandle(platformStdHandle(isStderr = false))) }
        .clone()
        .mapErr(IoError::into)

/**
 * Cached [getColors] call for standard error.
 */
public fun stderrInitialColors(): StdioColorResult =
    stderrInitialColorsCell
        .getOrInit { getColorsInner(ConsoleStreamHandle(platformStdHandle(isStderr = true))) }
        .clone()
        .mapErr(IoError::into)

/**
 * Apply colors to future writes on [stream].
 *
 * **Note:** Make sure any buffers are first flushed or else these colors will apply.
 */
public fun <S : AsHandle> setColors(
    stream: S,
    fg: AnsiColor,
    bg: AnsiColor,
): Result<Unit, WinconIoError> = setColorsInner(stream, fg, bg).mapErr(IoError::into)

private fun <S : AsHandle> setColorsInner(
    stream: S,
    fg: AnsiColor,
    bg: AnsiColor,
): Result<Unit, IoError> {
    val handle = stream.asRawHandle()
    val attributes = packConsoleColors(fg, bg)
    return setConsoleTextAttributes(handle, attributes)
}

/**
 * Get the colors currently active on [stream].
 */
public fun <S : AsHandle> getColors(stream: S): StdioColorResult = getColorsInner(stream).mapErr(IoError::into)

private fun <S : AsHandle> getColorsInner(stream: S): StdioColorInnerResult {
    val handle = stream.asRawHandle()
    val attributes =
        when (val res = getScreenBufferInfo(handle)) {
            is Result.Ok -> res.value
            is Result.Err -> return Result.Err(res.value)
        }
    val (fg, bg) = unpackConsoleColors(attributes)
    return Result.Ok(Pair(fg, bg))
}

internal fun <S> writeColored(
    stream: S,
    fg: AnsiColor?,
    bg: AnsiColor?,
    data: ByteArray,
    initial: StdioColorResult,
): Result<Int, WinconIoError> where S : AsHandle, S : WriteStream {
    val (initialFg, initialBg) =
        when (initial) {
            is Result.Ok -> initial.value
            is Result.Err -> return Result.Err(initial.value)
        }
    val nonDefault = fg != null || bg != null

    if (nonDefault) {
        val resolvedFg = fg ?: initialFg
        val resolvedBg = bg ?: initialBg
        // Ensure everything is written with the last set of colors before applying the next set
        when (val res = stream.flush()) {
            is Result.Ok -> Unit
            is Result.Err -> return Result.Err(res.value)
        }
        when (val res = setColors(stream, resolvedFg, resolvedBg)) {
            is Result.Ok -> Unit
            is Result.Err -> return Result.Err(res.value)
        }
    }
    val written =
        when (val res = stream.write(data)) {
            is Result.Ok -> res.value
            is Result.Err -> return Result.Err(res.value)
        }
    if (nonDefault) {
        // Ensure everything is written with the last set of colors before applying the next set
        when (val res = stream.flush()) {
            is Result.Ok -> Unit
            is Result.Err -> return Result.Err(res.value)
        }
        when (val res = setColors(stream, initialFg, initialBg)) {
            is Result.Ok -> Unit
            is Result.Err -> return Result.Err(res.value)
        }
    }
    return Result.Ok(written)
}

internal fun getScreenBufferInfo(handle: Long): Result<UShort, IoError> {
    if (handle == 0L) {
        return Result.Err(IoError.BrokenPipe)
    }
    return platformGetScreenBufferInfo(handle)
}

internal fun setConsoleTextAttributes(
    handle: Long,
    attributes: UShort,
): Result<Unit, IoError> {
    if (handle == 0L) {
        return Result.Err(IoError.BrokenPipe)
    }
    return platformSetConsoleTextAttributes(handle, attributes)
}

/**
 * Unpack Windows `CONSOLE_CHARACTER_ATTRIBUTES` into foreground and background [AnsiColor]s.
 */
public fun unpackConsoleColors(attributes: UShort): Pair<AnsiColor, AnsiColor> {
    val attrInt = attributes.toInt()
    val bg = fromNibble(((attrInt ushr 4) and 0xF).toUShort())
    val fg = fromNibble((attrInt and 0xF).toUShort())
    return Pair(fg, bg)
}

/**
 * Pack foreground and background [AnsiColor]s into Windows `CONSOLE_CHARACTER_ATTRIBUTES`.
 */
public fun packConsoleColors(
    fg: AnsiColor,
    bg: AnsiColor,
): UShort {
    val bgNibble = toNibble(bg).toInt()
    val fgNibble = toNibble(fg).toInt()
    return ((bgNibble shl 4) or fgNibble).toUShort()
}

/**
 * Decode a 4-bit Win32 console attribute nibble into an [AnsiColor].
 */
public fun fromNibble(color: UShort): AnsiColor {
    val base =
        if ((color and FOREGROUND_WHITE) == FOREGROUND_WHITE) {
            // 3 bits high
            AnsiColor.White
        } else if ((color and FOREGROUND_CYAN) == FOREGROUND_CYAN) {
            // 2 bits high
            AnsiColor.Cyan
        } else if ((color and FOREGROUND_YELLOW) == FOREGROUND_YELLOW) {
            // 2 bits high
            AnsiColor.Yellow
        } else if ((color and FOREGROUND_MAGENTA) == FOREGROUND_MAGENTA) {
            // 2 bits high
            AnsiColor.Magenta
        } else if ((color and FOREGROUND_RED) == FOREGROUND_RED) {
            // 1 bit high
            AnsiColor.Red
        } else if ((color and FOREGROUND_GREEN) == FOREGROUND_GREEN) {
            // 1 bit high
            AnsiColor.Green
        } else if ((color and FOREGROUND_BLUE) == FOREGROUND_BLUE) {
            // 1 bit high
            AnsiColor.Blue
        } else {
            // 0 bits high
            AnsiColor.Black
        }
    return base.bright((color and FOREGROUND_INTENSITY) == FOREGROUND_INTENSITY)
}

/**
 * Encode an [AnsiColor] into a 4-bit Win32 console attribute nibble.
 */
public fun toNibble(color: AnsiColor): UShort {
    var attributes =
        when (color.bright(false)) {
            AnsiColor.Black -> 0u
            AnsiColor.Red -> FOREGROUND_RED
            AnsiColor.Green -> FOREGROUND_GREEN
            AnsiColor.Yellow -> FOREGROUND_YELLOW
            AnsiColor.Blue -> FOREGROUND_BLUE
            AnsiColor.Magenta -> FOREGROUND_MAGENTA
            AnsiColor.Cyan -> FOREGROUND_CYAN
            AnsiColor.White -> FOREGROUND_WHITE
            AnsiColor.BrightBlack,
            AnsiColor.BrightRed,
            AnsiColor.BrightGreen,
            AnsiColor.BrightYellow,
            AnsiColor.BrightBlue,
            AnsiColor.BrightMagenta,
            AnsiColor.BrightCyan,
            AnsiColor.BrightWhite,
            -> error("brights were toggled off")
        }
    if (color.isBright()) {
        attributes = attributes or FOREGROUND_INTENSITY
    }
    return attributes
}
