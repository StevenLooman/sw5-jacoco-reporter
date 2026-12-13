package nl.ramsolutions.sw.magik.jacoco;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import nl.ramsolutions.sw.magik.jacoco.generators.CoberturaXmlReportGenerator;
import nl.ramsolutions.sw.magik.jacoco.generators.HtmlReportGenerator;
import nl.ramsolutions.sw.magik.jacoco.generators.JacocoXmlReportGenerator;
import nl.ramsolutions.sw.magik.jacoco.generators.SonarXmlReportGenerator;
import nl.ramsolutions.sw.magik.jacoco.helpers.ExecFilesLoader;
import org.apache.commons.cli.AlreadySelectedException;
import org.apache.commons.cli.CommandLine;
import org.apache.commons.cli.CommandLineParser;
import org.apache.commons.cli.DefaultParser;
import org.apache.commons.cli.HelpFormatter;
import org.apache.commons.cli.Option;
import org.apache.commons.cli.OptionGroup;
import org.apache.commons.cli.Options;
import org.apache.commons.cli.ParseException;
import org.apache.commons.cli.PatternOptionBuilder;

/** Main entry point. */
public final class Main {

  private static final String DEFAULT_BUNDLE_NAME = "Smallworld product";
  private static final String OPTION_VERSION_ARG = "--version";

  private static final Options OPTIONS;
  private static final Option OPTION_HELP =
      Option.builder().longOpt("help").desc("Show this help").build();
  private static final Option OPTION_VERSION =
      Option.builder()
          .longOpt("version")
          .desc("Show the version of this tool and of the embedded JaCoCo library")
          .build();
  private static final Option OPTION_PRODUCT_PATH =
      Option.builder()
          .longOpt("product-path")
          .desc("Path to product. If not given, current working directory is used")
          .numberOfArgs(Option.UNLIMITED_VALUES)
          .type(PatternOptionBuilder.FILE_VALUE)
          .build();
  private static final Option OPTION_SOURCE_PATH =
      Option.builder()
          .longOpt("source-path")
          .desc("Regular (Java) source path")
          .numberOfArgs(Option.UNLIMITED_VALUES)
          .type(PatternOptionBuilder.FILE_VALUE)
          .build();
  private static final Option OPTION_JACOCO_FILE =
      Option.builder()
          .longOpt("jacoco-file")
          .desc("Path to jacoco.exec. If multiple are given, coverage is merged")
          .numberOfArgs(Option.UNLIMITED_VALUES)
          .required()
          .type(PatternOptionBuilder.FILE_VALUE)
          .build();
  private static final Option OPTION_DISCARD_EXECUTABLE =
      Option.builder().longOpt("discard-executable").desc("Discard executable classes").build();
  private static final Option OPTION_DISCARD_NON_MAGIK =
      Option.builder().longOpt("discard-non-magik").desc("Discard non-Magik sources").build();
  private static final Option OPTION_HTML =
      Option.builder()
          .longOpt("html")
          .desc("Output HTML report to directory")
          .hasArg()
          .type(PatternOptionBuilder.FILE_VALUE)
          .build();
  private static final Option OPTION_JACOCO_XML =
      Option.builder()
          .longOpt("jacoco-xml")
          .desc("Output JaCoCo XML report to file")
          .hasArg()
          .type(PatternOptionBuilder.FILE_VALUE)
          .build();
  private static final Option OPTION_SONAR_XML =
      Option.builder()
          .longOpt("sonar-xml")
          .desc("Output Sonar XML report to file")
          .hasArg()
          .type(PatternOptionBuilder.FILE_VALUE)
          .build();
  private static final Option OPTION_COBERTURA_XML =
      Option.builder()
          .longOpt("cobertura-xml")
          .desc("Output Cobertura XML report to file")
          .hasArg()
          .type(PatternOptionBuilder.FILE_VALUE)
          .build();
  private static final Option OPTION_BUNDLE_NAME =
      Option.builder()
          .longOpt("bundle-name")
          .desc("Name of the bundle, defaults to 'Smallworld product'")
          .hasArg()
          .type(PatternOptionBuilder.STRING_VALUE)
          .build();

  /**
   * Options selecting a report to generate, of which only one can be given. Without any of these,
   * there is nothing to do.
   */
  private static final List<Option> OUTPUT_OPTIONS =
      List.of(OPTION_HTML, OPTION_JACOCO_XML, OPTION_SONAR_XML, OPTION_COBERTURA_XML);

  static {
    OPTIONS = new Options();
    OPTIONS.addOption(OPTION_HELP);
    OPTIONS.addOption(OPTION_VERSION);
    OPTIONS.addOption(OPTION_PRODUCT_PATH);
    OPTIONS.addOption(OPTION_SOURCE_PATH);
    OPTIONS.addOption(OPTION_JACOCO_FILE);
    OPTIONS.addOption(OPTION_DISCARD_EXECUTABLE);
    OPTIONS.addOption(OPTION_DISCARD_NON_MAGIK);
    final OptionGroup outputGroup = new OptionGroup();
    OUTPUT_OPTIONS.forEach(outputGroup::addOption);
    OPTIONS.addOptionGroup(outputGroup);
    OPTIONS.addOption(OPTION_BUNDLE_NAME);
  }

