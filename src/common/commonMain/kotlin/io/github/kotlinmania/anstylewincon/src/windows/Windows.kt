// port-lint: source src/windows.rs
package io.github.kotlinmania.anstylewincon.src.windows

import io.github.kotlinmania.anstylewincon.src.windows.inner.IoError
import io.github.kotlinmania.anstylewincon.src.windows.inner.get_screen_buffer_info
import io.github.kotlinmania.anstylewincon.src.windows.inner.set_console_text_attributes
import io.github.kotlinmania.rustlang.core.result.Result

// Low-level wincon-styling

public typealias StdioColorResult = Result<Pair<AnsiColor, AnsiColor>>

public typealias StdioColorInnerResult = Result<Pair<AnsiColor, AnsiColor>, IoError>

/**
 * Cached [get_colors] call for [std.io.stdout]
 */
public fun stdout_initial_colors(): StdioColorResult {
    val INITIAL: OnceLock<StdioColorInnerResult>  = OnceLock.new()
    return INITIAL.get_or_init({ get_colors_(stdout()) }).clone().map_err(Into::into)
}

/**
 * Cached [get_colors] call for [std.io.stderr]
 */
public fun stderr_initial_colors(): StdioColorResult {
    val INITIAL: OnceLock<StdioColorInnerResult>  = OnceLock.new()
    return INITIAL.get_or_init({ get_colors_(stderr()) }).clone().map_err(Into::into)
}

/**
 * Apply colors to future writes
 *
 * **Note:** Make sure any buffers are first flushed or else these colors will apply
 */
public fun <S : AsHandle> set_colors(stream: S, fg: AnsiColor, bg: AnsiColor): Result<Unit> = set_colors_(stream, fg, bg).map_err(Into::into)

public fun <S : AsHandle> set_colors_(stream: S, fg: AnsiColor, bg: AnsiColor): Result<Unit, IoError> {
    val handle = stream.as_handle()
    val handle1 = handle.as_raw_handle()
    val attributes = io.github.kotlinmania.anstylewincon.src.windows.inner.set_colors(fg, bg)
    return set_console_text_attributes(handle1, attributes)
}

/**
 * Get the colors currently active on the console
 */
public fun <S : AsHandle> get_colors(stream: S): StdioColorResult = get_colors_(stream).map_err(Into::into)

public fun <S : AsHandle> get_colors_(stream: S): StdioColorInnerResult {
    val handle = stream.as_handle()
    val handle1 = handle.as_raw_handle()
    val info = when (val tryResult = get_screen_buffer_info(handle1)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
    val (fg, bg) = io.github.kotlinmania.anstylewincon.src.windows.inner.get_colors(info)
    return Result.Ok(Pair(fg, bg))
}

public fun <S> write_colored(stream: S, fg: AnsiColor?, bg: AnsiColor?, data: List<UByte>, initial: StdioColorResult): Result<ULong> where S : AsHandle, S : Write<S> {
    val (initial_fg, initial_bg) = when (val tryResult = initial) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()); else -> error("Unexpected Result variant: $tryResult") }
    val non_default = fg != null || bg != null
    if (non_default) {
        val fg1 = (fg ?: initial_fg)
        val bg1 = (bg ?: initial_bg)
        // Ensure everything is written with the last set of colors before applying the next set
        when (val tryResult = stream.flush()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        when (val tryResult = set_colors(stream, fg1, bg1)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
    }
    val written = when (val tryResult = stream.write(data)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
    if (non_default) {
        // Ensure everything is written with the last set of colors before applying the next set
        when (val tryResult = stream.flush()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
        when (val tryResult = set_colors(stream, initial_fg, initial_bg)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
    }
    return Result.Ok(written)
}
