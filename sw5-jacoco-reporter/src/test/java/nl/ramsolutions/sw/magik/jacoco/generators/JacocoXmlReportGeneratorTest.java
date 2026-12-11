package nl.ramsolutions.sw.magik.jacoco.generators;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import nl.ramsolutions.sw.magik.jacoco.TestData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests for {@link JacocoXmlReportGenerator}. */
class JacocoXmlReportGeneratorTest {

  @TempDir private Path tempDir;

  @Test
  void testGeneratorRunsWithoutFailure() throws IOException {
    final List<Path> productPaths = TestData.PRODUCT_PATHS;
    final List<Path> sourcePaths = Collections.emptyList();
    final List<File> executionDataFiles = List.of(TestData.JACOCO_EXEC_FILE);
    final File outputFile = Files.createTempFile("jacoco", ".xml").toFile();
    final boolean discardExecutable = true;
    final boolean discardNonMagik = true;
    final String bundleName = "TestJacoco";
    final JacocoXmlReportGenerator jacocoXmlReportGenerator =
        new JacocoXmlReportGenerator(
            productPaths,
            sourcePaths,
            executionDataFiles,
            outputFile,
            discardExecutable,
            discardNonMagik,
            bundleName);
    jacocoXmlReportGenerator.run();

    // Assume that if it exists, all went well.
    assertThat(outputFile).exists();
  }

  private File generateReport(final boolean discardExecutable) throws IOException {
    final File outputFile = this.tempDir.resolve("jacoco-" + discardExecutable + ".xml").toFile();
    final JacocoXmlReportGenerator jacocoXmlReportGenerator =
        new JacocoXmlReportGenerator(
            TestData.PRODUCT_PATHS,
            Collections.emptyList(),
            List.of(TestData.JACOCO_EXEC_FILE),
            outputFile,
            discardExecutable,
            true,
            "TestJacoco");
    jacocoXmlReportGenerator.run();
    return outputFile;
  }

  /**
   * The Magik compiler emits line number 0 for some instructions, which must not end up in the
   * report. Line numbers are 1-based.
   */
  @Test
  void testNoLineZeroWhenDiscardingExecutable() throws IOException {
    final File outputFile = this.generateReport(true);

    assertThat(TestData.getIntAttributeValues(outputFile, "line", "nr"))
        .isNotEmpty()
        .allSatisfy(lineNo -> assertThat(lineNo).isPositive());
    assertThat(TestData.getIntAttributeValues(outputFile, "method", "line"))
        .isNotEmpty()
        .allSatisfy(lineNo -> assertThat(lineNo).isPositive());
  }

  @Test
  void testNoLineZeroWhenKeepingExecutable() throws IOException {
    final File outputFile = this.generateReport(false);

    assertThat(TestData.getIntAttributeValues(outputFile, "line", "nr"))
        .isNotEmpty()
        .allSatisfy(lineNo -> assertThat(lineNo).isPositive());
    assertThat(TestData.getIntAttributeValues(outputFile, "method", "line"))
        .isNotEmpty()
        .allSatisfy(lineNo -> assertThat(lineNo).isPositive());
  }
}
