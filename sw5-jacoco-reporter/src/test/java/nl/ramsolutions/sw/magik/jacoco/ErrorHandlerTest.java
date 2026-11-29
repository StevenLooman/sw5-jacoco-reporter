package nl.ramsolutions.sw.magik.jacoco;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayOutputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.NoSuchFileException;
import org.junit.jupiter.api.Test;

/** Tests for {@link ErrorHandler}. */
class ErrorHandlerTest {

  private static String report(final Throwable throwable) {
    final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    ErrorHandler.report(throwable, new PrintStream(buffer, true, StandardCharsets.UTF_8));
    return buffer.toString(StandardCharsets.UTF_8);
  }

  @Test
  void testIoExceptionIsReportedWithoutStackTrace() {
    final String report = ErrorHandlerTest.report(new IOException("Invalid execution data file."));

    assertThat(report).isEqualTo("Error: Invalid execution data file." + System.lineSeparator());
  }

  @Test
  void testNoSuchFileIsExplained() {
    final String report = ErrorHandlerTest.report(new NoSuchFileException("/product/libs"));

    assertThat(report).startsWith("Error: file or directory not found: /product/libs");
  }

  @Test
  void testAccessDeniedIsExplained() {
    final String report = ErrorHandlerTest.report(new AccessDeniedException("/report.xml"));

    assertThat(report).startsWith("Error: access denied: /report.xml");
  }

  @Test
  void testCausesAddingInformationAreDescribed() {
    final IOException exception =
        new IOException("Cannot write report", new NoSuchFileException("/report/dir"));

    assertThat(ErrorHandler.describe(exception))
        .isEqualTo("Cannot write report: file or directory not found: /report/dir");
  }

  @Test
  void testCausesRepeatingTheMessageAreSkipped() {
    final IOException cause = new IOException("Invalid execution data file.");
    final IOException exception =
        new IOException("Cannot read execution data from a.exec: " + cause.getMessage(), cause);

    assertThat(ErrorHandler.describe(exception))
        .isEqualTo("Cannot read execution data from a.exec: Invalid execution data file.");
  }

  @Test
  void testIoExceptionWithoutMessageIsNamed() {
    final String report = ErrorHandlerTest.report(new FileNotFoundException());

    assertThat(report).startsWith("Error: FileNotFoundException");
  }

  @Test
  void testWrappedIoExceptionIsReportedWithoutStackTrace() {
    final IllegalStateException exception =
        new IllegalStateException(new NoSuchFileException("/product/product.def"));

    final String report = ErrorHandlerTest.report(exception);

    assertThat(report)
        .isEqualTo(
            "Error: file or directory not found: /product/product.def" + System.lineSeparator());
  }

  @Test
  void testUnexpectedErrorIsReportedWithStackTrace() {
    final String report =
        ErrorHandlerTest.report(new IllegalArgumentException("Invalid package name"));

    assertThat(report)
        .contains("unexpected error, please report this")
        .contains("java.lang.IllegalArgumentException: Invalid package name")
        .contains("at nl.ramsolutions.sw.magik.jacoco.ErrorHandlerTest");
  }
}
