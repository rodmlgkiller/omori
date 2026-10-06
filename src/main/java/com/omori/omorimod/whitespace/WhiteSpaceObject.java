package com.omori.omorimod.whitespace;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The things in OMORI's WHITE SPACE (OmoriSource map 87), each a block drawn as its OMORI picture: a cut-out with a
 * little thickness (both faces drawn, like Minecraft's items), posed on the block's floor (see {@link Pose}) and facing
 * the way it was placed. Where the picture is in its sheet, how it animates and how big it is in the world.
 */
public enum WhiteSpaceObject {
    /**
     * DW_OBJECTS_WSNB character 0, facing down; its screen flickers (step animation, move speed 4: 250 ms). Opened on
     * the floor: its keyboard lying flat, its screen standing up behind it.
     */
    LAPTOP("laptop", Sheet.OBJECTS, Pose.LAPTOP, 0, 0, 0, 250, 3.5, 0, 5, 12.5, 6, 11, true),
    /** Character 2 facing left (as MEWO sits in WHITE SPACE), step animation at move speed 3: 300 ms. */
    MEWO("mewo", Sheet.OBJECTS, Pose.STANDING, 2, 1, 1, 300, 1, 0, 6, 15, 12, 10, true),
    /** Lying on the floor. */
    SKETCHBOOK("sketchbook", Sheet.OBJECTS, Pose.LYING, 5, 0, 1, 0, 3.5, 0, 3.25, 12.5, 1, 12.75, true),
    /** A real box, made after its sprite (textures/whitespace/tissue_box.png), the tissue sticking out of its slot. */
    TISSUE_BOX("tissue_box", Sheet.TISSUE_BOX, Pose.BOX, 0, 0, 0, 0, 3.5, 0, 5.5, 12.5, 7, 10.5, true),
    /**
     * Character 7, hanging from its string; it glows (step animation, move speed 1: 400 ms). Turned towards the
     * camera, as OMORI draws everything.
     */
    LIGHTBULB("lightbulb", Sheet.OBJECTS, Pose.FACING_CAMERA, 7, 0, 1, 400, 5, 0, 6, 11, 12, 10, false),
    /**
     * The white door OMORI shows when it is used (picture ws_door), two blocks high: the WHITE DOOR's top half is
     * WhiteDoorTopBlock.
     */
    WHITE_DOOR("white_door", Sheet.DOOR, Pose.STANDING, 0, 0, 0, 0, 2.8, 0, 7, 13.2, 16, 9, true),
    /**
     * The SHINY KNIFE lying where it fell (map 87's event 8, DW_OBJECTS_WSNB character 4), until OMORI picks it up: see
     * WhiteSpaceStory. Not a block anyone places (no item).
     */
    KNIFE("white_space_knife", Sheet.OBJECTS, Pose.LYING, 4, 0, 1, 0, 3, 0, 3, 13, 1, 13, false);

    /** How the picture is set in the world. */
    public enum Pose {
        /** Upright, facing the block's way. */
        STANDING,
        /** Flat on the floor, its top away from the block's front. */
        LYING,
        /** The laptop's L: the keyboard (picture rows 21 to 30) flat, the screen (rows 9 to 20) up behind it. */
        LAPTOP,
        /** The TISSUE BOX: a long box, 18 x 9 x 10 of its pixels, every edge white, with its tissue on top. */
        BOX,
        /** Upright, always turned towards the camera (not solid: just a picture). */
        FACING_CAMERA
    }

    /** Where the pictures come from, and how many of their pixels make a block. */
    public enum Sheet {
        /** An RPG Maker character sheet: 4 x 2 characters of 3 frames x 4 directions, 32 px a tile (a block); 2 px thick. */
        OBJECTS("textures/whitespace/dw_objects_wsnb.png", 384, 256, 32, 32, 32, 2),
        /** ws_door, cut out of its picture: 89 x 274, two blocks high, as thick as a door (an eighth of a block). */
        DOOR("textures/whitespace/white_door.png", 89, 274, 89, 274, 137, 17),
        /** The TISSUE BOX's faces and its tissue (1 px thick), 32 px a block. */
        TISSUE_BOX("textures/whitespace/tissue_box.png", 32, 32, 32, 32, 32, 1);

        public final String texture;
        public final int width, height, frameWidth, frameHeight;
        public final float pixelsPerBlock;
        /** How thick it is, in its own pixels. */
        public final float depthPixels;

        Sheet(String texture, int width, int height, int frameWidth, int frameHeight, float pixelsPerBlock, float depthPixels) {
            this.texture = texture;
            this.width = width;
            this.height = height;
            this.frameWidth = frameWidth;
            this.frameHeight = frameHeight;
            this.pixelsPerBlock = pixelsPerBlock;
            this.depthPixels = depthPixels;
        }
    }

    private final String id;
    private final Sheet sheet;
    private final Pose pose;
    private final int character, row, pattern, frameMillis;
    /** Its shape facing north or south, and turned for east or west. */
    private final VoxelShape shapeNorthSouth, shapeEastWest;
    private final boolean solid;

    WhiteSpaceObject(String id, Sheet sheet, Pose pose, int character, int row, int pattern, int frameMillis,
                     double x0, double y0, double z0, double x1, double y1, double z1, boolean solid) {
        this.id = id;
        this.sheet = sheet;
        this.pose = pose;
        this.character = character;
        this.row = row;
        this.pattern = pattern;
        this.frameMillis = frameMillis;
        this.shapeNorthSouth = Block.box(x0, y0, z0, x1, y1, z1);
        this.shapeEastWest = Block.box(z0, y0, x0, z1, y1, x1);
        this.solid = solid;
    }

    public String id() {
        return id;
    }

    public Pose pose() {
        return pose;
    }

    public Sheet sheet() {
        return sheet;
    }

    public VoxelShape shape(Direction facing) {
        return facing.getAxis() == Direction.Axis.X ? shapeEastWest : shapeNorthSouth;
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
