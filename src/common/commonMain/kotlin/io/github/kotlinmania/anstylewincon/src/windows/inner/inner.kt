// port-lint: source src/windows.rs
package io.github.kotlinmania.anstylewincon.src.windows.inner

import io.github.kotlinmania.rustlang.core.mem.transmute
import io.github.kotlinmania.rustlang.core.result.Result

public val FOREGROUND_CYAN: CONSOLE_CHARACTER_ATTRIBUTES = FOREGROUND_BLUE or FOREGROUND_GREEN

public val FOREGROUND_MAGENTA: CONSOLE_CHARACTER_ATTRIBUTES = FOREGROUND_BLUE or FOREGROUND_RED

public val FOREGROUND_YELLOW: CONSOLE_CHARACTER_ATTRIBUTES = FOREGROUND_GREEN or FOREGROUND_RED

public val FOREGROUND_WHITE: CONSOLE_CHARACTER_ATTRIBUTES = FOREGROUND_BLUE or FOREGROUND_GREEN or FOREGROUND_RED

public sealed class IoError {
    public data object BrokenPipe : IoError()
    public data class RawOs(public var value: Int) : IoError()

    public companion object {
        public fun last_os_error(): IoError = IoError.RawOs(Error.last_os_error().raw_os_error().unwrap())
    }
}

public fun fromError(io: IoError): Error =
    when (io) {
        IoError.BrokenPipe -> {
            Error.new(ErrorKind.BrokenPipe, "console is detached")
        }
        is IoError.RawOs -> {
            val (code) = io
            Error.from_raw_os_error(code)
        }
    }

public fun get_screen_buffer_info(handle: RawHandle): Result<IoError> {
    return run {
        val handle1 = transmute(handle)
        if (handle1 == 0) {
            return Result.Err(IoError.BrokenPipe)
        }
        val info: CONSOLE_SCREEN_BUFFER_INFO  = Result<IoError>()
        if (Win32.System.Console.GetConsoleScreenBufferInfo(handle1, info) != 0) {
            Result.Ok(info)
        } else {
            Result.Err(IoError.last_os_error())
        }
    }
}

public fun set_console_text_attributes(handle: RawHandle, attributes: CONSOLE_CHARACTER_ATTRIBUTES): Result<Unit, IoError> {
    return run {
        val handle1 = transmute(handle)
        if (handle1 == 0) {
            return Result.Err<Unit, IoError>(IoError.BrokenPipe)
        }
        if (Win32.System.Console.SetConsoleTextAttribute(handle1, attributes) != 0) {
            Result.Ok<Unit, IoError>(Unit)
        } else {
            Result.Err<Unit, IoError>(IoError.last_os_error())
        }
    }
}

public fun get_colors(info: CONSOLE_SCREEN_BUFFER_INFO): Pair<AnsiColor, AnsiColor> {
    val attributes = info.wAttributes
    val bg = from_nibble(attributes shr 4)
    val fg = from_nibble(attributes)
    return Pair(fg, bg)
}

public fun set_colors(fg: AnsiColor, bg: AnsiColor): CONSOLE_CHARACTER_ATTRIBUTES = to_nibble(bg) shl 4 or to_nibble(fg)

public fun from_nibble(color: CONSOLE_CHARACTER_ATTRIBUTES): AnsiColor =
    if (color and FOREGROUND_WHITE == FOREGROUND_WHITE) {
        // 3 bits high
        AnsiColor.White
    } else if (color and FOREGROUND_CYAN == FOREGROUND_CYAN) {
        // 2 bits high
        AnsiColor.Cyan
    } else if (color and FOREGROUND_YELLOW == FOREGROUND_YELLOW) {
        // 2 bits high
        AnsiColor.Yellow
    } else if (color and FOREGROUND_MAGENTA == FOREGROUND_MAGENTA) {
        // 2 bits high
        AnsiColor.Magenta
    } else if (color and FOREGROUND_RED == FOREGROUND_RED) {
        // 1 bit high
        AnsiColor.Red
    } else if (color and FOREGROUND_GREEN == FOREGROUND_GREEN) {
        // 1 bit high
        AnsiColor.Green
    } else if (color and FOREGROUND_BLUE == FOREGROUND_BLUE) {
        // 1 bit high
        AnsiColor.Blue
    } else {
        // 0 bits high
        AnsiColor.Black
    }.bright(color and FOREGROUND_INTENSITY == FOREGROUND_INTENSITY)

public fun to_nibble(color: AnsiColor): CONSOLE_CHARACTER_ATTRIBUTES {
    var attributes = 0
    attributes = attributes or when (color.bright(false)) {
        AnsiColor.Black -> 0
        AnsiColor.Red -> FOREGROUND_RED
        AnsiColor.Green -> FOREGROUND_GREEN
        AnsiColor.Yellow -> FOREGROUND_YELLOW
        AnsiColor.Blue -> FOREGROUND_BLUE
        AnsiColor.Magenta -> FOREGROUND_MAGENTA
        AnsiColor.Cyan -> FOREGROUND_CYAN
        AnsiColor.White -> FOREGROUND_WHITE
        AnsiColor.BrightBlack, AnsiColor.BrightRed, AnsiColor.BrightGreen, AnsiColor.BrightYellow, AnsiColor.BrightBlue, AnsiColor.BrightMagenta, AnsiColor.BrightCyan, AnsiColor.BrightWhite -> error("brights were toggled off")
    }
    if (color.is_bright()) {
        attributes = attributes or FOREGROUND_INTENSITY
    }
    return attributes
}
