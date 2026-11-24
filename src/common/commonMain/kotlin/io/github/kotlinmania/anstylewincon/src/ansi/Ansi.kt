// port-lint: source src/ansi.rs
package io.github.kotlinmania.anstylewincon.src.ansi

import io.github.kotlinmania.rustlang.core.result.Result

// Low-level ANSI-styling

/**
 * Write ANSI colored text to the stream
 */
public fun <S : Write<S>> write_colored(stream: S, fg: AnsiColor?, bg: AnsiColor?, data: List<UByte>): Result<ULong> {
    val non_default = fg != null || bg != null
    if (non_default) {
        if (fg != null) {
            val fg1 = fg
            stream.append("${fg1.render_fg()}")
        }
        if (bg != null) {
            val bg1 = bg
            stream.append("${bg1.render_bg()}")
        }
    }
    val written = when (val tryResult = stream.write(data)) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err(tryResult.errValue()) }
    if (non_default) {
        stream.append("${Reset.render()}")
    }
    return Result.Ok(written)
}
