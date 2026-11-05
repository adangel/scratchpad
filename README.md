# Reproducer for pmd/pmd#6869

`AssertionError: Closed listener but not all files have been processed`
in `DeterministicOutputListenerWrapper.close()`.

## Root cause shown by this reproducer
1. One file's analysis throws a `java.lang.Error` (here a simulated `StackOverflowError`).
   Without `-Dpmd.error_recovery`, `PmdRunnable` rethrows it.
2. `MultiThreadProcessor.close()` logs "Unknown error occurred while executing a PmdRunnable",
   rethrows the Error and calls `executor.shutdownNow()` without waiting for the running files.
3. `IOUtil.closeAll` only catches `Exception`, so the Error goes on to the `finally` in
   `PmdAnalysis.performAnalysisImpl`, which calls `listener.close()`.
4. A file that is still running (`B_Slow`) hasn't delivered its report, while later files (`C_*`)
   are buffered → `AssertionError`, which **replaces the original Error**.

## Input files (sorted by FileId, so the indexes are fixed)
| file          | idx | behaviour (`ThrowErrorRule`)                                        |
|---------------|-----|---------------------------------------------------------------------|
| `A_Boom.java` | 0   | busy-waits 500 ms (`-Drepro.boomMillis`), then throws an Error      |
| `B_Slow.java` | 1   | busy-waits 3 s (`-Drepro.slowMillis`), ignores interrupts           |
| `C_Ok*.java`  | 2+  | one violation; finishes quickly, so it gets buffered behind B_Slow  |

## Run
`Main` takes two optional arguments: `[threads] [extraFiles]`.
- `threads` defaults to 3. `0` uses the single-threaded processor.
- `extraFiles` defaults to 0. If set, that many extra `C_*.java` files are generated into
  `target/generated-input`.

```
# 3 threads, 5 files -> AssertionError
mvn -q compile exec:java -Dexec.mainClass=repro.Main

# 4 threads, 2002 files -> AssertionError
mvn -q compile exec:java -Dexec.mainClass=repro.Main -Dexec.args="4 2000"

# single thread -> original StackOverflowError is reported
mvn -q compile exec:java -Dexec.mainClass=repro.Main -Dexec.args="0"

# error recovery mode -> no error, analysis finishes
mvn -q compile exec:java -Dexec.mainClass=repro.Main -Dpmd.error_recovery
```

## Where to look in a debugger
- `MultiThreadProcessor.close()`: `throw (Error) e.getCause()` (the original Error is rethrown)
- `DeterministicOutputListenerWrapper`, `doClose` else-branch: the `C_*` reports are buffered
- `DeterministicOutputListenerWrapper.close()`: `throw new AssertionError` (the original Error is replaced)
