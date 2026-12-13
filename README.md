# Test to verify whether ct.sym is actually used

## Infos
* Discussion https://github.com/apache/maven-pmd-plugin/pull/771
* Issue https://github.com/apache/maven-pmd-plugin/issues/757

* https://openjdk.org/jeps/247
* https://www.morling.dev/blog/the-anatomy-of-ct-sym-how-javac-ensures-backwards-compatibility/
* https://javaalmanac.io/jdk/25/apidiff/17/
  * https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/ExecutorService.html - implements AutoClosable
  * https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/concurrent/ExecutorService.html

## Tests

Run maven without toolchain:

```shell
mvn --global-toolchains empty-toolchains.xml --toolchains empty-toolchains.xml verify
```

Versions:
```
-Dpmd.version=7.17.0
-Dpmd.version=7.31.0-SNAPSHOT
-Dmaven.pmd.plugin.version=3.29.0-SNAPSHOT
```

PMD Branch is from https://github.com/adangel/pmd/pull/new/java/auxclasspath-improvements

**Test Matrix:**

|Java Version|m-pmd-p version|PMD version|auxClasspath warning|violations|
|------------|---------------|-----------|--------------------|----------|
|17          |3.28.0         |7.17.0         |no            |🟢 0|
|25          |3.28.0         |7.17.0         |no            |🔴 1|
|17          |3.28.0         |7.30.0         |yes (pmd)     |🟢 0|
|25          |3.28.0         |7.30.0         |yes (pmd)     |🔴 1|
|17          |3.28.0         |7.31.0-SNAPSHOT|yes (pmd)     |🟢 0|
|25          |3.28.0         |7.31.0-SNAPSHOT|yes (pmd)     |🔴 1|
|17          |3.29.0-SNAPSHOT|7.30.0         |yes (m-pmd-p) |🟢 0|
|25          |3.29.0-SNAPSHOT|7.30.0         |yes (m-pmd-p) |🔴 1|
|17          |3.29.0-SNAPSHOT|7.31.0-SNAPSHOT|yes (m-pmd-p) |🟢 0|
|25          |3.29.0-SNAPSHOT|7.31.0-SNAPSHOT|yes (m-pmd-p) |🟢 0|
|17 (toolch) |3.29.0-SNAPSHOT|7.30.0         |no            |🟢 0|
|25 (toolch) |3.29.0-SNAPSHOT|7.30.0         |no            |🟢 0|
|17 (toolch) |3.29.0-SNAPSHOT|7.31.0-SNAPSHOT|no            |🟢 0|
|25 (toolch) |3.29.0-SNAPSHOT|7.31.0-SNAPSHOT|no            |🟢 0|

