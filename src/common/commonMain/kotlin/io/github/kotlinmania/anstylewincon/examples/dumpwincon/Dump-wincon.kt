// port-lint: source examples/dump-wincon.rs
package io.github.kotlinmania.anstylewincon.examples.dumpwincon

import io.github.kotlinmania.rustlang.core.result.Result

public fun main(): Result<Unit, Error> {
    val args = when (val tryResult = Args.parse()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Unit, Error>(tryResult.errValue()) }
    val stdout = stdout()
    val stdout1 = stdout.lock()
    for (fixed in 0 until 16) {
        val style = style(fixed, args.layer, args.effects)
        print_number(stdout1, fixed, style)
        if (fixed == 7 || fixed == 15) {
            stdout1.write_colored(null, null, "\n".encodeToByteArray())
        }
    }
    for (r in 0 until 6) {
        stdout1.write_colored(null, null, "\n".encodeToByteArray())
        for (g in 0 until 6) {
            for (b in 0 until 6) {
                val fixed1 = r * 36 + g * 6 + b + 16
                val style1 = style(fixed1, args.layer, args.effects)
                print_number(stdout1, fixed1, style1)
            }
            stdout1.write_colored(null, null, "\n".encodeToByteArray())
        }
    }
    for (c in 0 until 24) {
        if (0 == c % 8) {
            stdout1.write_colored(null, null, "\n".encodeToByteArray())
        }
        val fixed2 = 232 + c
        val style2 = style(fixed2, args.layer, args.effects)
        print_number(stdout1, fixed2, style2)
    }
    return Result.Ok<Unit, Error>(Unit)
}

public fun style(fixed: UByte, layer: Layer, effects: Effects): Style {
    val color = Ansi256Color(fixed).into()
    return (when (layer) {
        Layer.Fg -> Style.new().fg_color(color)
        Layer.Bg -> Style.new().bg_color(color)
        Layer.Underline -> Style.new().underline_color(color)
    }) or effects
}

public fun print_number(stdout: StdoutLock, fixed: UByte, style: Style): Result<Unit> {
    val fg =
        style.get_fg_color().and_then({ c -> when (c) {
            is Color.Ansi -> {
                val (c1) = c
                c1
            }
            is Color.Ansi256 -> {
                val (c2) = c
                c2.into_ansi()
            }
            is Color.Rgb -> null
        } })
    val bg =
        style.get_bg_color().and_then({ c -> when (c) {
            is Color.Ansi -> {
                val (c1) = c
                c1
            }
            is Color.Ansi256 -> {
                val (c2) = c
                c2.into_ansi()
            }
            is Color.Rgb -> null
        } })
    return stdout.write_colored(fg, bg, ("$fixed").encodeToByteArray().asUByteArray()).map({ Unit })
}

public data class Args(
    public var effects: Effects = Effects(),
    public var layer: Layer = Layer(),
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
                    arg is Long && arg.value == "layer" -> {
                        res.layer = when (val tryResult = when (val tryResult = args.value()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Args, Error>(tryResult.errValue()) }.parse_with({ s -> when (s) {
                            "fg" -> Result.Ok(Layer.Fg)
                            "bg" -> Result.Ok(Layer.Bg)
                            "underline" -> Result.Ok(Layer.Underline)
                            else -> Result.Err("expected values fg, bg, underline")
                        } })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Args, Error>(tryResult.errValue()) }
                    }
                    arg is Long && arg.value == "effect" -> {
                        val EFFECTS: List<Pair<String, Effects>> = listOf(Pair("bold", Effects.BOLD), Pair("dimmed", Effects.DIMMED), Pair("italic", Effects.ITALIC), Pair("underline", Effects.UNDERLINE), Pair("double_underline", Effects.UNDERLINE), Pair("curly_underline", Effects.CURLY_UNDERLINE), Pair("dotted_underline", Effects.DOTTED_UNDERLINE), Pair("dashed_underline", Effects.DASHED_UNDERLINE), Pair("blink", Effects.BLINK), Pair("invert", Effects.INVERT), Pair("hidden", Effects.HIDDEN), Pair("strikethrough", Effects.STRIKETHROUGH))
                        val effect =
                            when (val tryResult = when (val tryResult = args.value()) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Args, Error>(tryResult.errValue()) }.parse_with({ s ->
                                ((EFFECTS.into_iter().indexOf({ (name, _) -> name == s }).takeIf { it >= 0 })?.let({ (_, effect) -> effect })?.let { Result.Ok(it) } ?: Result.Err({
                                    "expected one of " + (EFFECTS.into_iter().map({ (n, _) -> n }).collect<Vec>().join(", ")).toString()
                                }()))
                            })) { is Result.Ok<*, *> -> tryResult.okValue(); is Result.Err<*, *> -> return Result.Err<Args, Error>(tryResult.errValue()) }
                        res.effects = res.effects.insert(effect)
                    }
                    else -> { return Result.Err<Args, Error>(arg.unexpected()) }
                }
            }
            return Result.Ok<Args, Error>(res)
        }
    }
}

public enum class Layer(
    public val value: UInt,
) {
    Fg(0u),
    Bg(1u),
    Underline(2u),
}
