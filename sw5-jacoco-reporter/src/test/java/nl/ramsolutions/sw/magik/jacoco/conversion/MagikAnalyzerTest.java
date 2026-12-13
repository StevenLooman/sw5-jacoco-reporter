package nl.ramsolutions.sw.magik.jacoco.conversion;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import org.jacoco.core.analysis.CoverageBuilder;
import org.jacoco.core.analysis.IClassCoverage;
import org.jacoco.core.analysis.ICounter;
import org.jacoco.core.analysis.IMethodCoverage;
import org.jacoco.core.data.ExecutionDataStore;
import org.jacoco.core.data.SessionInfoStore;
import org.jacoco.core.instr.Instrumenter;
import org.jacoco.core.internal.analysis.CounterImpl;
import org.jacoco.core.runtime.LoggerRuntime;
import org.jacoco.core.runtime.RuntimeData;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * Tests for {@link MagikAnalyzer}.
 *
 * <p>Coverage is recorded by running a generated class, which has line 0 where the Magik compiler
 * emits it.
 */
class MagikAnalyzerTest {

  private static final String CLASS_NAME = "GeneratedSource";
  private static final String METHOD_DESC = "(Ljava/lang/Object;)Ljava/lang/Object;";

  private static void visitLine(final MethodVisitor visitor, final int line) {
    final Label label = new Label();
    visitor.visitLabel(label);
    visitor.visitLineNumber(line, label);
  }

  private static void visitToString(final MethodVisitor visitor) {
    visitor.visitMethodInsn(
        Opcodes.INVOKESTATIC,
        "java/lang/String",
        "valueOf",
        "(Ljava/lang/Object;)Ljava/lang/String;",
        false);
  }

  private static byte[] createClass() {
    final ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
    // Java 5, which does not need stack map frames.
    writer.visit(Opcodes.V1_5, Opcodes.ACC_PUBLIC, CLASS_NAME, null, "java/lang/Object", null);
    writer.visitSource("source.magik", null);

    // `_if value _is _unset`: the value is loaded on line 5, the jump itself is on line 0.
    final int access = Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC;
    final MethodVisitor branch = writer.visitMethod(access, "branch", METHOD_DESC, null, null);
    final Label notUnset = new Label();
    branch.visitCode();
    visitLine(branch, 5);
    branch.visitVarInsn(Opcodes.ALOAD, 0);
    visitLine(branch, 0);
    branch.visitJumpInsn(Opcodes.IFNONNULL, notUnset);
    visitLine(branch, 7);
    branch.visitLdcInsn("unset");
    branch.visitInsn(Opcodes.ARETURN);
    branch.visitLabel(notUnset);
    branch.visitLineNumber(9, notUnset);
    branch.visitLdcInsn("set");
    branch.visitInsn(Opcodes.ARETURN);
    branch.visitMaxs(0, 0);
    branch.visitEnd();

    // Starts on line 0, and has calls on line 0 and on regular lines.
    final MethodVisitor calls = writer.visitMethod(access, "calls", METHOD_DESC, null, null);
    calls.visitCode();
    visitLine(calls, 0);
    calls.visitVarInsn(Opcodes.ALOAD, 0);
    visitLine(calls, 12);
    visitToString(calls);
    visitLine(calls, 0);
    visitToString(calls);
    visitLine(calls, 13);
    visitToString(calls);
    calls.visitInsn(Opcodes.ARETURN);
    calls.visitMaxs(0, 0);
    calls.visitEnd();

    // A loop, where the code after the jump back to the start is on line 0 as well.
    final MethodVisitor loop = writer.visitMethod(access, "loop", METHOD_DESC, null, null);
    final Label start = new Label();
    final Label end = new Label();
    loop.visitCode();
    loop.visitLabel(start);
    loop.visitLineNumber(20, start);
    loop.visitVarInsn(Opcodes.ALOAD, 0);
    loop.visitInsn(Opcodes.POP);
    visitLine(loop, 21);
    loop.visitVarInsn(Opcodes.ALOAD, 0);
    loop.visitJumpInsn(Opcodes.IFNONNULL, end);
    visitLine(loop, 0);
    loop.visitJumpInsn(Opcodes.GOTO, start);
    loop.visitLabel(end);
    loop.visitLineNumber(0, end);
    loop.visitVarInsn(Opcodes.ALOAD, 0);
    visitToString(loop);
    loop.visitInsn(Opcodes.ARETURN);
    loop.visitMaxs(0, 0);
    loop.visitEnd();

    MagikAnalyzerTest.createIfElse(writer, access);
    MagikAnalyzerTest.createHandler(writer, access);

    writer.visitEnd();
    return writer.toByteArray();
  }

