package nl.ramsolutions.sw.magik.jacoco.conversion;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Deque;
import java.util.List;
import java.util.stream.IntStream;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.BasicInterpreter;
import org.objectweb.asm.tree.analysis.BasicValue;

/**
 * Which instructions, by index, can follow each other in a method, including when raising.
 *
 * <p>If this cannot be determined, the method is regarded as able to start at any instruction.
 */
final class ControlFlow {

  private final InsnList instructions;
  private final List<List<Integer>> successors = new ArrayList<>();
  private final Deque<Integer> starts = new ArrayDeque<>(List.of(0));

  /**
   * Constructor.
   *
   * @param methodNode Method to get the control flow of.
   */
  ControlFlow(final MethodNode methodNode) {
    this.instructions = methodNode.instructions;
    this.instructions.forEach(node -> this.successors.add(new ArrayList<>()));
    try {
      new FlowAnalyzer().analyze("java/lang/Object", methodNode);
    } catch (final AnalyzerException exception) {
      IntStream.range(0, this.instructions.size()).forEach(this.starts::add);
    }
  }

  /** Labels, frames and line numbers are in the list of instructions as well, but are not run. */
  static boolean isInstruction(final AbstractInsnNode node) {
    return node.getOpcode() != -1;
  }

  /**
   * Get the instructions which can be reached from the start of the method.
   *
   * @param blocked Instructions which are not to be run. Labels and the like are ignored.
   * @return Reachable instructions.
   */
  BitSet getReachableWithout(final BitSet blocked) {
    final BitSet reachable = new BitSet();
    final Deque<Integer> queue = new ArrayDeque<>(this.starts);
    while (!queue.isEmpty()) {
      final int index = queue.remove();
      if (!reachable.get(index) && !(blocked.get(index) && this.isInstruction(index))) {
        reachable.set(index);
        queue.addAll(this.successors.get(index));
      }
    }
    return reachable;
  }

  private boolean isInstruction(final int index) {
    return ControlFlow.isInstruction(this.instructions.get(index));
  }

  private final class FlowAnalyzer extends Analyzer<BasicValue> {

    FlowAnalyzer() {
      super(new BasicInterpreter());
    }

    @Override
    protected void newControlFlowEdge(final int index, final int successorIndex) {
      ControlFlow.this.successors.get(index).add(successorIndex);
    }

    @Override
    protected boolean newControlFlowExceptionEdge(final int index, final int successorIndex) {
      if (ControlFlow.this.isInstruction(index)) {
        ControlFlow.this.successors.get(index).add(successorIndex);
      }
      return true;
    }
  }
}
