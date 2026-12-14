package io.repaint.rangeresolver.mojo;

import io.repaint.rangeresolver.api.RangeResolver;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;

import static io.repaint.rangeresolver.lang.RangeResolverProcessor.parseRangeResolver;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class UpdateLowerMojoTest {

    @Test
    void raisesLowerBoundsToRecordedVersions() {
        RangeResolver updated = UpdateLowerMojo.updateLowerBounds(parse(
                "resolve highest com.example:resolved:[1.0.0,2.0.0);",
                "resolve highest com.example:locked:[1.0.0,2.0.0);",
                "deprecate highest com.example:deprecated:[1.0.0,2.0.0);",
                "resolve highest com.example:unrecorded:[1.0.0,2.0.0);",
                "resolved com.example:resolved:1.2.0;",
                "locked com.example:locked:1.3.0;",
                "deprecated com.example:deprecated:1.4.0;"));

        assertThat(ranges(updated))
                .containsExactlyInAnyOrder(
                        "com.example:resolved:[1.2.0,2.0.0)",
                        "com.example:locked:[1.3.0,2.0.0)",
                        "com.example:deprecated:[1.4.0,2.0.0)",
                        "com.example:unrecorded:[1.0.0,2.0.0)");
    }

    @Test
    void blacklistSharingAnArtifactWithAResolveIsLeftAlone() {
        RangeResolver updated = UpdateLowerMojo.updateLowerBounds(parse(
                "resolve highest com.example:a:[1.0.0,2.0.0);",
                "blacklist highest com.example:a:[1.0.0,1.1.0);",
                "locked com.example:a:1.2.0;"));

        assertThat(updated.resolves().map(r -> r.range().asVersionRange()).asJava())
                .containsExactlyInAnyOrder("[1.2.0,2.0.0)", "[1.0.0,1.1.0)");
    }

    @Test
    void resolvedRecordTakesPrecedenceOverLocked() {
        RangeResolver updated = UpdateLowerMojo.updateLowerBounds(parse(
                "resolve highest com.example:a:[1.0.0,2.0.0);",
                "locked com.example:a:1.2.0;",
                "resolved com.example:a:1.5.0;"));

        assertThat(ranges(updated)).containsExactly("com.example:a:[1.5.0,2.0.0)");
    }

    @Test
    void aRecordOutsideTheRangeNamesTheArtifact() {
        RangeResolver rangeResolver =
                parse("resolve highest com.example:a:[1.0.0,1.1.0);", "locked com.example:a:1.2.0;");

        assertThatIllegalArgumentException()
                .isThrownBy(() -> UpdateLowerMojo.updateLowerBounds(rangeResolver))
                .withMessageStartingWith("Unable to resolve: com.example:a");
    }

    private static java.util.List<String> ranges(RangeResolver rangeResolver) {
        return rangeResolver
                .resolves()
                .map(r -> r.key() + ":" + r.range().asVersionRange())
                .asJava();
    }

    private static RangeResolver parse(String... statements) {
        try {
            return parseRangeResolver("test.deps", Reader.of(String.join("\n", statements)), "", "");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
