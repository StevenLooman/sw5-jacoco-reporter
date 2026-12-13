package nl.ramsolutions.sw.magik.jacoco.generators;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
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

  @Test
  void testInstructionsOnLineZeroBelongToPrecedingLine() throws IOException {
    final File outputFile = this.generateReport(true);

    // Of the 19 instructions of the loop body on line 7 of char16_vector.magik, 9 are on line 0.
    final String xml = Files.readString(outputFile.toPath());
    assertThat(xml.substring(xml.indexOf("source/char16_vector.magik\"")))
        .contains("<lineToCover lineNumber=\"7\" covered=\"false\" instructionsToCover=\"19\"");
  }

  @Test
  void testBranchOnLineZeroBelongsToPrecedingLine() throws IOException {
    final File outputFile = this.generateReport(true);

    // The jump of `_if prefix _is _unset`, on line 4 of unset.magik, is on line 0.
    final String xml = Files.readString(outputFile.toPath());
    assertThat(xml.substring(xml.indexOf("source/unset.magik\"")))
        .contains(
            "<lineToCover lineNumber=\"4\" covered=\"true\" instructionsToCover=\"2\""
                + " branchesToCover=\"2\" coveredBranches=\"1\"/>");
  }

  private static Set<Integer> getLines(
      final File outputFile, final String sourceName, final boolean covered) throws IOException {
    final String xml = Files.readString(outputFile.toPath());
    final String fileStart = "source/" + sourceName + "\">";
    final String fileXml = xml.substring(xml.indexOf(fileStart) + fileStart.length());
    final Matcher matcher =
        Pattern.compile("lineNumber=\"(\\d+)\" covered=\"" + covered + "\"")
            .matcher(fileXml.substring(0, fileXml.indexOf("</file>")));
    return matcher
        .results()
        .map(result -> Integer.valueOf(result.group(1)))
        .collect(Collectors.toSet());
  }

  /**
   * The compiler adds code on line 0 which can run without the preceding line, such as the jump
   * back to the start of a loop. This must not mark the preceding line as covered.
   */
  @Test
  void testLoopsDoNotCoverLinesNotRun() throws IOException {
    final File outputFile = this.generateReport(true);

    // 12: `_leave` at the end of a `_while`, 30: `_else` at the end of a `_loop`, 44: end of a
    // `_for` left by `_return`, 38 and 46: the `_for` itself and the line after it.
    // Line 38 is run, but left by the `_return` before reaching a probe.
    assertThat(SonarXmlReportGeneratorTest.getLines(outputFile, "loops.magik", false))
        .containsExactlyInAnyOrder(12, 30, 38, 44, 46);
    assertThat(SonarXmlReportGeneratorTest.getLines(outputFile, "loops.magik", true))
        .contains(4, 5, 6, 8, 9, 10, 15, 20, 22, 24, 26, 28, 37, 40, 42);
  }

  @Test
  void testDynamicDoesNotCoverLineNotRun() throws IOException {
    final File outputFile = this.generateReport(true);

    // Line 7 raises a condition, so line 9 is never reached.
    assertThat(SonarXmlReportGeneratorTest.getLines(outputFile, "dynamic.magik", false))
        .containsExactlyInAnyOrder(7, 9);
    assertThat(SonarXmlReportGeneratorTest.getLines(outputFile, "dynamic.magik", true))
        .contains(4, 5);
  }
}
