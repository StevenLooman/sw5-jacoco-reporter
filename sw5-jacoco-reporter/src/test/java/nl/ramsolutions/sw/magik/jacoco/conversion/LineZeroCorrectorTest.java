package nl.ramsolutions.sw.magik.jacoco.conversion;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import org.jacoco.core.analysis.ISourceNode;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Label;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.LineNumberNode;
import org.objectweb.asm.tree.MethodNode;

/** Tests for {@link LineZeroCorrector}. */
class LineZeroCorrectorTest {

  @Test
  void testLineZeroInInvalidMethodIsOnNoLine() {
    // The method does not return, so its control flow cannot be determined.
    final MethodNode methodNode = new MethodNode(Opcodes.ACC_STATIC, "invalid", "()V", null, null);
    methodNode.visitLineNumber(5, new Label());
    methodNode.visitInsn(Opcodes.NOP);
    methodNode.visitLineNumber(0, new Label());
    methodNode.visitInsn(Opcodes.NOP);

    LineZeroCorrector.correct(methodNode);

    assertThat(
            Arrays.stream(methodNode.instructions.toArray())
                .filter(node -> node.getOpcode() == Opcodes.NOP)
                .map(node -> ((LineNumberNode) node.getPrevious()).line))
        .containsExactly(5, ISourceNode.UNKNOWN_LINE);
  }
}
