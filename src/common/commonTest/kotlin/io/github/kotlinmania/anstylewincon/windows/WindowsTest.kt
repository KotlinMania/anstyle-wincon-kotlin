// port-lint: tests src/windows.rs
package io.github.kotlinmania.anstylewincon.windows

import ai.solace.tui.anstyle.AnsiColor
import io.github.kotlinmania.anstylewincon.AsHandle
import io.github.kotlinmania.anstylewincon.ConsoleStreamHandle
import io.github.kotlinmania.anstylewincon.WinconIoError
import io.github.kotlinmania.anstylewincon.WinconIoErrorKind
import io.github.kotlinmania.anstylewincon.WriteStream
import io.github.kotlinmania.rustlang.core.result.Result
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private val COLORS: List<AnsiColor> =
    listOf(
        AnsiColor.Black,
        AnsiColor.Red,
        AnsiColor.Green,
        AnsiColor.Yellow,
        AnsiColor.Blue,
        AnsiColor.Magenta,
        AnsiColor.Cyan,
        AnsiColor.White,
        AnsiColor.BrightBlack,
        AnsiColor.BrightRed,
        AnsiColor.BrightGreen,
        AnsiColor.BrightYellow,
        AnsiColor.BrightBlue,
        AnsiColor.BrightMagenta,
        AnsiColor.BrightCyan,
        AnsiColor.BrightWhite,
    )

public class WindowsTest {
    @Test
    public fun toFromNibble() {
        for (expected in COLORS) {
            val nibble = toNibble(expected)
            val actual = fromNibble(nibble)
            assertEquals(expected, actual, "Intermediate: $nibble")
        }
        for (expectedFg in COLORS) {
            for (expectedBg in COLORS) {
                val packed = packConsoleColors(expectedFg, expectedBg)
                val unpacked = unpackConsoleColors(packed)
                assertEquals(Pair(expectedFg, expectedBg), unpacked)
            }
        }
    }

    @Test
    public fun detachedHandleAndWriteColoredErrorPropagation() {
        val zeroHandle = ConsoleStreamHandle(0L)
        val getZero = getColors(zeroHandle)
        assertTrue(getZero.isErr())
        assertEquals(WinconIoErrorKind.BrokenPipe, getZero.errValue().kind)
        assertEquals("console is detached", getZero.errValue().message)

        val setZero = setColors(zeroHandle, fg = AnsiColor.White, bg = AnsiColor.Black)
        assertTrue(setZero.isErr())
        assertEquals(WinconIoErrorKind.BrokenPipe, setZero.errValue().kind)

        var flushes = 0
        val writtenChunks = mutableListOf<String>()
        val recordingStream =
            object : AsHandle, WriteStream {
                override fun asRawHandle(): Long = 0L

                override fun write(buf: ByteArray): Result<Int, WinconIoError> {
                    writtenChunks.add(buf.decodeToString())
                    return Result.Ok(buf.size)
                }

                override fun flush(): Result<Unit, WinconIoError> {
                    flushes += 1
                    return Result.Ok(Unit)
                }
            }

        val initialOk: StdioColorResult = Result.Ok(Pair(AnsiColor.White, AnsiColor.Black))
        val plainRes =
            writeColored(
                stream = recordingStream,
                fg = null,
                bg = null,
                data = "plain".encodeToByteArray(),
                initial = initialOk,
            )
        assertTrue(plainRes.isOk())
        assertEquals(5, plainRes.unwrap())
        assertEquals(0, flushes)
        assertEquals(listOf("plain"), writtenChunks)

        val detachedColorRes =
            writeColored(
                stream = recordingStream,
                fg = AnsiColor.Green,
                bg = null,
                data = "colored".encodeToByteArray(),
                initial = initialOk,
            )
        assertTrue(detachedColorRes.isErr())
        assertEquals(1, flushes)
        assertEquals(WinconIoErrorKind.BrokenPipe, detachedColorRes.errValue().kind)

        val initialErr: StdioColorResult = Result.Err(WinconIoError.fromRawOsError(6))
        val propagatedErr =
            writeColored(
                stream = recordingStream,
                fg = null,
                bg = null,
                data = "skip".encodeToByteArray(),
                initial = initialErr,
            )
        assertTrue(propagatedErr.isErr())
        assertEquals(WinconIoErrorKind.RawOs, propagatedErr.errValue().kind)
        assertEquals(6, propagatedErr.errValue().rawOsError)
    }

    @Test
    public fun initialColorOnceLockAndRustErrorTraitsBehaveConsistently() {
        val firstStdout = stdoutInitialColors()
        val secondStdout = stdoutInitialColors()
        assertEquals(firstStdout, secondStdout)

        val firstStderr = stderrInitialColors()
        val secondStderr = stderrInitialColors()
        assertEquals(firstStderr, secondStderr)

        val originalErr = WinconIoError.brokenPipe()
        val clonedErr = originalErr.clone()
        assertEquals(originalErr, clonedErr)
        assertEquals(null, originalErr.source())
    }
}
