package frootloops.versus.datagen;

import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

/**
 * The mod's screen effects, made of vanilla's own post shaders. Both start by draining colour (post/color_convolve):
 * each colour is mixed with the grey of the three, so the brightness stays as it was. The shaders then multiply what
 * colour is left (by 1.8, and post/bits by 1.5 more), so what is kept is divided by that first.
 * <p>
 * blight_1 to _20: the world greying as Blight whitens the hearts, a twentieth more each (client PaleSight eases between
 * them). watchling_1 to _16: the screen breaking up under a watchling's stare, a sixteenth more each: the colour drains
 * to a fifth, and through the creeper's view (post/bits) the pixels grow from 1 to 8 of the screen's and the shades fall
 * from 64 to 6. The static itself is the HUD's (WatchlingStatic).
 */
public record VersusPostEffects(FabricPackOutput output) implements DataProvider {
    private static final double[] GREY = {0.3, 0.59, 0.11};
    private static final int BLIGHT_STEPS = 20, WATCHLING_STEPS = 16;

    @Override
    public String getName() {
        return "Players Versus post effects";
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> written = new ArrayList<>();
        for (int step = 1; step <= BLIGHT_STEPS; step++) {
            written.add(write(cache, "blight_" + step, (1 - (double) step / BLIGHT_STEPS) / 1.8, "blit",
                    "\"BlitConfig\": [{\"name\": \"ColorModulate\", \"type\": \"vec4\", \"value\": [1.0, 1.0, 1.0, 1.0]}]"));
        }
        for (int step = 1; step <= WATCHLING_STEPS; step++) {
            double strength = (double) step / WATCHLING_STEPS;
            written.add(write(cache, "watchling_" + step, (1 - 0.8 * strength) / 2.7, "bits", String.format(Locale.ROOT,
                    "\"BitsConfig\": [{\"name\": \"Resolution\", \"type\": \"float\", \"value\": %.2f}, {\"name\": \"MosaicSize\", \"type\": \"float\", \"value\": %.3f}]",
                    64 * Math.pow(6 / 64.0, strength), 1 + 7 * Math.pow(strength, 1.5))));
        }
        return CompletableFuture.allOf(written.toArray(CompletableFuture[]::new));
    }

    /** Two passes: the colour drained to this share of itself, then the second shader back to the screen. */
    private CompletableFuture<?> write(CachedOutput cache, String name, double colour, String shader, String uniforms) {
        return DataProvider.saveStable(cache, JsonParser.parseString("""
                {"targets": {"swap": {}}, "passes": [
                {"vertex_shader": "minecraft:core/screentriangle", "fragment_shader": "minecraft:post/color_convolve",
                "inputs": [{"sampler_name": "In", "target": "minecraft:main"}], "output": "swap", "uniforms": {"ColorConfig": [%s, %s, %s]}},
                {"vertex_shader": "minecraft:core/screentriangle", "fragment_shader": "minecraft:post/%s",
                "inputs": [{"sampler_name": "In", "target": "swap"}], "output": "minecraft:main", "uniforms": {%s}}]}"""
                .formatted(row("Red", 0, colour), row("Green", 1, colour), row("Blue", 2, colour), shader, uniforms)),
                this.output.createPathProvider(PackOutput.Target.RESOURCE_PACK, "post_effect").json(VersusRecipes.id("pv:" + name)));
    }

    private static String row(String name, int own, double colour) {
        double[] mix = new double[3];
        for (int i = 0; i < 3; i++) mix[i] = (1 - colour) * GREY[i] + (i == own ? colour : 0);
        return String.format(Locale.ROOT, "{\"name\": \"%sMatrix\", \"type\": \"vec3\", \"value\": [%.5f, %.5f, %.5f]}", name, mix[0], mix[1], mix[2]);
    }
}
