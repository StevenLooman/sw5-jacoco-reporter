package nl.ramsolutions.sw.magik.jacoco.helpers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import nl.ramsolutions.sw.magik.jacoco.TestData;
import org.jacoco.core.tools.ExecFileLoader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests for {@link ExecFilesLoader}. */
class ExecFilesLoaderTest {

  @TempDir private Path tempDir;

  @Test
  void testExistingFileIsNotMissing() {
    final List<File> missingFiles =
        ExecFilesLoader.findMissingFiles(List.of(TestData.JACOCO_EXEC_FILE));

    assertThat(missingFiles).isEmpty();
  }

  @Test
  void testNonExistingFilesAreMissing() {
    final File missingFile1 = TestData.PRODUCT_PATH.resolve("missing1.exec").toFile();
    final File missingFile2 = TestData.PRODUCT_PATH.resolve("missing2.exec").toFile();
    final List<File> missingFiles =
        ExecFilesLoader.findMissingFiles(
            List.of(missingFile1, TestData.JACOCO_EXEC_FILE, missingFile2));

    assertThat(missingFiles).containsExactly(missingFile1, missingFile2);
  }

  @Test
  void testDirectoryIsMissing() {
    final File directory = TestData.PRODUCT_PATH.toFile();
    final List<File> missingFiles = ExecFilesLoader.findMissingFiles(List.of(directory));

    assertThat(missingFiles).containsExactly(directory);
  }

  @Test
  void testInvalidExecFileIsReported() throws IOException {
    final File invalidFile = this.tempDir.resolve("invalid.exec").toFile();
    Files.writeString(invalidFile.toPath(), "not an exec file");

    assertThatThrownBy(() -> ExecFilesLoader.load(new ExecFileLoader(), List.of(invalidFile)))
        .isInstanceOf(IOException.class)
        .hasMessageContaining(invalidFile.toString())
        .hasMessageContaining("Invalid execution data file");
  }
}
