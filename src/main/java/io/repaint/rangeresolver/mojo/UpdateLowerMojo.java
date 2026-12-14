package io.repaint.rangeresolver.mojo;

import dev.zazr.collection.List;
import dev.zazr.collection.Map;

import io.repaint.rangeresolver.api.RangeResolver;
import io.repaint.rangeresolver.api.Resolve;
import io.repaint.rangeresolver.api.Resolved;

import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugins.annotations.LifecyclePhase;
import org.apache.maven.plugins.annotations.Mojo;

import java.io.File;
import java.nio.file.Files;

import static io.repaint.rangeresolver.api.ResolveType.BLACKLIST;
import static io.repaint.rangeresolver.lang.RangeResolverProcessor.parseRangeResolver;
import static io.repaint.rangeresolver.lang.RepositoryWriter.writeRangeResolveSource;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.function.UnaryOperator.identity;

@Mojo(name = "update-lower-bounds", defaultPhase = LifecyclePhase.INITIALIZE, inheritByDefault = false)
public class UpdateLowerMojo extends AbstractRangeResolverMojo {

    @Override
    public void execute() throws MojoExecutionException {
        if (project.isExecutionRoot()) {
            File deps = resolveDepsFile();
            if (deps.exists()) {
                getLog().info("Updating lower bounds...");
                try {
                    String resolutionSource = gav(project).replaceAll("-SNAPSHOT", "");
                    RangeResolver rangeResolver = parseRangeResolver(
                            resolutionSource,
                            Files.newBufferedReader(deps.toPath(), UTF_8),
                            allowUnlocked,
                            allowSnapshots);

                    RangeResolver updated = updateLowerBounds(rangeResolver);

                    writeRangeResolveSource(updated, Files.newBufferedWriter(deps.toPath(), UTF_8));
                    commitChangesToDependencies("Updated lower bounds of ranges.", deps);
                } catch (Exception e) {
                    throw new MojoExecutionException(e.getMessage(), e);
                }
            } else {
                getLog().warn("Skipping lower bound range updating - deps file is missing.");
            }
        }
    }

    /// Raises the lower bound of each `resolve`, `override` and `deprecate` statement to the version its
    /// `resolved`, `locked` or `deprecated` record holds. Nothing is resolved, so no repository is contacted.
    /// A `resolved` record takes precedence over a `locked` one, as it is the newer. `blacklist` statements are
    /// left alone, as raising their lower bound would stop older versions being blacklisted.
    static RangeResolver updateLowerBounds(RangeResolver rangeResolver) {
        Map<String, Resolved> recorded = List.<Resolved>empty()
                .appendAll(rangeResolver.locked())
                .appendAll(rangeResolver.deprecated())
                .appendAll(rangeResolver.resolved())
                .toMap(Resolved::key, identity());

        return rangeResolver.withResolves(rangeResolver
                .resolves()
                .map(res -> res.resolveType() == BLACKLIST
                        ? res
                        : recorded.get(res.key())
                                .map(record -> updateLowerBound(res, record.version()))
                                .getOrElse(res)));
    }

    private static Resolve updateLowerBound(Resolve res, String version) {
        try {
            return res.withRange(res.range().withLower(version));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unable to resolve: %s - %s".formatted(res.key(), e.getMessage()), e);
        }
    }
}
