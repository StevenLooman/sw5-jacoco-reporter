package nl.ramsolutions.sw.magik.jacoco;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import nl.ramsolutions.sw.magik.jaranalyzer.SwJarAnalyzerAnalyzer;
import nl.ramsolutions.sw.magik.jaranalyzer.SwJarAnalyzerReader;
import org.jacoco.core.analysis.Analyzer;
import org.jacoco.core.analysis.CoverageBuilder;
import org.jacoco.core.analysis.IBundleCoverage;
import org.jacoco.core.data.ExecutionDataStore;
import org.jacoco.core.tools.ExecFileLoader;

/** Test data definitions. */
public final class TestData {

  public static final Path PRODUCT_PATH = Path.of("src/test/resources/fixture_product");
  public static final List<Path> PRODUCT_PATHS = List.of(PRODUCT_PATH);
  public static final File JACOCO_EXEC_FILE =
      Path.of("src/test/resources/fixture_product/jacoco.exec").toFile();

  public static final String CLASS_DOES_NOT_EXIST =
      "magik/fixture_product/fixture_module/does_not_exist_99";

  public static final String PRIMARY_CLASS_CHAR16_VECTOR =
      "magik/fixture_product/fixture_module/char16_vector_77";
  public static final String PRIMARY_CLASS_MIXED = "magik/fixture_product/fixture_module/mixed_101";
  public static final String PRIMARY_CLASS_PRIMARY =
      "magik/fixture_product/fixture_module/primary_105";

  public static final String SUBSIDIARY_CLASS_CHAR16_VECTOR =
      "magik/fixture_product/fixture_module/char16_vector_78";
  public static final String SUBSIDIARY_CLASS_MIXED =
      "magik/fixture_product/fixture_module/mixed_102";

  public static final Path PATH_CHAR16_VECTOR =
      Path.of("modules/fixture_module/source/char16_vector.magik");
  public static final Path PATH_MIXED = Path.of("modules/fixture_module/source/mixed.magik");
  public static final Path PATH_PRIMARY = Path.of("modules/fixture_module/source/primary.magik");

  private TestData() {}

  /**
   * Get SwJarAnalyzerReader for fixture data.
   *
   * @return {@link SwJarAnalyzerReader}.
   * @throws IOException -
   */
  public static SwJarAnalyzerReader getLibReader() throws IOException {
    return new SwJarAnalyzerReader(TestData.PRODUCT_PATHS);
  }

  /**
   * Get SwJarAnalyzerAnalyzer for fixture data.
   *
   * @return {@link SwJarAnalyzerAnalyzer}.
   * @throws IOException -
   */
  public static SwJarAnalyzerAnalyzer getLibAnalyzer() throws IOException {
    final SwJarAnalyzerReader libReader = TestData.getLibReader();
    return new SwJarAnalyzerAnalyzer(libReader);
  }

  /**
   * Get {@link IBundleCoverage} fixture data.
   *
   * @return {@link IBundleCoverage}
   * @throws IOException -
   */
  public static IBundleCoverage getBundleCoverage() throws IOException {
    final ExecFileLoader execFileLoader = new ExecFileLoader();
    final Path execFile = TestData.PRODUCT_PATH.resolve("jacoco.exec");
    execFileLoader.load(execFile.toFile());

    final CoverageBuilder coverageBuilder = new CoverageBuilder();
    final ExecutionDataStore dataStore = execFileLoader.getExecutionDataStore();
    final Analyzer analyzer = new Analyzer(dataStore, coverageBuilder);
    final File libsDirectory = new File(TestData.PRODUCT_PATH.toFile(), "libs");
    analyzer.analyzeAll(libsDirectory);
    return coverageBuilder.getBundle("Title");
  }

  /**
   * Get all (integer) values of an attribute of an element in a XML report file.
   *
   * @param xmlFile XML report file.
   * @param elementName Name of the element, such as {@code line}.
   * @param attributeName Name of the (integer valued) attribute, such as {@code nr}.
   * @return Values of the attribute, in document order.
   * @throws IOException -
   */
  public static List<Integer> getIntAttributeValues(
      final File xmlFile, final String elementName, final String attributeName) throws IOException {
    final String xml = Files.readString(xmlFile.toPath());
    final Pattern pattern =
        Pattern.compile("<" + elementName + "\\s[^>]*\\b" + attributeName + "=\"(-?\\d+)\"");
    final Matcher matcher = pattern.matcher(xml);
    return matcher.results().map(result -> Integer.parseInt(result.group(1))).toList();
  }
}
