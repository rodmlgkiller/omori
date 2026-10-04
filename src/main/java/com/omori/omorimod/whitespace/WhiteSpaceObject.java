package com.omori.omorimod.whitespace;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The things in OMORI's WHITE SPACE (OmoriSource map 87), each a block drawn as its OMORI sprite (32 px = 1 block,
 * turned towards the camera): where it is in the sprite sheet, how it animates and how big it is in the world.
 */
public enum WhiteSpaceObject {
    /** DW_OBJECTS_WSNB character 0, facing down; its screen flickers (step animation, move speed 4: 250 ms). */
    LAPTOP("laptop", Sheet.OBJECTS, 0, 0, 0, 250, Block.box(2, 0, 2, 14, 12, 14), true),
    /** Character 2 facing left (as MEWO sits in WHITE SPACE), step animation at move speed 3: 300 ms. */
    MEWO("mewo", Sheet.OBJECTS, 2, 1, 1, 300, Block.box(2, 0, 2, 14, 12, 14), true),
    SKETCHBOOK("sketchbook", Sheet.OBJECTS, 5, 0, 1, 0, Block.box(3, 0, 3, 13, 10, 13), true),
    TISSUE_BOX("tissue_box", Sheet.OBJECTS, 5, 0, 0, 0, Block.box(3, 0, 3, 13, 10, 13), true),
    /** Character 7, hanging from its string; it glows (step animation, move speed 1: 400 ms). */
    LIGHTBULB("lightbulb", Sheet.OBJECTS, 7, 0, 1, 400, Block.box(5, 0, 5, 11, 12, 11), false),
    /** !OBJ_DW_DOORS character 0: the closed white door, two blocks high (see WhiteDoorTopBlock). */
    WHITE_DOOR("white_door", Sheet.DOORS, 0, 0, 0, 0, Block.box(0, 0, 7, 16, 16, 9), true);

    /** An RPG Maker character sheet: 4 x 2 characters of 3 frames x 4 directions. */
    public enum Sheet {
        OBJECTS("textures/whitespace/dw_objects_wsnb.png", 384, 256, 32, 32),
        DOORS("textures/whitespace/doors.png", 384, 512, 32, 64);

        public final String texture;
        public final int width, height, frameWidth, frameHeight;

        Sheet(String texture, int width, int height, int frameWidth, int frameHeight) {
            this.texture = texture;
            this.width = width;
            this.height = height;
            this.frameWidth = frameWidth;
            this.frameHeight = frameHeight;
        }
    }

    private final String id;
    private final Sheet sheet;
    private final int character, row, pattern, frameMillis;
    private final VoxelShape shape;
    private final boolean solid;

    WhiteSpaceObject(String id, Sheet sheet, int character, int row, int pattern, int frameMillis, VoxelShape shape, boolean solid) {
        this.id = id;
        this.sheet = sheet;
        this.character = character;
        this.row = row;
        this.pattern = pattern;
        this.frameMillis = frameMillis;
        this.shape = shape;
        this.solid = solid;
    }

    public String id() {
        return id;
    }

    public Sheet sheet() {
        return sheet;
    }

    public VoxelShape shape() {
        return shape;
    }

    /** Whether it can be walked through (the LIGHTBULB hangs in the air). */
    public boolean solid() {
        return solid;
    }

    /** Whether it steps through its frames (RPG Maker "stepping": 0, 1, 2, 1). */
    public boolean animated() {
        return frameMillis > 0;
    }

    /** Top-left pixel of the frame shown at {@code millis}. */
    public int[] frame(long millis) {
        int shown = animated() ? new int[]{0, 1, 2, 1}[(int) (millis / frameMillis % 4)] : pattern;
        int x = ((character % 4) * 3 + shown) * sheet.frameWidth;
        int y = ((character / 4) * 4 + row) * sheet.frameHeight;
        return new int[]{x, y};
    }
}
