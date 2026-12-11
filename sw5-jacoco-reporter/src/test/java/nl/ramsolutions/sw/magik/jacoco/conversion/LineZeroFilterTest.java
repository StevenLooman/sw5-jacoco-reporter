package nl.ramsolutions.sw.magik.jacoco.conversion;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.jacoco.core.analysis.CoverageBuilder;
import org.jacoco.core.analysis.IClassCoverage;
import org.jacoco.core.analysis.ICounter;
import org.jacoco.core.analysis.ICoverageNode;
import org.jacoco.core.analysis.IMethodCoverage;
import org.jacoco.core.analysis.ISourceFileCoverage;
import org.jacoco.core.analysis.ISourceNode;
import org.jacoco.core.internal.analysis.ClassCoverageImpl;
import org.jacoco.core.internal.analysis.CounterImpl;
import org.jacoco.core.internal.analysis.MethodCoverageImpl;
import org.jacoco.core.internal.analysis.SourceNodeImpl;
import org.junit.jupiter.api.Test;

/** Tests for {@link LineZeroFilter}. */
class LineZeroFilterTest {

  private static final String CLASS_NAME = "magik/product/module/source_12";
  private static final String SOURCE_FILE_NAME = "source.magik";

  /**
   * Method as the Magik compiler generates it: line 0 between regular lines.
   *
   * <p>Line 3 is covered, line 0 is partly covered and has branches, line 5 is missed. One (missed)
   * instruction has no line information at all.
   */
  private static MethodCoverageImpl createMethodWithLineZero() {
    final MethodCoverageImpl methodCoverage = new MethodCoverageImpl("method", "()V", null);
    methodCoverage.increment(CounterImpl.getInstance(0, 3), CounterImpl.COUNTER_0_0, 3);
    methodCoverage.increment(CounterImpl.getInstance(1, 1), CounterImpl.getInstance(1, 1), 0);
    methodCoverage.increment(CounterImpl.getInstance(2, 0), CounterImpl.COUNTER_0_0, 5);
    methodCoverage.increment(
        CounterImpl.getInstance(1, 0), CounterImpl.COUNTER_0_0, ISourceNode.UNKNOWN_LINE);
    methodCoverage.incrementMethodCounter();
    return methodCoverage;
  }

  /** Method which only has code on line 0. */
  private static MethodCoverageImpl createMethodWithOnlyLineZero() {
    final MethodCoverageImpl methodCoverage = new MethodCoverageImpl("generated", "()V", null);
    methodCoverage.increment(CounterImpl.getInstance(0, 2), CounterImpl.COUNTER_0_0, 0);
    methodCoverage.incrementMethodCounter();
    return methodCoverage;
  }

  /** Method without line 0. */
  private static MethodCoverageImpl createMethodWithoutLineZero() {
    final MethodCoverageImpl methodCoverage = new MethodCoverageImpl("regular", "()V", null);
    methodCoverage.increment(CounterImpl.getInstance(0, 1), CounterImpl.COUNTER_0_0, 10);
    methodCoverage.increment(CounterImpl.getInstance(1, 0), CounterImpl.COUNTER_0_0, 11);
    methodCoverage.incrementMethodCounter();
    return methodCoverage;
  }

  private static ClassCoverageImpl createClass(final IMethodCoverage... methodCoverages) {
    final ClassCoverageImpl classCoverage = new ClassCoverageImpl(CLASS_NAME, 42L, false);
    classCoverage.setSignature("signature");
    classCoverage.setSuperName("java/lang/Object");
    classCoverage.setInterfaces(new String[] {"some/Interface"});
    classCoverage.setSourceFileName(SOURCE_FILE_NAME);
    for (final IMethodCoverage methodCoverage : methodCoverages) {
      classCoverage.addMethod(methodCoverage);
    }
    return classCoverage;
  }

  private static IClassCoverage filter(final IClassCoverage classCoverage) {
    final List<IClassCoverage> visited = new ArrayList<>();
    final LineZeroFilter filter = new LineZeroFilter(visited::add);
    filter.visitCoverage(classCoverage);
    assertThat(visited).hasSize(1);
    return visited.get(0);
  }

  private static void assertCountersEqualExceptLines(
      final ICoverageNode actual, final ICoverageNode expected) {
    for (final ICoverageNode.CounterEntity entity : ICoverageNode.CounterEntity.values()) {
      if (entity == ICoverageNode.CounterEntity.LINE) {
        continue;
      }

      assertThat(actual.getCounter(entity))
          .as(entity.name())
          .isEqualTo(expected.getCounter(entity));
    }
  }

