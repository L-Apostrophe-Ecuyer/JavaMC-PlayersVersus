#!/usr/bin/env python3
"""Draws the cypress leaves: run from the repository root with vanilla's extracted assets.

    python3 tools/cypress.py <vanilla>     (<vanilla> holds assets/minecraft, from the game's jars)

Cypress leaves are the cypress's lighter leaves, its highlights among its spruce leaves (CypressFoliagePlacer): spruce
leaves' texture given azalea leaves' colours, shade for shade (the darkest of spruce's greys takes azalea's darkest
green, the lightest its lightest), untinted, so they're the same yellow-green in every biome, and mipmapped as spruce
leaves are (their texture's metadata: dark_cutout, so fast leaves, drawn opaque, show their gaps dark).
"""
import json
import os
import sys

from PIL import Image

TEXTURE = os.path.join("src", "main", "resources", "assets", "players-versus", "textures", "block", "cypress_leaves.png")


def luminance(colour):
    r, g, b = colour[:3]
    return 0.299 * r + 0.587 * g + 0.114 * b


def recoloured(spruce, azalea):
    """Spruce's leaves, each pixel taking the azalea colour at the same rank of brightness."""
    spruce, azalea = spruce.convert("RGBA"), azalea.convert("RGBA")
    shades = sorted({luminance(spruce.getpixel((x, y))) for y in range(16) for x in range(16) if spruce.getpixel((x, y))[3] > 0})
    greens = sorted((azalea.getpixel((x, y)) for y in range(16) for x in range(16) if azalea.getpixel((x, y))[3] > 0), key=luminance)
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            pixel = spruce.getpixel((x, y))
            if pixel[3] == 0:
                continue
            rank = shades.index(luminance(pixel)) / max(1, len(shades) - 1)
            r, g, b, _ = greens[round(rank * (len(greens) - 1))]
            image.putpixel((x, y), (r, g, b, pixel[3]))
    return image


def main(vanilla):
    textures = os.path.join(vanilla, "assets", "minecraft", "textures", "block")
    image = recoloured(Image.open(os.path.join(textures, "spruce_leaves.png")), Image.open(os.path.join(textures, "azalea_leaves.png")))
    image.save(TEXTURE)
    with open(os.path.join(textures, "spruce_leaves.png.mcmeta")) as read, open(TEXTURE + ".mcmeta", "w", newline="\n") as written:
        json.dump(json.load(read), written, indent=2)
        written.write("\n")


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    main(sys.argv[1])
