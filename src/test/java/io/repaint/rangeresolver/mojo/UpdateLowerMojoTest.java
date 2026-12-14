package io.repaint.rangeresolver.mojo;

import com.google.common.collect.HashMultimap;

import dev.zazr.collection.HashSet;
import dev.zazr.collection.List;

import io.repaint.rangeresolver.api.Bound;
import io.repaint.rangeresolver.api.Range;
import io.repaint.rangeresolver.api.RangeResolver;
import io.repaint.rangeresolver.api.ResolutionResult;
import io.repaint.rangeresolver.api.Resolve;
import io.repaint.rangeresolver.api.ResolveType;
import io.repaint.rangeresolver.api.Resolved;
import io.repaint.rangeresolver.api.ResolvedType;
import io.repaint.rangeresolver.lang.RangeResolverVisitor;

import org.junit.jupiter.api.Test;

import static dev.zazr.control.Option.none;

import static io.repaint.rangeresolver.api.ArtifactType.MAVEN;

import static org.assertj.core.api.Assertions.assertThat;

class UpdateLowerMojoTest {

    @Test
    void raisesLowerBoundsOfResolveAndDeprecateButNotBlacklist() {
        Resolve resolve = resolve("com.example:resolved", ResolveType.RESOLVE);
        Resolve deprecate = resolve("com.example:deprecated", ResolveType.DEPRECATE);
        Resolve blacklist = resolve("com.example:blacklisted", ResolveType.BLACKLIST);

        RangeResolver rangeResolver = RangeResolver.of(
                HashMultimap.create(),
                List.empty(),
                HashSet.empty(),
                HashSet.empty(),
                List.of(resolve, deprecate, blacklist),
                List.empty(),
                List.empty(),
                List.empty(),
                List.empty(),
                List.empty());

        ResolutionResult result = ResolutionResult.of(
                List.empty(),
                List.empty(),
                List.of(resolved("com.example:blacklisted", ResolvedType.BLACKLISTED)),
                List.of(resolved("com.example:deprecated", ResolvedType.DEPRECATED)),
                List.of(resolved("com.example:resolved", ResolvedType.RESOLVED)),
                List.empty());

        RangeResolver updated = UpdateLowerMojo.updateLowerBounds(rangeResolver, result);

        assertThat(updated.resolves().map(r -> r.key() + ":" + r.range().asVersionRange()))
                .containsExactly(
                        "com.example:resolved:[1.2.0,2.0.0)",
                        "com.example:deprecated:[1.2.0,2.0.0)",
                        "com.example:blacklisted:[1.0.0,2.0.0)");
    }

    private static Resolve resolve(String key, ResolveType type) {
        String[] parts = key.split(":");
        return Resolve.of(
                "",
                parts[0],
                parts[1],
                "",
                "jar",
                Bound.HIGHEST,
                Range.excludingUpper("1.0.0", "2.0.0"),
                type,
                RangeResolverVisitor.FILTER_SNAPSHOTS,
                "",
                "default");
    }

    private static Resolved resolved(String key, ResolvedType type) {
        String[] parts = key.split(":");
        return Resolved.of(
                "", MAVEN, parts[0], parts[1], "1.2.0", none(), "", Range.excludingUpper("1.0.0", "1.2.0"), type);
    }
}