  @Test
  void testLineZeroIsRemovedFromMethod() {
    final MethodCoverageImpl methodCoverage = LineZeroFilterTest.createMethodWithLineZero();
    assertThat(methodCoverage.getFirstLine()).isZero(); // Sanity check.

    final IClassCoverage classCoverage =
        LineZeroFilterTest.filter(LineZeroFilterTest.createClass(methodCoverage));

    final IMethodCoverage filtered = List.copyOf(classCoverage.getMethods()).get(0);
    assertThat(filtered.getName()).isEqualTo("method");
    assertThat(filtered.getDesc()).isEqualTo("()V");
    assertThat(filtered.getFirstLine()).isEqualTo(3);
    assertThat(filtered.getLastLine()).isEqualTo(5);
    assertThat(filtered.getLine(0).getStatus()).isEqualTo(ICounter.EMPTY);
    assertThat(filtered.getLine(3)).isEqualTo(methodCoverage.getLine(3));
    assertThat(filtered.getLine(5)).isEqualTo(methodCoverage.getLine(5));
    // Line 0 is no longer counted as a line...
    assertThat(filtered.getLineCounter()).isEqualTo(CounterImpl.getInstance(1, 1));
    // ... but its instructions, branches and complexity are still counted.
    LineZeroFilterTest.assertCountersEqualExceptLines(filtered, methodCoverage);
  }

  @Test
  void testMethodWithOnlyLineZeroHasNoLines() {
    final MethodCoverageImpl methodCoverage = LineZeroFilterTest.createMethodWithOnlyLineZero();

    final IClassCoverage classCoverage =
        LineZeroFilterTest.filter(LineZeroFilterTest.createClass(methodCoverage));

    final IMethodCoverage filtered = List.copyOf(classCoverage.getMethods()).get(0);
    assertThat(filtered.getFirstLine()).isEqualTo(ISourceNode.UNKNOWN_LINE);
    assertThat(filtered.getLastLine()).isEqualTo(ISourceNode.UNKNOWN_LINE);
    assertThat(filtered.getLineCounter().getTotalCount()).isZero();
    LineZeroFilterTest.assertCountersEqualExceptLines(filtered, methodCoverage);
  }

  @Test
  void testLineZeroIsRemovedFromClass() {
    final ClassCoverageImpl classCoverage =
        LineZeroFilterTest.createClass(
            LineZeroFilterTest.createMethodWithLineZero(),
            LineZeroFilterTest.createMethodWithOnlyLineZero(),
            LineZeroFilterTest.createMethodWithoutLineZero());
    final List<SourceNodeImpl> fragments =
        List.of(new SourceNodeImpl(ICoverageNode.ElementType.CLASS, "other/Class"));
    classCoverage.setFragments(fragments);

    final IClassCoverage filtered = LineZeroFilterTest.filter(classCoverage);

    assertThat(filtered).isInstanceOf(ClassCoverageImpl.class);
    assertThat(filtered.getName()).isEqualTo(CLASS_NAME);
    assertThat(filtered.getId()).isEqualTo(42L);
    assertThat(filtered.isNoMatch()).isFalse();
    assertThat(filtered.getSignature()).isEqualTo("signature");
    assertThat(filtered.getSuperName()).isEqualTo("java/lang/Object");
    assertThat(filtered.getInterfaceNames()).containsExactly("some/Interface");
    assertThat(filtered.getSourceFileName()).isEqualTo(SOURCE_FILE_NAME);
    assertThat(((ClassCoverageImpl) filtered).getFragments()).isEqualTo(fragments);
    assertThat(filtered.getMethods())
        .extracting(IMethodCoverage::getName)
        .containsExactly("method", "generated", "regular");

    assertThat(filtered.getFirstLine()).isEqualTo(3);
    assertThat(filtered.getLastLine()).isEqualTo(11);
    assertThat(filtered.getLine(0).getStatus()).isEqualTo(ICounter.EMPTY);
    // Lines 3, 5, 10, 11.
    assertThat(filtered.getLineCounter()).isEqualTo(CounterImpl.getInstance(2, 2));
    LineZeroFilterTest.assertCountersEqualExceptLines(filtered, classCoverage);
  }

  @Test
  void testClassWithoutLineZeroIsPassedThrough() {
    final ClassCoverageImpl classCoverage =
        LineZeroFilterTest.createClass(LineZeroFilterTest.createMethodWithoutLineZero());

    final IClassCoverage filtered = LineZeroFilterTest.filter(classCoverage);

    assertThat(filtered).isSameAs(classCoverage);
  }

  @Test
  void testSourceFileHasNoLineZero() {
    final CoverageBuilder coverageBuilder = new CoverageBuilder();
    final LineZeroFilter filter = new LineZeroFilter(coverageBuilder);

    filter.visitCoverage(
        LineZeroFilterTest.createClass(
            LineZeroFilterTest.createMethodWithLineZero(),
            LineZeroFilterTest.createMethodWithoutLineZero()));

    final ISourceFileCoverage sourceFileCoverage =
        List.copyOf(coverageBuilder.getSourceFiles()).get(0);
    assertThat(sourceFileCoverage.getName()).isEqualTo(SOURCE_FILE_NAME);
    assertThat(sourceFileCoverage.getFirstLine()).isEqualTo(3);
    assertThat(sourceFileCoverage.getLine(0).getStatus()).isEqualTo(ICounter.EMPTY);
  }
}
