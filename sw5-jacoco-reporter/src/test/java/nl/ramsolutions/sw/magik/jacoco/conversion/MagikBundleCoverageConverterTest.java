package nl.ramsolutions.sw.magik.jacoco.conversion;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.util.Collection;
import java.util.List;
import nl.ramsolutions.sw.magik.jacoco.TestData;
import nl.ramsolutions.sw.magik.jaranalyzer.SwJarAnalyzerAnalyzer;
import org.jacoco.core.analysis.CoverageNodeImpl;
import org.jacoco.core.analysis.IBundleCoverage;
import org.jacoco.core.analysis.IClassCoverage;
import org.jacoco.core.analysis.ICounter;
import org.jacoco.core.analysis.ICoverageNode;
import org.jacoco.core.analysis.ICoverageNode.CounterEntity;
import org.jacoco.core.analysis.ICoverageNode.ElementType;
import org.jacoco.core.analysis.IMethodCoverage;
import org.jacoco.core.analysis.IPackageCoverage;
import org.junit.jupiter.api.Test;

/** Tests for {@link MagikBundleCoverageConverter}. */
class MagikBundleCoverageConverterTest {

  @Test
  void testFixtureBundleCoverage() throws IOException {
    // Ensure valid data.
    final IBundleCoverage bundleCoverage = TestData.getBundleCoverage();
    assertThat(bundleCoverage).isNotNull();
    assertThat(bundleCoverage.getPackages()).hasSize(1);

    final IPackageCoverage packageCoverage0 = List.copyOf(bundleCoverage.getPackages()).get(0);
    assertThat(packageCoverage0).isNotNull();
    assertThat(packageCoverage0.getName()).isEqualTo("magik/fixture_product/fixture_module");
    assertThat(packageCoverage0.getClasses()).hasSize(11); // 6 primary, 5 subsidiary.

    final IClassCoverage primaryClassCoverage0 =
        packageCoverage0.getClasses().stream()
            .filter(
                classCoverage ->
                    classCoverage.getName().equals(TestData.PRIMARY_CLASS_CHAR16_VECTOR))
            .findAny()
            .orElseThrow();
    assertThat(primaryClassCoverage0.getMethods()).hasSize(3); // <init>, preload, execute.

    final IClassCoverage subsidiaryClassCoverage0 =
        packageCoverage0.getClasses().stream()
            .filter(
                classCoverage ->
                    classCoverage.getName().equals(TestData.SUBSIDIARY_CLASS_CHAR16_VECTOR))
            .findAny()
            .orElseThrow();
    assertThat(subsidiaryClassCoverage0.getMethods()).hasSize(7); // 5 methods + 2 loopbody.

    final List<IMethodCoverage> methodCoverages =
        List.copyOf(subsidiaryClassCoverage0.getMethods());
    final IMethodCoverage methodCoverage0 = methodCoverages.get(0);
    assertThat(methodCoverage0).isNotNull();
    assertThat(methodCoverage0.getName()).isEqualTo("char16_vector__method1");
  }

  /**
   * The Magik compiler emits {@code LineNumberTable} entries with line 0, which JaCoCo (with ASM
   * after 9.4) attributes to line 0. The line 0 regression tests for the reports (issue #168)
   * depend on this fixture property, see {@link MagikAnalyzer}.
   */
  @Test
  void testFixtureHasCoverageOnLineZero() throws IOException {
    final IBundleCoverage bundleCoverage = TestData.getBundleCoverage();

    final IClassCoverage subsidiaryClassCoverage0 =
        bundleCoverage.getPackages().stream()
            .flatMap(packageCoverage -> packageCoverage.getClasses().stream())
            .filter(
                classCoverage ->
                    classCoverage.getName().equals(TestData.SUBSIDIARY_CLASS_CHAR16_VECTOR))
            .findAny()
            .orElseThrow();
    assertThat(subsidiaryClassCoverage0.getFirstLine()).isZero();
    assertThat(subsidiaryClassCoverage0.getLine(0).getStatus()).isNotEqualTo(ICounter.EMPTY);
  }

