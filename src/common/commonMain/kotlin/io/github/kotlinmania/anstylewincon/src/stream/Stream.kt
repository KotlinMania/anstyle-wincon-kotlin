// port-lint: source src/stream.rs
package io.github.kotlinmania.anstylewincon.src.stream

/**
 * Extend `std.io.Write` with wincon styling
 */
public interface WinconStream {
    /**
     * Write colored text to the stream
     */
    public fun write_colored(fg: AnsiColor?, bg: AnsiColor?, data: List<UByte>): Result<ULong>
}

public fun Write<*>.write_colored(fg: AnsiColor?, bg: AnsiColor?, data: List<UByte>): Result<ULong> = write_colored(this, fg, bg, data)

public fun File.write_colored(fg: AnsiColor?, bg: AnsiColor?, data: List<UByte>): Result<ULong> = write_colored(this, fg, bg, data)

public fun List<UByte>.write_colored(fg: AnsiColor?, bg: AnsiColor?, data: List<UByte>): Result<ULong> = write_colored(this, fg, bg, data)

public fun MutableList<UByte>.write_colored(fg: AnsiColor?, bg: AnsiColor?, data: List<UByte>): Result<ULong> = this.write_colored(fg, bg, data)

public fun Stdout.write_colored(fg: AnsiColor?, bg: AnsiColor?, data: List<UByte>): Result<ULong> {
    // Ensure exclusive access
    return this.lock().write_colored(fg, bg, data)
}

public fun Stderr.write_colored(fg: AnsiColor?, bg: AnsiColor?, data: List<UByte>): Result<ULong> {
    // Ensure exclusive access
    return this.lock().write_colored(fg, bg, data)
}

public fun StdoutLock.write_colored(fg: AnsiColor?, bg: AnsiColor?, data: List<UByte>): Result<ULong> = this.write_colored(fg, bg, data)

public fun StderrLock.write_colored(fg: AnsiColor?, bg: AnsiColor?, data: List<UByte>): Result<ULong> = this.write_colored(fg, bg, data)
