// port-lint: source src/stream.rs
package io.github.kotlinmania.anstylewincon.src.stream.platform

public fun StdoutLock.write_colored(fg: AnsiColor?, bg: AnsiColor?, data: List<UByte>): Result<ULong> = io.github.kotlinmania.anstylewincon.src.stream.write_colored(this, fg, bg, data)

public fun StderrLock.write_colored(fg: AnsiColor?, bg: AnsiColor?, data: List<UByte>): Result<ULong> = io.github.kotlinmania.anstylewincon.src.stream.write_colored(this, fg, bg, data)