  @Test
  void testMergeMethods() throws IOException {
    final SwJarAnalyzerAnalyzer libAnalyzer = TestData.getLibAnalyzer();
    final IBundleCoverage bundleCoverageOrig = TestData.getBundleCoverage();
    final MagikBundleCoverageConverter converter =
        new MagikBundleCoverageConverter(libAnalyzer, bundleCoverageOrig, false, false);

    final IBundleCoverage bundleCoverage = converter.convert();

    final IPackageCoverage packageCoverage0 = List.copyOf(bundleCoverage.getPackages()).get(0);
    assertThat(packageCoverage0.getClasses())
        .hasSize(6); // Subsidiary are merged into primary: 11 --> 6.

    final IClassCoverage classCoverage0 =
        packageCoverage0.getClasses().stream()
            .filter(
                classCoverage ->
                    classCoverage.getName().equals(TestData.PRIMARY_CLASS_CHAR16_VECTOR))
            .findAny()
            .orElseThrow();
    // From Primary:
    //   - <init>
    //   - preload
    //   - execute
    // From Subsidiary:
    // - Method definitions are copied from subsidiary to primary:
    //   - char16_vector.method1()
    //   - char16_vector.method2()
    //   - char16_vector.method3?()
    //   - char16_vector.method4()
    //   - char16_vector.method1() (#2)
    // - loopbody method are merged into method definition:
    //   - char16_vector.method1()
    //   - char16_vector.method1() (#2)
    assertThat(classCoverage0.getMethods()).hasSize(8);
  }

  @Test
  void testMergeRemoveExecutable() throws IOException {
    final SwJarAnalyzerAnalyzer libAnalyzer = TestData.getLibAnalyzer();
    final IBundleCoverage bundleCoverageOrig = TestData.getBundleCoverage();
    final MagikBundleCoverageConverter converter =
        new MagikBundleCoverageConverter(libAnalyzer, bundleCoverageOrig, true, true);

    final IPackageCoverage packageCoverageOrig0 =
        List.copyOf(bundleCoverageOrig.getPackages()).get(0);
    assertThat(packageCoverageOrig0.getClasses()).hasSize(11); // 6 primary, 5 subsidiary.

    final IBundleCoverage bundleCoverage = converter.convert();
    final IPackageCoverage packageCoverage0 = List.copyOf(bundleCoverage.getPackages()).get(0);
    assertThat(packageCoverage0.getClasses()).hasSize(6); // 6 classes, classes are merged.
  }

  /** Assert the counters, except lines (classes can share lines), equal the sum of the children. */
  private static void assertCountersAreSum(
      final ICoverageNode node, final Collection<? extends ICoverageNode> children) {
    final CoverageNodeImpl sum = new CoverageNodeImpl(ElementType.GROUP, "sum");
    sum.increment(children);
    for (final CounterEntity counterEntity : CounterEntity.values()) {
      if (counterEntity != CounterEntity.LINE) {
        assertThat(node.getCounter(counterEntity))
            .as("%s counter of %s", counterEntity, node.getName())
            .isEqualTo(sum.getCounter(counterEntity));
      }
    }
  }

  @Test
  void testCountersAreSumOfRemainingClasses() throws IOException {
    final SwJarAnalyzerAnalyzer libAnalyzer = TestData.getLibAnalyzer();
    final IBundleCoverage bundleCoverageOrig = TestData.getBundleCoverage();
    final MagikBundleCoverageConverter converter =
        new MagikBundleCoverageConverter(libAnalyzer, bundleCoverageOrig, true, true);

    final IBundleCoverage bundleCoverage = converter.convert();

    assertCountersAreSum(bundleCoverage, bundleCoverage.getPackages());
    bundleCoverage
        .getPackages()
        .forEach(
            packageCoverage -> assertCountersAreSum(packageCoverage, packageCoverage.getClasses()));
  }
}
