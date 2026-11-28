// port-lint: tests src/ansi.rs
package io.github.kotlinmania.anstylewincon

import ai.solace.tui.anstyle.AnsiColor
import io.github.kotlinmania.anstylewincon.ansi.writeColored
import io.github.kotlinmania.io.Buffer
import io.github.kotlinmania.io.readString
import io.github.kotlinmania.rustlang.core.result.Result
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

public class AnstyleWinconTest {
    @Test
    public fun ansiWriteColoredPlainAndStyled() {
        val payload = "hello wincon".encodeToByteArray()

        val plainStream = BufferWinconStream()
        val plainOutcome = plainStream.writeColored(fg = null, bg = null, data = payload)
        assertTrue(plainOutcome.isOk())
        assertEquals(payload.size, plainOutcome.unwrap())
        assertEquals("hello wincon", plainStream.readUtf8())

        val fgStream = BufferWinconStream()
        val fgOutcome = fgStream.writeColored(fg = AnsiColor.Red, bg = null, data = payload)
        assertTrue(fgOutcome.isOk())
        assertEquals(payload.size, fgOutcome.unwrap())
        assertEquals("\u001B[31mhello wincon\u001B[0m", fgStream.readUtf8())

        val bgStream = BufferWinconStream()
        val bgOutcome = bgStream.writeColored(fg = null, bg = AnsiColor.Blue, data = payload)
        assertTrue(bgOutcome.isOk())
        assertEquals(payload.size, bgOutcome.unwrap())
        assertEquals("\u001B[44mhello wincon\u001B[0m", bgStream.readUtf8())

        val bothBuffer = Buffer()
        val bothOutcome = writeColored(bothBuffer, fg = AnsiColor.BrightGreen, bg = AnsiColor.Black, data = payload)
        assertTrue(bothOutcome.isOk())
        assertEquals(payload.size, bothOutcome.unwrap())
        assertEquals("\u001B[92m\u001B[40mhello wincon\u001B[0m", BufferWinconStream(bothBuffer).readUtf8())
    }

    @Test
    public fun sinkAndUByteListWinconStreamsWriteExpectedSequences() {
        val payload = "stream".encodeToByteArray()

        val sinkBuffer = Buffer()
        val sinkStream = SinkWinconStream(sinkBuffer)
        val sinkRes = sinkStream.writeColored(fg = AnsiColor.Cyan, bg = AnsiColor.Magenta, data = payload)
        assertTrue(sinkRes.isOk())
        assertEquals(payload.size, sinkRes.unwrap())
        assertEquals("\u001B[36m\u001B[45mstream\u001B[0m", sinkBuffer.readString())

        val ubytes = mutableListOf<UByte>()
        val ubyteRes = ubytes.writeColored(fg = AnsiColor.Yellow, bg = null, data = payload)
        assertTrue(ubyteRes.isOk())
        assertEquals(payload.size, ubyteRes.unwrap())
        val decoded = ByteArray(ubytes.size) { idx -> ubytes[idx].toByte() }.decodeToString()
        assertEquals("\u001B[33mstream\u001B[0m", decoded)
    }

    @Test
    public fun writeStreamPropagatesUnderlyingWriteFailure() {
        val failingStream =
            object : WriteStream {
                override fun write(buf: ByteArray): Result<Int, WinconIoError> =
                    Result.Err(WinconIoError.writeFailed("disk full"))

                override fun flush(): Result<Unit, WinconIoError> = Result.Ok(Unit)
            }
        val wrapper = WriteStreamWinconStream(failingStream)
        val res = wrapper.writeColored(fg = AnsiColor.Red, bg = null, data = "abc".encodeToByteArray())
        assertTrue(res.isErr())
        assertFalse(res.isOk())
        assertEquals(WinconIoErrorKind.WriteFailed, res.errValue().kind)
        assertEquals("disk full", res.errValue().message)
    }
}
