// port-lint: tests src/windows.rs
package io.github.kotlinmania.anstylewincon.src.windows

// Low-level wincon-styling

public class WindowsinnerInlineTests {
    @kotlin.test.Test
    public fun to_from_nibble() {
        val COLORS: List<AnsiColor> = listOf(AnsiColor.Black, AnsiColor.Red, AnsiColor.Green, AnsiColor.Yellow, AnsiColor.Blue, AnsiColor.Magenta, AnsiColor.Cyan, AnsiColor.White, AnsiColor.BrightBlack, AnsiColor.BrightRed, AnsiColor.BrightGreen, AnsiColor.BrightYellow, AnsiColor.BrightBlue, AnsiColor.BrightMagenta, AnsiColor.BrightCyan, AnsiColor.BrightWhite)
        for (expected in COLORS) {
            val nibble = to_nibble(expected)
            val actual = from_nibble(nibble)
            check(expected == actual)
        }
    }
}
