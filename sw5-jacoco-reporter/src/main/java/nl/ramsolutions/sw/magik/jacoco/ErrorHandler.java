package nl.ramsolutions.sw.magik.jacoco;

import edu.umd.cs.findbugs.annotations.CheckForNull;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.AccessDeniedException;
import java.nio.file.NoSuchFileException;

/**
 * Reports errors which end the program to the user.
 *
 * <p>An I/O error, such as an unreadable {@literal jacoco.exec} file or a missing product, is
 * caused by the input or the environment. Its message is shown, without a stack trace. Any other
 * error is a bug, its stack trace is shown so it can be reported.
 */
final class ErrorHandler implements Thread.UncaughtExceptionHandler {

  private static final String ISSUES_URL =
      "https://github.com/StevenLooman/sw5-jacoco-reporter/issues";

  @Override
  @SuppressFBWarnings(value = "DM_EXIT", justification = "Ends the command line tool on an error.")
  public void uncaughtException(final Thread thread, final Throwable throwable) {
    ErrorHandler.report(throwable, System.err);

    System.exit(-1);
  }

  /**
   * Report an error.
   *
   * @param throwable Error to report.
   * @param err Stream to report to.
   */
  static void report(final Throwable throwable, final PrintStream err) {
    final IOException ioException = ErrorHandler.findIoException(throwable);
    if (ioException != null) {
      err.println("Error: " + ErrorHandler.describe(ioException));
      return;
    }

    err.println("Error: unexpected error, please report this at " + ISSUES_URL);
    throwable.printStackTrace(err);
  }

  /**
   * Find the first {@link IOException} in the chain of causes.
   *
   * @param throwable Error to search.
   * @return First {@link IOException}, or {@code null} if there is none.
   */
  @CheckForNull
  private static IOException findIoException(final Throwable throwable) {
    for (Throwable current = throwable; current != null; current = current.getCause()) {
      if (current instanceof IOException ioException) {
        return ioException;
      }
    }
    return null;
  }

  /**
   * Describe an error, including the causes which add information.
   *
   * @param throwable Error to describe.
   * @return Description of the error.
   */
  static String describe(final Throwable throwable) {
    final StringBuilder description = new StringBuilder(ErrorHandler.describeOne(throwable));
    for (Throwable cause = throwable.getCause(); cause != null; cause = cause.getCause()) {
      final String causeDescription = ErrorHandler.describeOne(cause);
      if (description.indexOf(causeDescription) == -1) {
        description.append(": ").append(causeDescription);
      }
    }
    return description.toString();
  }

  private static String describeOne(final Throwable throwable) {
    if (throwable instanceof NoSuchFileException exception) {
      return "file or directory not found: " + exception.getFile();
    }
    if (throwable instanceof AccessDeniedException exception) {
      return "access denied: " + exception.getFile();
    }
    final String message = throwable.getMessage();
    return message != null ? message : throwable.getClass().getSimpleName();
  }
}