  /** An `_if` with an `_else`, where the code after the `_endif` is on line 0. */
  private static void createIfElse(final ClassWriter writer, final int access) {
    final MethodVisitor ifElse = writer.visitMethod(access, "ifElse", METHOD_DESC, null, null);
    final Label otherwise = new Label();
    final Label end = new Label();
    ifElse.visitCode();
    visitLine(ifElse, 30);
    ifElse.visitVarInsn(Opcodes.ALOAD, 0);
    ifElse.visitJumpInsn(Opcodes.IFNONNULL, otherwise);
    visitLine(ifElse, 31);
    ifElse.visitVarInsn(Opcodes.ALOAD, 0);
    ifElse.visitInsn(Opcodes.POP);
    ifElse.visitJumpInsn(Opcodes.GOTO, end);
    ifElse.visitLabel(otherwise);
    ifElse.visitLineNumber(32, otherwise);
    ifElse.visitVarInsn(Opcodes.ALOAD, 0);
    ifElse.visitInsn(Opcodes.POP);
    ifElse.visitLabel(end);
    ifElse.visitLineNumber(0, end);
    ifElse.visitVarInsn(Opcodes.ALOAD, 0);
    ifElse.visitInsn(Opcodes.ARETURN);
    ifElse.visitMaxs(0, 0);
    ifElse.visitEnd();
  }

  /** Line 40 raises if the argument is null, the exception handler after line 41 is on line 0. */
  private static void createHandler(final ClassWriter writer, final int access) {
    final MethodVisitor handler = writer.visitMethod(access, "handler", METHOD_DESC, null, null);
    final Label tryStart = new Label();
    final Label tryEnd = new Label();
    handler.visitCode();
    handler.visitTryCatchBlock(tryStart, tryEnd, tryEnd, "java/lang/NullPointerException");
    handler.visitLabel(tryStart);
    handler.visitLineNumber(40, tryStart);
    handler.visitVarInsn(Opcodes.ALOAD, 0);
    handler.visitMethodInsn(
        Opcodes.INVOKEVIRTUAL, "java/lang/Object", "toString", "()Ljava/lang/String;", false);
    visitLine(handler, 41);
    handler.visitInsn(Opcodes.ARETURN);
    handler.visitLabel(tryEnd);
    handler.visitLineNumber(0, tryEnd);
    handler.visitInsn(Opcodes.POP);
    handler.visitVarInsn(Opcodes.ALOAD, 0);
    handler.visitInsn(Opcodes.ARETURN);
    handler.visitMaxs(0, 0);
    handler.visitEnd();
  }

  /** Run a method of the generated class, once for each argument, and analyze its coverage. */
  private static IMethodCoverage runAndAnalyze(final String methodName, final Object... arguments)
      throws Exception {
    final byte[] original = MagikAnalyzerTest.createClass();
    final LoggerRuntime runtime = new LoggerRuntime();
    final RuntimeData runtimeData = new RuntimeData();
    final ExecutionDataStore executionData = new ExecutionDataStore();
    final byte[] instrumented = new Instrumenter(runtime).instrument(original, CLASS_NAME);
    runtime.startup(runtimeData);
    try {
      final Class<?> clazz =
          new ClassLoader(MagikAnalyzerTest.class.getClassLoader()) {
            Class<?> define() {
              return this.defineClass(CLASS_NAME, instrumented, 0, instrumented.length);
            }
          }.define();
      final Method method = clazz.getMethod(methodName, Object.class);
      for (final Object argument : arguments) {
        method.invoke(null, argument);
      }
      runtimeData.collect(executionData, new SessionInfoStore(), false);
    } finally {
      runtime.shutdown();
    }

    final CoverageBuilder coverageBuilder = new CoverageBuilder();
    new MagikAnalyzer(executionData, coverageBuilder).analyzeClass(original, CLASS_NAME);
    final IClassCoverage classCoverage = coverageBuilder.getClasses().iterator().next();
    assertThat(classCoverage.isNoMatch()).isFalse();
    return classCoverage.getMethods().stream()
        .filter(methodCoverage -> methodCoverage.getName().equals(methodName))
        .findAny()
        .orElseThrow();
  }

