package io.repaint.rangeresolver.mojo;

import dev.zazr.control.Option;

import org.apache.maven.project.MavenProject;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The {@code groupId:artifactId} pair from a Maven coordinate such as {@code groupId:artifactId[:version[:...]]}. Any
 * trailing segments (version, type, classifier) are ignored.
 */
public record ArtifactGroup(String groupId, String artifactId) {
    private static final String KEY_FORMAT = "%s:%s";
    private static final Pattern COORDINATE = Pattern.compile("^([^:\\s]+):([^:\\s]+)(?::.*)?$");

    public static ArtifactGroup of(String groupId, String artifactId) {
        return new ArtifactGroup(groupId, artifactId);
    }

    /** Parses the leading {@code groupId:artifactId} from a coordinate, or none if it has fewer than two parts. */
    public static Option<ArtifactGroup> parse(String coordinate) {
        Matcher matcher = COORDINATE.matcher(coordinate.trim());
        return matcher.matches() ? Option.some(of(matcher.group(1), matcher.group(2))) : Option.none();
    }

    /** As {@link #parse(String)}, but throws if the coordinate has no {@code groupId:artifactId}. */
    public static ArtifactGroup parseOrThrow(String coordinate) {
        return parse(coordinate)
                .getOrElseThrow(() ->
                        new IllegalArgumentException("Expected groupId:artifactId but found '" + coordinate + "'"));
    }

    /** The {@code groupId:artifactId} key for a Maven project. */
    public static String keyFor(MavenProject mavenProject) {
        return keyFor(mavenProject.getGroupId(), mavenProject.getArtifactId());
    }

    /** The {@code groupId:artifactId} key for the given coordinates. */
    public static String keyFor(String groupId, String artifactId) {
        return KEY_FORMAT.formatted(groupId, artifactId);
    }

    /** The {@code groupId:artifactId} key used to look up resolved artifacts. */
    public String key() {
        return keyFor(groupId, artifactId);
    }
}
