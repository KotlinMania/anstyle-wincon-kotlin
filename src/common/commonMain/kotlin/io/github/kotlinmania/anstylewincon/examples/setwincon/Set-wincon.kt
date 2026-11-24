// port-lint: source examples/set-wincon.rs
package io.github.kotlinmania.anstylewincon.examples.setwincon

import io.github.kotlinmania.rustlang.core.result.Result

public fun main() {
    error("unsupported")
}

public data class Args(
    public var fg: Ansi256Color? = null,
    public var bg: Ansi256Color? = null,
) {
    public companion object {
        public fun parse(): Result<Args, Error> {
            val res = Args.default()
            val args = Parser.from_env()
            while (true) {
                val matchVal = when (val tryResult = args.next()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Args, Error>(tryResult.errValue()) }
                if (matchVal == null) break
                val arg = matchVal
                when {
                    arg is Long && arg.value == "fg" -> {
                        res.fg = when (val tryResult = when (val tryResult = args.value()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Args, Error>(tryResult.errValue()) }.parse_with({ s -> (s.toUByteOrNull()?.let { Result.Ok<UByte, String>(it) } ?: Result.Err<UByte, String>("failed to parse UByte")).map({ Ansi256Color(it) }) })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Args, Error>(tryResult.errValue()) }
                    }
                    arg is Long && arg.value == "bg" -> {
                        res.fg = when (val tryResult = when (val tryResult = args.value()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Args, Error>(tryResult.errValue()) }.parse_with({ s -> (s.toUByteOrNull()?.let { Result.Ok<UByte, String>(it) } ?: Result.Err<UByte, String>("failed to parse UByte")).map({ Ansi256Color(it) }) })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Args, Error>(tryResult.errValue()) }
                    }
                    else -> { return Result.Err<Args, Error>(arg.unexpected()) }
                }
            }
            return Result.Ok<Args, Error>(res)
        }
    }
}
