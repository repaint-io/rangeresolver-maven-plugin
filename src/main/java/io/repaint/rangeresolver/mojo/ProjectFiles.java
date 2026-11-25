package io.repaint.rangeresolver.mojo;

import java.io.File;
import java.io.IOException;
import java.nio.file.FileVisitOption;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;

/// Finds project files below a base directory, skipping the metadata directories of version control systems.
public final class ProjectFiles {
    /// How many directories below the base directory are searched.
    public static final int MAX_DEPTH = 10;

    /// Metadata directories of well known version control systems. Their contents are never project files, and can
    /// hold stored copies of them: Git, Jujutsu, Subversion, Mercurial, Bazaar, CVS, Darcs, Pijul, Sapling, Monotone,
    /// RCS and SCCS. Perforce and Fossil keep no metadata directory in the workspace.
    public static final Set<String> VCS_DIRECTORIES =
            Set.of(".git", ".jj", ".svn", ".hg", ".bzr", "CVS", "_darcs", ".pijul", ".sl", "_MTN", "RCS", "SCCS");

    private ProjectFiles() {}

    /// Returns the regular files below `baseDir`, up to [#MAX_DEPTH] directories down, whose name matches
    /// `fileName`. Directories named in [#VCS_DIRECTORIES] are not searched.
    public static Set<File> findFiles(File baseDir, Predicate<String> fileName) throws IOException {
        Path start = baseDir.toPath();
        Set<File> found = new HashSet<>();
        Files.walkFileTree(start, EnumSet.noneOf(FileVisitOption.class), MAX_DEPTH, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                return !dir.equals(start) && isVcsDirectory(dir)
                        ? FileVisitResult.SKIP_SUBTREE
                        : FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                if (attrs.isRegularFile() && fileName.test(file.getFileName().toString())) {
                    found.add(file.toFile());
                }
                return FileVisitResult.CONTINUE;
            }
        });
        return found;
    }

    static boolean isVcsDirectory(Path dir) {
        Path name = dir.getFileName();
        return name != null && VCS_DIRECTORIES.contains(name.toString());
    }
}
