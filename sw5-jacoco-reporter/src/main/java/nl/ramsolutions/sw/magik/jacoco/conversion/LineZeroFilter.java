package nl.ramsolutions.sw.magik.jacoco.conversion;

import org.jacoco.core.analysis.CoverageNodeImpl;
import org.jacoco.core.analysis.IClassCoverage;
import org.jacoco.core.analysis.ICounter;
import org.jacoco.core.analysis.ICoverageVisitor;
import org.jacoco.core.analysis.ILine;
import org.jacoco.core.analysis.IMethodCoverage;
import org.jacoco.core.analysis.ISourceNode;
import org.jacoco.core.internal.analysis.ClassCoverageImpl;
import org.jacoco.core.internal.analysis.LineImpl;
import org.jacoco.core.internal.analysis.MethodCoverageImpl;

/**
 * {@link ICoverageVisitor} which removes line number 0 from the analyzed classes, before passing
 * them on.
 *
 * <p>The Magik compiler emits line number 0 for some instructions. ASM after 9.4 reports it, so
 * JaCoCo reports coverage for a non-existent line 0, which SonarQube rejects.
 *
 * <p>Instructions on line 0 are treated as instructions without line information: they count
 * towards the counters of methods and classes, except the line counter.
 */
public class LineZeroFilter implements ICoverageVisitor {

  private static final int LINE_ZERO = 0;

  private final ICoverageVisitor next;

  /**
   * Constructor.
   *
   * @param next Visitor to pass the filtered {@link IClassCoverage}s to.
   */
  public LineZeroFilter(final ICoverageVisitor next) {
    this.next = next;
  }

  @Override
  public void visitCoverage(final IClassCoverage coverage) {
    final IClassCoverage filteredCoverage = LineZeroFilter.filter(coverage);
    this.next.visitCoverage(filteredCoverage);
  }

  private static boolean hasLineZero(final ISourceNode sourceNode) {
    // Line numbers are unsigned, so line 0 can only be the first line.
    return sourceNode.getFirstLine() == LINE_ZERO;
  }

  private static IClassCoverage filter(final IClassCoverage classCoverage) {
    if (!LineZeroFilter.hasLineZero(classCoverage)) {
      return classCoverage;
    }

    final ClassCoverageImpl newClassCoverage =
        new ClassCoverageImpl(
            classCoverage.getName(), classCoverage.getId(), classCoverage.isNoMatch());
    newClassCoverage.setSignature(classCoverage.getSignature());
    newClassCoverage.setSuperName(classCoverage.getSuperName());
    newClassCoverage.setInterfaces(classCoverage.getInterfaceNames());
    newClassCoverage.setSourceFileName(classCoverage.getSourceFileName());
    if (classCoverage instanceof ClassCoverageImpl classCoverageImpl) {
      newClassCoverage.setFragments(classCoverageImpl.getFragments());
    }

    // Class counters (including lines) are derived from the methods.
    classCoverage.getMethods().stream()
        .map(LineZeroFilter::filter)
        .forEach(newClassCoverage::addMethod);

    return newClassCoverage;
  }

  private static IMethodCoverage filter(final IMethodCoverage methodCoverage) {
    if (!LineZeroFilter.hasLineZero(methodCoverage)) {
      return methodCoverage;
    }

    final MethodCoverageImpl newMethodCoverage =
        new MethodCoverageImpl(
            methodCoverage.getName(), methodCoverage.getDesc(), methodCoverage.getSignature());
    // Copies all counters, and recalculates the line counter from the (remaining) lines.
    newMethodCoverage.increment(new WithoutLineZero(methodCoverage));
    return newMethodCoverage;
  }

  /**
   * View of a {@link ISourceNode} without line 0.
   *
   * <p>Only meant as argument to {@link
   * org.jacoco.core.internal.analysis.SourceNodeImpl#increment(ISourceNode)}, which copies the
   * counters and the lines, and recalculates the line counter from the lines. The line counter of
   * this view itself is not adjusted.
   */
  private static final class WithoutLineZero extends CoverageNodeImpl implements ISourceNode {

    private final ISourceNode sourceNode;
    private final int firstLine;
    private final int lastLine;

    WithoutLineZero(final ISourceNode sourceNode) {
      super(sourceNode.getElementType(), sourceNode.getName());
      this.increment(sourceNode);
      this.sourceNode = sourceNode;
      this.firstLine = WithoutLineZero.firstNonEmptyLine(sourceNode);
      this.lastLine =
          this.firstLine != ISourceNode.UNKNOWN_LINE
              ? sourceNode.getLastLine()
              : ISourceNode.UNKNOWN_LINE;
    }

    private static int firstNonEmptyLine(final ISourceNode sourceNode) {
      for (int nr = LINE_ZERO + 1; nr <= sourceNode.getLastLine(); ++nr) {
        if (sourceNode.getLine(nr).getStatus() != ICounter.EMPTY) {
          return nr;
        }
      }

      return ISourceNode.UNKNOWN_LINE;
    }

    @Override
    public int getFirstLine() {
      return this.firstLine;
    }

    @Override
    public int getLastLine() {
      return this.lastLine;
    }

    @Override
    public ILine getLine(final int nr) {
      if (nr == LINE_ZERO) {
        return LineImpl.EMPTY;
      }

      return this.sourceNode.getLine(nr);
    }
  }
}