  @Test
  void testBranchOnLineZeroBelongsToPrecedingLine() throws Exception {
    final IMethodCoverage oneBranch = MagikAnalyzerTest.runAndAnalyze("branch", "value");
    assertThat(oneBranch.getFirstLine()).isEqualTo(5);
    assertThat(oneBranch.getLine(5).getBranchCounter()).isEqualTo(CounterImpl.getInstance(1, 1));
    assertThat(oneBranch.getLine(7).getStatus()).isEqualTo(ICounter.NOT_COVERED);
    assertThat(oneBranch.getLine(9).getStatus()).isEqualTo(ICounter.FULLY_COVERED);

    final IMethodCoverage bothBranches = MagikAnalyzerTest.runAndAnalyze("branch", "value", null);
    assertThat(bothBranches.getLine(5).getBranchCounter()).isEqualTo(CounterImpl.getInstance(0, 2));
  }

  @Test
  void testMethodStartingOnLineZero() throws Exception {
    final IMethodCoverage methodCoverage = MagikAnalyzerTest.runAndAnalyze("calls", "value");

    // There is no line before the first instruction: it is counted, but not on a line.
    assertThat(methodCoverage.getFirstLine()).isEqualTo(12);
    assertThat(methodCoverage.getLineCounter()).isEqualTo(CounterImpl.getInstance(0, 2));
    assertThat(methodCoverage.getInstructionCounter()).isEqualTo(CounterImpl.getInstance(0, 5));
    assertThat(methodCoverage.getLine(12).getInstructionCounter())
        .isEqualTo(CounterImpl.getInstance(0, 2));
  }

  @Test
  void testLineZeroAfterElseDoesNotCoverElse() throws Exception {
    final IMethodCoverage methodCoverage =
        MagikAnalyzerTest.runAndAnalyze("ifElse", new Object[] {null});

    assertThat(methodCoverage.getLine(31).getStatus()).isEqualTo(ICounter.FULLY_COVERED);
    assertThat(methodCoverage.getLine(32).getInstructionCounter())
        .isEqualTo(CounterImpl.getInstance(2, 0));
    assertThat(methodCoverage.getInstructionCounter()).isEqualTo(CounterImpl.getInstance(2, 7));
  }

  @Test
  void testHandlerOnLineZeroDoesNotCoverPrecedingLine() throws Exception {
    final IMethodCoverage methodCoverage =
        MagikAnalyzerTest.runAndAnalyze("handler", new Object[] {null});

    assertThat(methodCoverage.getLine(41).getInstructionCounter())
        .isEqualTo(CounterImpl.getInstance(1, 0));
    assertThat(methodCoverage.getInstructionCounter()).isEqualTo(CounterImpl.getInstance(3, 3));
  }

  /** The probes must be where they were when recording, otherwise the coverage is wrong. */
  @Test
  void testLoopJumpFollowedByLineZeroKeepsProbes() throws Exception {
    final IMethodCoverage methodCoverage = MagikAnalyzerTest.runAndAnalyze("loop", "value");

    // Only the jump back to the start of the loop is not run.
    assertThat(methodCoverage.getLine(20).getInstructionCounter())
        .isEqualTo(CounterImpl.getInstance(0, 2));
    assertThat(methodCoverage.getLine(21).getInstructionCounter())
        .isEqualTo(CounterImpl.getInstance(1, 5));
  }
}
