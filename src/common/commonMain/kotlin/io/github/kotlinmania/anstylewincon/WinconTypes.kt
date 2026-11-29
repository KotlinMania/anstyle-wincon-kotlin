package io.github.kotlinmania.anstylewincon

import io.github.kotlinmania.io.Sink
import io.github.kotlinmania.rustlang.core.clone.Clone
import io.github.kotlinmania.rustlang.core.error.Error
import io.github.kotlinmania.rustlang.core.result.Result

/**
 * Classifies an I/O failure returned by terminal color or stream operations.
 */
public enum class WinconIoErrorKind {
    BrokenPipe,
    RawOs,
    WriteFailed,
}

/**
 * Error returned by console color or styled write operations.
 */
public data class WinconIoError(
    public val kind: WinconIoErrorKind,
    public val rawOsError: Int? = null,
    public val message: String,
) : Clone<WinconIoError>,
    Error {
    override fun clone(): WinconIoError = copy()

    public companion object {
        /**
         * Creates an error matching upstream `IoError.BrokenPipe` (`"console is detached"`).
         */
        public fun brokenPipe(): WinconIoError =
            WinconIoError(
                kind = WinconIoErrorKind.BrokenPipe,
                rawOsError = null,
                message = "console is detached",
            )

        /**
         * Creates an error from an OS error code.
         */
        public fun fromRawOsError(code: Int): WinconIoError =
            WinconIoError(
                kind = WinconIoErrorKind.RawOs,
                rawOsError = code,
                message = "os error $code",
            )

        /**
         * Creates an error describing a stream write failure.
         */
        public fun writeFailed(message: String): WinconIoError =
            WinconIoError(
                kind = WinconIoErrorKind.WriteFailed,
                rawOsError = null,
                message = message,
            )
    }
}

/**
 * Borrows a raw Windows console handle (`HANDLE`).
 */
public interface AsHandle {
    /**
     * Extracts the raw Windows console handle value.
     */
    public fun asRawHandle(): Long
}

/**
 * Opaque Windows console stream handle wrapper implementing [AsHandle].
 */
public data class ConsoleStreamHandle(
    public val rawHandle: Long,
) : AsHandle {
    override fun asRawHandle(): Long = rawHandle
}

/**
 * Byte output stream supporting fallible byte writes and flushes.
 */
public interface WriteStream {
    /**
     * Writes [buf] to this output stream and returns the number of bytes written.
     */
    public fun write(buf: ByteArray): Result<Int, WinconIoError>

    /**
     * Flushes any buffered output to the underlying sink or console handle.
     */
    public fun flush(): Result<Unit, WinconIoError>
}

/**
 * Adapts a [Sink] into a [WriteStream].
 */
public class SinkWriteStream(
    public val sink: Sink,
) : WriteStream {
    override fun write(buf: ByteArray): Result<Int, WinconIoError> {
        sink.write(buf, 0, buf.size)
        return Result.Ok(buf.size)
    }

    override fun flush(): Result<Unit, WinconIoError> {
        sink.flush()
        return Result.Ok(Unit)
    }
}
