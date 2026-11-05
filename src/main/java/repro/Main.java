package repro;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import net.sourceforge.pmd.PMDConfiguration;
import net.sourceforge.pmd.PmdAnalysis;

/**
 * Reproducer for https://github.com/pmd/pmd/issues/6869
 *
 * <p>Usage: {@code Main [threads] [extraFiles]}
 * <ul>
 *   <li>threads (default 3: A_Boom, B_Slow and the C_* files each get a thread): 0 = MonoThreadProcessor, >=1 = MultiThreadProcessor</li>
 *   <li>extraFiles (default 0): if > 0, generates that many extra C_*.java files into
 *       target/generated-input, to simulate a larger code base</li>
 * </ul>
 *
 * <p>Input files are sorted by file id, so the indexes are fixed:
 * A_Boom.java (0, throws an Error), B_Slow.java (1), C_*.java (2...).
 */
public class Main {

    public static void main(String[] args) throws IOException {
        int threads = args.length > 0 ? Integer.parseInt(args[0]) : 3;
        int extraFiles = args.length > 1 ? Integer.parseInt(args[1]) : 0;

        Path input = Paths.get("input");
        if (extraFiles > 0) {
            input = generateInput(extraFiles);
        }

        PMDConfiguration config = new PMDConfiguration();
        config.setThreads(threads);
        config.addInputPath(input);
        config.addRuleSet("repro-ruleset.xml");
        // "text" is an incremental renderer, so PmdAnalysis wraps it in a
        // DeterministicOutputListenerWrapper (PmdAnalysis#createComposedRendererListener)
        config.setReportFormat("text");
        config.setIgnoreIncrementalAnalysis(true);

        try (PmdAnalysis pmd = PmdAnalysis.create(config)) {
            pmd.performAnalysis();
            System.out.println("Analysis finished without throwing.");
        } catch (Throwable t) {
            System.out.println();
            System.out.println("=== performAnalysis threw: " + t);
            t.printStackTrace(System.out);
        }
    }

    private static Path generateInput(int extraFiles) throws IOException {
        Path dir = Paths.get("target/generated-input");
        Files.createDirectories(dir);
        Files.copy(Paths.get("input/A_Boom.java"), dir.resolve("A_Boom.java"),
                   java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        Files.copy(Paths.get("input/B_Slow.java"), dir.resolve("B_Slow.java"),
                   java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        for (int i = 0; i < extraFiles; i++) {
            String name = String.format("C_Ok%05d", i);
            Files.writeString(dir.resolve(name + ".java"),
                              "public class " + name + " { void m() { int x = 1; } }\n");
        }
        return dir;
    }
}
