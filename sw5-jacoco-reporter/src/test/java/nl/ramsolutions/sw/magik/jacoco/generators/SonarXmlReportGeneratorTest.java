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

/** Tests for {@link SonarXmlReportGenerator}. */
class SonarXmlReportGeneratorTest {

  @TempDir private Path tempDir;

  @Test
  void testGeneratorRunsWithoutFailure() throws IOException {
    final List<Path> productPaths = TestData.PRODUCT_PATHS;
    final List<Path> sourcePaths = Collections.emptyList();
    final List<File> executionDataFiles = List.of(TestData.JACOCO_EXEC_FILE);
    final File outputFile = Files.createTempFile("sonar", ".xml").toFile();
    final boolean discardExecutable = true;
    final boolean discardNonMagik = true;
    final String bundleName = "TestSonar";
    final SonarXmlReportGenerator sonarXmlReportGenerator =
        new SonarXmlReportGenerator(
            productPaths,
            sourcePaths,
            executionDataFiles,
            outputFile,
            discardExecutable,
            discardNonMagik,
            bundleName);
    sonarXmlReportGenerator.run();

    // Assume that if it exists, all went well.
    assertThat(outputFile).exists();
  }

  private File generateReport(final boolean discardExecutable) throws IOException {
    final File outputFile = this.tempDir.resolve("sonar-" + discardExecutable + ".xml").toFile();
    final SonarXmlReportGenerator sonarXmlReportGenerator =
        new SonarXmlReportGenerator(
            TestData.PRODUCT_PATHS,
            Collections.emptyList(),
            List.of(TestData.JACOCO_EXEC_FILE),
            outputFile,
            discardExecutable,
            true,
            "TestSonar");
    sonarXmlReportGenerator.run();
    return outputFile;
  }

  /**
   * The Magik compiler emits line number 0 for some instructions, which must not end up in the
   * report. The SonarQube generic coverage format requires {@code lineNumber} to be a positive
   * integer; a single line 0 makes SonarQube reject the whole report.
   */
  @Test
  void testNoLineZeroWhenDiscardingExecutable() throws IOException {
    final File outputFile = this.generateReport(true);

    assertThat(TestData.getIntAttributeValues(outputFile, "lineToCover", "lineNumber"))
        .isNotEmpty()
        .allSatisfy(lineNo -> assertThat(lineNo).isPositive());
  }

  @Test
  void testNoLineZeroWhenKeepingExecutable() throws IOException {
    final File outputFile = this.generateReport(false);

    assertThat(TestData.getIntAttributeValues(outputFile, "lineToCover", "lineNumber"))
        .isNotEmpty()
        .allSatisfy(lineNo -> assertThat(lineNo).isPositive());
  }
}
