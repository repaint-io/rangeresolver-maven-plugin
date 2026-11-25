package io.repaint.rangeresolver.mojo;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static io.repaint.rangeresolver.mojo.ProjectFiles.findFiles;

import static org.assertj.core.api.Assertions.assertThat;

class ProjectFilesTest {
    @TempDir
    Path root;

    @Test
    void findsMatchingFilesInSubdirectories() throws IOException {
        Path rootPom = Files.createFile(root.resolve("pom.xml"));
        Path module = Files.createDirectories(root.resolve("core").resolve("agreement"));
        Path modulePom = Files.createFile(module.resolve("pom.xml"));
        Files.createFile(module.resolve("other.xml"));

        assertThat(findFiles(root.toFile(), "pom.xml"::equals))
                .containsExactlyInAnyOrder(rootPom.toFile(), modulePom.toFile());
    }

    @ParameterizedTest
    @ValueSource(
            strings = {".git", ".jj", ".svn", ".hg", ".bzr", "CVS", "_darcs", ".pijul", ".sl", "_MTN", "RCS", "SCCS"})
    void skipsVersionControlDirectories(String vcsDir) throws IOException {
        Path rootPom = Files.createFile(root.resolve("pom.xml"));
        Path nested = Files.createDirectories(root.resolve(vcsDir).resolve("store"));
        Files.createFile(root.resolve(vcsDir).resolve("pom.xml"));
        Files.createFile(nested.resolve("pom.xml"));

        assertThat(findFiles(root.toFile(), "pom.xml"::equals)).containsExactly(rootPom.toFile());
    }

    @Test
    void skipsVersionControlDirectoriesInModules() throws IOException {
        Path module = Files.createDirectories(root.resolve("core"));
        Path modulePom = Files.createFile(module.resolve("pom.xml"));
        Files.createFile(Files.createDirectories(module.resolve(".git")).resolve("pom.xml"));

        assertThat(findFiles(root.toFile(), "pom.xml"::equals)).containsExactly(modulePom.toFile());
    }

    @Test
    void skipsJujutsuRunWorkingCopies() throws IOException {
        Path rootPom = Files.createFile(root.resolve("pom.xml"));
        Path workingCopy = Files.createDirectories(root.resolve(".jj/run/default/1/working_copy"));
        Files.createFile(workingCopy.resolve("pom.xml"));
        Files.createFile(workingCopy.resolve("Dockerfile"));

        assertThat(findFiles(root.toFile(), "pom.xml"::equals)).containsExactly(rootPom.toFile());
        assertThat(findFiles(root.toFile(), name -> name.startsWith("Dockerfile")))
                .isEmpty();
    }

    @Test
    void searchesBuildStartedInsideJujutsuRunWorkingCopy() throws IOException {
        Path workingCopy = Files.createDirectories(root.resolve(".jj/run/default/1/working_copy"));
        Path pom = Files.createFile(workingCopy.resolve("pom.xml"));
        Path modulePom = Files.createFile(
                Files.createDirectories(workingCopy.resolve("core")).resolve("pom.xml"));

        assertThat(findFiles(workingCopy.toFile(), "pom.xml"::equals))
                .containsExactlyInAnyOrder(pom.toFile(), modulePom.toFile());
    }

    @Test
    void searchesBaseDirectoryEvenWhenNamedLikeVersionControl() throws IOException {
        Path base = Files.createDirectories(root.resolve(".git"));
        Path pom = Files.createFile(base.resolve("pom.xml"));

        assertThat(findFiles(base.toFile(), "pom.xml"::equals)).containsExactly(pom.toFile());
    }
}
