package frootloops.versus;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** The mod's resources as the jar has them: the committed ones, and the ones the build writes (src/datagen). */
public final class ModResources {

    private static final List<Path> ROOTS = List.of(Path.of("src/main/resources"), Path.of("build/generated/datagen"));

    private ModResources() {
    }

    /** The file at this path (e.g. assets/players-versus/items/x.json) wherever it is, or the committed path if it is nowhere. */
    public static Path find(String path) {
        return ROOTS.stream().map(root -> root.resolve(path)).filter(Files::isRegularFile).findFirst().orElse(ROOTS.getFirst().resolve(path));
    }
}