  private Main() {}

  /**
   * Parse command line.
   *
   * @param args Arguments from/via OS.
   * @return Parsed {@code CommandLine} object.
   */
  static CommandLine parseCommandline(final String[] args) throws ParseException {
    final CommandLineParser parser = new DefaultParser();
    return parser.parse(Main.OPTIONS, args);
  }

  /**
   * Print the help, including the version of the embedded JaCoCo library.
   *
   * <p>The JaCoCo version is part of the help as the {@literal jacoco.exec} file must be recorded
   * with a matching JaCoCo agent.
   */
  private static void printHelp() {
    final HelpFormatter formatter = new HelpFormatter();
    formatter.printHelp(
        "sw5-jacoco-reporter",
        VersionInfo.getVersionString(),
        Main.OPTIONS,
        VersionInfo.getAgentVersionNotice());
  }

  private static boolean showHelp(final CommandLine commandLine) {
    return commandLine.hasOption(OPTION_HELP)
        || OUTPUT_OPTIONS.stream().noneMatch(commandLine::hasOption);
  }

  /**
   * Main entry point.
   *
   * @param args The arguments of the program.
   * @throws IOException -
   * @throws ParseException -
   */
  public static void main(String[] args) throws IOException, ParseException {
    final ErrorHandler errorHandler = new ErrorHandler();
    Thread.setDefaultUncaughtExceptionHandler(errorHandler);

    if (Stream.of(args).anyMatch(OPTION_VERSION_ARG::equals)) {
      VersionInfo.printTo(System.out);

      System.exit(0);
      return;
    }

    final CommandLine commandLine;
    try {
      commandLine = Main.parseCommandline(args);
    } catch (AlreadySelectedException exception) {
      System.err.println(
          "Error: only one report can be generated at a time. " + exception.getMessage());

      System.exit(-1);
      return;
    } catch (ParseException exception) {
      Main.printHelp();

      System.exit(-1);
      return;
    }

    if (Main.showHelp(commandLine)) {
      Main.printHelp();

      System.exit(0);
      return;
    }

    final List<Path> productPaths =
        commandLine.hasOption(OPTION_PRODUCT_PATH)
            ? Stream.of(commandLine.getOptionValues(OPTION_PRODUCT_PATH))
                .map(Path::of)
                .collect(Collectors.toList())
            : List.of(Path.of(""));
    final List<Path> sourcePaths =
        commandLine.hasOption(OPTION_SOURCE_PATH)
            ? Stream.of(commandLine.getOptionValues(OPTION_SOURCE_PATH))
                .map(Path::of)
                .collect(Collectors.toList())
            : Collections.emptyList();
    final List<File> executionDataFiles =
        Stream.of(commandLine.getOptionValues(OPTION_JACOCO_FILE))
            .map(File::new)
            .collect(Collectors.toList());
    final List<File> missingExecutionDataFiles =
        ExecFilesLoader.findMissingFiles(executionDataFiles);
    if (!missingExecutionDataFiles.isEmpty()) {
      missingExecutionDataFiles.forEach(
          missingFile -> System.err.println("Error: jacoco file not found: " + missingFile));

      System.exit(-1);
      return;
    }

    final boolean discardExecutable = commandLine.hasOption(OPTION_DISCARD_EXECUTABLE);
    final boolean discardNonMagik = commandLine.hasOption(OPTION_DISCARD_NON_MAGIK);
    final String bundleName =
        commandLine.hasOption(OPTION_BUNDLE_NAME)
            ? commandLine.getOptionValue(OPTION_BUNDLE_NAME)
            : DEFAULT_BUNDLE_NAME;

    if (commandLine.hasOption(OPTION_HTML)) {
      final File outputDir = (File) commandLine.getParsedOptionValue(OPTION_HTML);
      final HtmlReportGenerator htmlReportGenerator =
          new HtmlReportGenerator(
              productPaths,
              sourcePaths,
              executionDataFiles,
              outputDir,
              discardExecutable,
              discardNonMagik,
              bundleName);
      htmlReportGenerator.run();
    } else if (commandLine.hasOption(OPTION_JACOCO_XML)) {
      final File outputFile = (File) commandLine.getParsedOptionValue(OPTION_JACOCO_XML);
      final JacocoXmlReportGenerator xmlReportGenerator =
          new JacocoXmlReportGenerator(
              productPaths,
              sourcePaths,
              executionDataFiles,
              outputFile,
              discardExecutable,
              discardNonMagik,
              bundleName);
      xmlReportGenerator.run();
    } else if (commandLine.hasOption(OPTION_SONAR_XML)) {
      final File outputFile = (File) commandLine.getParsedOptionValue(OPTION_SONAR_XML);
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
    } else if (commandLine.hasOption(OPTION_COBERTURA_XML)) {
      final File outputFile = (File) commandLine.getParsedOptionValue(OPTION_COBERTURA_XML);
      final CoberturaXmlReportGenerator coberturaXmlReportGenerator =
          new CoberturaXmlReportGenerator(
              productPaths,
              sourcePaths,
              executionDataFiles,
              outputFile,
              discardExecutable,
              discardNonMagik,
              bundleName);
      coberturaXmlReportGenerator.run();
    }
  }
}
