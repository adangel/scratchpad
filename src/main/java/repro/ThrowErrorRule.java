package repro;

import net.sourceforge.pmd.lang.java.ast.ASTCompilationUnit;
import net.sourceforge.pmd.lang.java.rule.AbstractJavaRule;

/**
 * Simulates the situation of #6869:
 * <ul>
 *   <li>A_*.java: analysis dies with a java.lang.Error (like a StackOverflowError
 *       on a deeply nested source file would), after a short delay so that
 *       other threads can already finish some C_* files.</li>
 *   <li>B_*.java: a slow file that is still running when the Error surfaces.
 *       Uses busy-waiting, so the interrupt from executor.shutdownNow() is ignored,
 *       just like for a real long-running analysis.</li>
 *   <li>everything else: one violation, so the renderer has something to print.</li>
 * </ul>
 */
public class ThrowErrorRule extends AbstractJavaRule {

    private static final long BOOM_DELAY_MILLIS = Long.getLong("repro.boomMillis", 500);
    private static final long SLOW_MILLIS = Long.getLong("repro.slowMillis", 3000);

    @Override
    public Object visit(ASTCompilationUnit node, Object data) {
        String fileName = node.getTextDocument().getFileId().getFileName();
        if (fileName.startsWith("A_")) {
            spin(BOOM_DELAY_MILLIS);
            throw new StackOverflowError("simulated deep recursion in " + fileName);
        }
        if (fileName.startsWith("B_")) {
            spin(SLOW_MILLIS);
        }
        asCtx(data).addViolation(node);
        return data;
    }

    private static void spin(long millis) {
        long end = System.nanoTime() + millis * 1_000_000L;
        while (System.nanoTime() < end) {
            Thread.onSpinWait();
        }
    }
}
