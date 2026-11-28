# anstyle-wincon-kotlin

Kotlin Multiplatform port of Rust [`anstyle-wincon`](https://crates.io/crates/anstyle-wincon) (`3.0.2`) for styling legacy Windows consoles and ANSI streams (`mingwX64`, `jvm`, and `js`, following [`BUILD_TARGETS.md`](BUILD_TARGETS.md) Profile 3).

## Installation

```kotlin
dependencies {
    implementation("io.github.kotlinmania:anstyle-wincon-kotlin:0.1.0")
}
```

## Kotlin Usage

```kotlin
import ai.solace.tui.anstyle.AnsiColor
import io.github.kotlinmania.anstylewincon.BufferWinconStream

val stream = BufferWinconStream()
val result = stream.writeColored(fg = AnsiColor.Red, bg = AnsiColor.Blue, data = "hello".encodeToByteArray())
check(result.isOk())
```

## License

Dual-licensed under [MIT](https://opensource.org/licenses/MIT) or [Apache-2.0](https://www.apache.org/licenses/LICENSE-2.0), matching upstream `anstyle-wincon`.
