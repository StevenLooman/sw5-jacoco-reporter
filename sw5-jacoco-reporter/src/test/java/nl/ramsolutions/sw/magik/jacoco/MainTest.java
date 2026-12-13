package nl.ramsolutions.sw.magik.jacoco;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.apache.commons.cli.AlreadySelectedException;
import org.apache.commons.cli.CommandLine;
import org.apache.commons.cli.MissingOptionException;
import org.apache.commons.cli.ParseException;
import org.junit.jupiter.api.Test;

/** Tests for {@link Main}. */
class MainTest {

  @Test
  void testMultipleReportsAreRejected() {
    for (final String option : List.of("jacoco-xml", "sonar-xml", "cobertura-xml")) {
      final String[] args = {"--jacoco-file", "a.exec", "--html", "report", "--" + option, "xml"};

      assertThatThrownBy(() -> Main.parseCommandline(args))
          .isInstanceOf(AlreadySelectedException.class)
          .hasMessageContaining("html")
          .hasMessageContaining(option);
    }
  }

  @Test
  void testSingleReportIsAccepted() throws ParseException {
    for (final String option : List.of("html", "jacoco-xml", "sonar-xml", "cobertura-xml")) {
      final CommandLine commandLine =
          Main.parseCommandline(new String[] {"--jacoco-file", "a.exec", "--" + option, "out"});

      assertThat(commandLine.getOptionValue(option)).isEqualTo("out");
    }
  }

  @Test
  void testMultipleJacocoFiles() throws ParseException {
    final CommandLine single =
        Main.parseCommandline(new String[] {"--jacoco-file", "a.exec", "b.exec", "--html", "out"});
    assertThat(single.getOptionValues("jacoco-file")).containsExactly("a.exec", "b.exec");

    final CommandLine repeated =
        Main.parseCommandline(
            new String[] {"--jacoco-file", "a.exec", "--jacoco-file", "b.exec", "--html", "out"});
    assertThat(repeated.getOptionValues("jacoco-file")).containsExactly("a.exec", "b.exec");
  }

  @Test
  void testMissingJacocoFileIsRejected() {
    assertThatThrownBy(() -> Main.parseCommandline(new String[] {"--html", "out"}))
        .isInstanceOf(MissingOptionException.class)
        .hasMessageContaining("jacoco-file");
  }
}
