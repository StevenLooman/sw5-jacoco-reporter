package nl.ramsolutions.sw.magik.jacoco.conversion;

import edu.umd.cs.findbugs.annotations.Nullable;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.io.IOException;
import org.jacoco.core.analysis.Analyzer;
import org.jacoco.core.analysis.ICoverageVisitor;
import org.jacoco.core.data.ExecutionData;
import org.jacoco.core.data.ExecutionDataStore;
import org.jacoco.core.internal.analysis.ClassAnalyzer;
import org.jacoco.core.internal.analysis.ClassCoverageImpl;
import org.jacoco.core.internal.analysis.StringPool;
import org.jacoco.core.internal.data.CRC64;
import org.jacoco.core.internal.flow.ClassProbesAdapter;
import org.jacoco.core.internal.flow.IFrame;
import org.jacoco.core.internal.flow.MethodProbesVisitor;
import org.jacoco.core.internal.instr.InstrSupport;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.MethodNode;

/**
 * {@link Analyzer} which replaces line number 0, see {@link LineZeroCorrector}.
 *
 * <p>The Magik compiler emits line number 0 for some instructions, such as the jump of {@code _if x
 * _is _unset}. Line 0 does not exist, and SonarQube rejects a report containing it.
 */
public class MagikAnalyzer extends Analyzer {

  private final ExecutionDataStore executionData;
  private final ICoverageVisitor coverageVisitor;
  private final StringPool stringPool = new StringPool();

  /**
   * Constructor.
   *
   * @param executionData Execution data.
   * @param coverageVisitor Visitor to pass the coverage of each analyzed class to.
   */
  @SuppressFBWarnings(
      value = "EI_EXPOSE_REP2",
      justification = "The execution data is shared on purpose, like in Analyzer.")
  public MagikAnalyzer(
      final ExecutionDataStore executionData, final ICoverageVisitor coverageVisitor) {
    super(executionData, coverageVisitor);
    this.executionData = executionData;
    this.coverageVisitor = coverageVisitor;
  }

  @Override
  public void analyzeClass(final byte[] buffer, final String location) throws IOException {
    try {
      this.analyzeClass(buffer);
    } catch (final RuntimeException exception) {
      throw new IOException("Error while analyzing " + location, exception);
    }
  }

  // Same as the private analyzeClass() and createAnalyzingVisitor() of Analyzer, but with a
  // ClassAnalyzer which corrects the line numbers.
  private void analyzeClass(final byte[] buffer) {
    final ClassReader reader = InstrSupport.classReaderFor(buffer);
    final String className = reader.getClassName();
    if ((reader.getAccess() & Opcodes.ACC_MODULE) != 0 || className.endsWith("/package-info")) {
      return;
    }

    final long classId = CRC64.classId(buffer);
    final ExecutionData data = this.executionData.get(classId);
    final ClassCoverageImpl coverage =
        new ClassCoverageImpl(className, classId, this.isNoMatch(data, className));
    final boolean[] probes = data != null ? data.getProbes() : null;
    final ClassAnalyzer classAnalyzer =
        new LineZeroClassAnalyzer(coverage, probes, this.stringPool);
    reader.accept(new ClassProbesAdapter(classAnalyzer, false), 0);
    this.coverageVisitor.visitCoverage(coverage);
  }

  private boolean isNoMatch(@Nullable final ExecutionData data, final String className) {
    return data == null && this.executionData.contains(className);
  }

  /** {@link ClassAnalyzer} which corrects the line numbers of each method before analyzing it. */
  private static final class LineZeroClassAnalyzer extends ClassAnalyzer {

    LineZeroClassAnalyzer(
        final ClassCoverageImpl coverage,
        @Nullable final boolean[] probes,
        final StringPool stringPool) {
      super(coverage, probes, stringPool);
    }

    @Override
    public MethodProbesVisitor visitMethod(
        final int access,
        final String name,
        final String descriptor,
        @Nullable final String signature,
        @Nullable final String[] exceptions) {
      return new LineZeroMethodVisitor(
          super.visitMethod(access, name, descriptor, signature, exceptions));
    }
  }

  /**
   * Corrects the line numbers of a method, and passes everything else on.
   *
   * <p>JaCoCo has placed its probes when calling {@link #accept}. Correcting the line numbers any
   * earlier can move the probes, after which these don't match the recorded probes.
   */
  private static final class LineZeroMethodVisitor extends MethodProbesVisitor {

    private final MethodProbesVisitor next;

    LineZeroMethodVisitor(final MethodProbesVisitor next) {
      super(next);
      this.next = next;
    }

    @Override
    public void accept(final MethodNode methodNode, final MethodVisitor methodVisitor) {
      LineZeroCorrector.correct(methodNode);
      this.next.accept(methodNode, methodVisitor);
    }

    @Override
    public void visitProbe(final int probeId) {
      this.next.visitProbe(probeId);
    }

    @Override
    public void visitJumpInsnWithProbe(
        final int opcode, final Label label, final int probeId, final IFrame frame) {
      this.next.visitJumpInsnWithProbe(opcode, label, probeId, frame);
    }

    @Override
    public void visitInsnWithProbe(final int opcode, final int probeId) {
      this.next.visitInsnWithProbe(opcode, probeId);
    }

    @Override
    public void visitTableSwitchInsnWithProbes(
        final int min,
        final int max,
        final Label defaultLabel,
        final Label[] labels,
        final IFrame frame) {
      this.next.visitTableSwitchInsnWithProbes(min, max, defaultLabel, labels, frame);
    }

    @Override
    public void visitLookupSwitchInsnWithProbes(
        final Label defaultLabel, final int[] keys, final Label[] labels, final IFrame frame) {
      this.next.visitLookupSwitchInsnWithProbes(defaultLabel, keys, labels, frame);
    }
  }
}
