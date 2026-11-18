package io.repaint.rangeresolver.mojo;

import dev.zazr.control.Option;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class ArtifactGroupTest {
    @ParameterizedTest
    @CsvSource({
        "org.example:lib,                    org.example, lib",
        "org.example:lib:1.0,                org.example, lib",
        "org.example:lib:jar:tests:[1.0;2),  org.example, lib",
        "'  org.example:lib  ',              org.example, lib",
        "*:*,                                *,           *",
        "org.example:*,                      org.example, *"
    })
    public void parsesGroupAndArtifact(String coordinate, String groupId, String artifactId) {
        assertThat(ArtifactGroup.parse(coordinate)).isEqualTo(Option.some(new ArtifactGroup(groupId, artifactId)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "org.example", "org.example:", ":lib", "::"})
    public void rejectsCoordinatesWithoutGroupAndArtifact(String coordinate) {
        assertThat(ArtifactGroup.parse(coordinate)).isEqualTo(Option.none());
        assertThatThrownBy(() -> ArtifactGroup.parseOrThrow(coordinate)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    public void formatsKey() {
        assertThat(new ArtifactGroup("org.example", "lib").key()).isEqualTo("org.example:lib");
    }
}
