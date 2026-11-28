package io.github.kotlinmania.anstylewincon

import ai.solace.tui.anstyle.AnsiColor
import io.github.kotlinmania.anstylewincon.windows.getColors
import io.github.kotlinmania.anstylewincon.windows.setColors
import io.github.kotlinmania.anstylewincon.windows.stderrInitialColors
import io.github.kotlinmania.anstylewincon.windows.stdoutInitialColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

public class WindowsConsoleTest {
    @Test
    public fun detachedAndInvalidHandlesReportExpectedErrors() {
        val nullHandle = ConsoleStreamHandle(0L)
        val getZero = getColors(nullHandle)
        assertTrue(getZero.isErr())
        assertEquals(WinconIoErrorKind.BrokenPipe, getZero.errValue().kind)

        val setZero = setColors(nullHandle, fg = AnsiColor.White, bg = AnsiColor.Black)
        assertTrue(setZero.isErr())
        assertEquals(WinconIoErrorKind.BrokenPipe, setZero.errValue().kind)

        val invalidHandle = ConsoleStreamHandle(-1L)
        val getInvalid = getColors(invalidHandle)
        assertTrue(getInvalid.isErr())
        assertEquals(WinconIoErrorKind.RawOs, getInvalid.errValue().kind)
        assertNotNull(getInvalid.errValue().rawOsError)
    }

    @Test
    public fun standardConsoleInitialQueriesExecuteCleanly() {
        val stdoutQuery = stdoutInitialColors()
        if (stdoutQuery.isOk()) {
            assertNotNull(stdoutQuery.okValue())
        } else {
            assertNotNull(stdoutQuery.errValue())
        }

        val stderrQuery = stderrInitialColors()
        if (stderrQuery.isOk()) {
            assertNotNull(stderrQuery.okValue())
        } else {
            assertNotNull(stderrQuery.errValue())
        }
    }
}
