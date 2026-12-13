package nl.ramsolutions.sw.magik.jacoco.conversion;

import java.util.BitSet;
import java.util.stream.IntStream;
import org.jacoco.core.analysis.ISourceNode;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LineNumberNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Replaces line number 0 in a method.
 *
 * <p>An instruction on line 0 is regarded as part of the preceding line, but only if it cannot be
 * run without that line. Otherwise, it would mark a line as covered which was never run. Such an
 * instruction is not on any line.
 */
final class LineZeroCorrector {

  private final MethodNode methodNode;
  private final AbstractInsnNode[] nodes;

  /** Line number of each node, where line 0 is replaced by the preceding line. */
  private final int[] lines;

  /** Nodes which are on line 0. */
  private final BitSet lineZero = new BitSet();

  private LineZeroCorrector(final MethodNode methodNode) {
    this.methodNode = methodNode;
    this.nodes = methodNode.instructions.toArray();
    this.lines = new int[this.nodes.length];
  }

  /**
   * Replace line number 0 in the method.
   *
   * @param methodNode Method to correct.
   */
  static void correct(final MethodNode methodNode) {
    final LineZeroCorrector corrector = new LineZeroCorrector(methodNode);
    corrector.readLines();
    if (!corrector.lineZero.isEmpty()) {
      corrector.clearLinesNotRun();
      corrector.writeLines();
    }
  }

  private void readLines() {
    int compilerLine = ISourceNode.UNKNOWN_LINE;
    int line = ISourceNode.UNKNOWN_LINE;
    for (int index = 0; index < this.nodes.length; ++index) {
      if (this.nodes[index] instanceof final LineNumberNode lineNumber) {
        compilerLine = lineNumber.line;
      }
      if (compilerLine == 0) {
        this.lineZero.set(index);
      } else {
        line = compilerLine;
      }
      this.lines[index] = line;
    }
  }

  private void clearLinesNotRun() {
    final ControlFlow controlFlow = new ControlFlow(this.methodNode);
    final int[] precedingLines =
        this.lineZero.stream().map(index -> this.lines[index]).distinct().toArray();
    for (final int line : precedingLines) {
      final BitSet onLine = new BitSet();
      IntStream.range(0, this.nodes.length)
          .filter(index -> this.isOnLine(index, line))
          .forEach(onLine::set);

      final BitSet runWithoutLine = controlFlow.getReachableWithout(onLine);
      runWithoutLine.and(this.lineZero);
      runWithoutLine.stream()
          .filter(index -> this.lines[index] == line)
          .forEach(index -> this.lines[index] = ISourceNode.UNKNOWN_LINE);
    }
  }

  /** Test if the compiler itself put this node on the line. */
  private boolean isOnLine(final int index, final int line) {
    return this.lines[index] == line && !this.lineZero.get(index);
  }

  /** Give every instruction its own line number, which overrules the original line numbers. */
  private void writeLines() {
    // The labels are not used by JaCoCo, so these don't have to be in the list of instructions.
    for (int index = 0; index < this.nodes.length; ++index) {
      if (ControlFlow.isInstruction(this.nodes[index])) {
        this.methodNode.instructions.insertBefore(
            this.nodes[index], new LineNumberNode(this.lines[index], new LabelNode()));
      }
    }
  }
}
