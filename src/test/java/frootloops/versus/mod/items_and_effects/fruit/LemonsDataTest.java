package frootloops.versus.mod.items_and_effects.fruit;

import frootloops.versus.ModResources;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Lemons without lemon plants: the two-block lemon trees (the owner: "it's the two block lemon trees that are ugly"),
 * their sapling and pot, the Tuscan grove's orchards and the full lemon trees of earlier versions are all gone, nothing
 * of them left in the assets or data, not even a name; the lemon (the food) and Sour stay.
 */
class LemonsDataTest {

    private static final List<String> GONE = List.of("lemon_bush", "lemon_sapling", "lemon_leaves", "lemon_orchards");

    @Test
    void theLemonPlantsAreGone() throws IOException {
        List<String> leftOver = new ArrayList<>();
        for (Path root : ModResources.ROOTS) try (Stream<Path> files = Files.walk(root)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                String name = file.getFileName().toString();
                if (GONE.stream().anyMatch(name::contains)) leftOver.add(file.toString());
                else if (name.endsWith(".json")) {
                    String text = Files.readString(file);
                    for (String gone : GONE) if (text.contains(gone)) leftOver.add(file + " (" + gone + ")");
                }
            }
        }
        assertTrue(leftOver.isEmpty(), leftOver.size() + " files still hold lemon plants: " + leftOver.subList(0, Math.min(8, leftOver.size())));
    }

    @Test
    void theLemonAndSourStay() throws IOException {
        for (String file : List.of("items/lemon.json", "textures/item/lemon.png", "textures/mob_effect/sour.png")) {
            assertTrue(Files.exists(ModResources.find("assets/players-versus/" + file)), file + " is gone");
        }
        assertTrue(Files.readString(ModResources.find("assets/players-versus/lang/en_us.json")).contains("\"item.players-versus.lemon\""), "the lemon has no name");
    }
}
