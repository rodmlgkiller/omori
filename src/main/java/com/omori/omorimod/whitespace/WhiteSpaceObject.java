package com.omori.omorimod.whitespace;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The things of OMORI's places, each a block drawn as its OMORI picture: a cut-out with a little thickness (both
 * faces drawn, like Minecraft's items), posed on the block's floor (see {@link Pose}) and facing the way it was
 * placed. Where the picture is in its sheet, how it animates, how big it is in the world, and where it belongs
 * (WHITE SPACE, map 87; NEIGHBOR'S ROOM, map 88: see neighbors/NeighborsRoom).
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
    KNIFE("white_space_knife", Sheet.OBJECTS, Pose.LYING, 4, 0, 1, 0, 3, 0, 3, 13, 1, 13, false),
    /**
     * BLACK SPACE's BLACK KEY lying in OMORI's room (map 264's event 39: DW_OBJECTS_WSNB character 5 facing left, its
     * glow stepping), turned to the camera: taken, a black door opens (blackspace/BlackSpace). No item.
     */
    BLACK_KEY("black_key", Place.BLACK_SPACE, Sheet.OBJECTS, Pose.FACING_CAMERA, characterCells(5, 1, -1), true, 250,
            0, 0, 0, 4, 0, 4, 12, 13, 12, false),

    // NEIGHBOR'S ROOM (map 88), its pictures in textures/neighbors/objects.png (a row each, see NrAssets).

    /** DW_NEIGHBOURSROOM character 0: the photo between its candles, flickering. */
    NR_PHOTO("nr_photo", Sheet.NR_OBJECTS, Pose.STANDING, row(0, 3), true, 300, 0, 0, 0, 4, 0, 6, 12, 10, 10, true),
    /** Character 1, its screen rolling. */
    NR_TV("nr_tv", Sheet.NR_OBJECTS, Pose.STANDING, row(1, 3), true, 200, 0, 0, 0, 1, 0, 5, 15, 16, 12, true),
    /** Character 2: SNAKE, swaying, on the stairs (on the back half of its step). */
    NR_SNAKE("nr_snake", Sheet.NR_OBJECTS, Pose.STANDING, row(2, 3), true, 250, 0, 0, -0.25F, 3, 0, 6, 13, 16, 10, true),
    NR_BLENDER("nr_blender", Sheet.NR_OBJECTS, Pose.STANDING, row(3, 1), false, 0, 0, 0, 0, 4, 0, 6, 12, 14, 10, true),
    /** Character 4: the toaster; making TOAST plays its drawings (see the renderer) and leaves the TOAST in it. */
    NR_TOASTER("nr_toaster", Sheet.NR_OBJECTS, Pose.STANDING, row(4, 1), false, 0, 0, 0, 0, 2, 0, 5, 14, 9, 11, true),
    /**
     * Character 6: the TENTACLE, one of ABBI's (event 20; abyss/AbbiPools: this one and those in the Vast Forest, what
     * they say and bring): its pool flat on the floor, 2 x 2 blocks, stepping through its drawings as OMORI's does (step
     * animation at move speed 1: 400 ms), and the TENTACLE standing in it, turned to the camera (client/PoolTentacle).
     */
    NR_TENTACLE("nr_tentacle", Sheet.NR_DECOR, Pose.TENTACLE, row(8, 3), true, 400, 0, 0, 0, 2, 0, 4, 14, 21, 12, true),
    NR_HEAD("nr_head", Sheet.NR_OBJECTS, Pose.STANDING, cell(6, 0), false, 0, 0, 0, 0, 0, 0, 6, 16, 10, 10, true),
    NR_PRESENT("nr_present", Sheet.NR_OBJECTS, Pose.STANDING, cell(6, 1), false, 0, 0, 0, 0, 4, 0, 6, 12, 10, 10, true),
    NR_BASEBALL("nr_baseball", Sheet.NR_OBJECTS, Pose.LYING, cell(6, 2), false, 0, 0, 0, 0, 1, 0, 1, 15, 1, 15, false),
    NR_FLOWER("nr_flower", Sheet.NR_OBJECTS, Pose.STANDING, cell(6, 5), false, 0, 0, 0, 0, 4, 0, 6, 12, 14, 10, false),
    NR_POT_PLANT("nr_pot_plant", Sheet.NR_OBJECTS, Pose.STANDING, cell(6, 6), false, 0, 0, 0, 0, 2, 0, 6, 14, 16, 10, true),
    /** The single bean on its plate, on the table. */
    NR_BEAN("nr_bean", Sheet.NR_OBJECTS, Pose.LYING, cell(6, 7), false, 0, 0, 0, 0, 3, 0, 3, 13, 1, 13, false),
    /** The clock on the wall. */
    NR_CLOCK("nr_clock", Sheet.NR_DECOR, Pose.ON_WALL, row(7, 1), false, 0, 0.5F, 0, 0, 0, 0, 0, 0, 0, 0, false),
    /** The tree in the corner (tileset, 4 x 4 tiles): only its trunk is in the way. */
    NR_TREE("nr_tree", Sheet.NR_TREE, Pose.STANDING, cell(0, 0), false, 0, 0.5F, 0, 0, 5, 0, 5, 11, 16, 11, true),
    /** The leaves over the wall. */
    NR_LEAVES("nr_leaves", Sheet.NR_LEAVES, Pose.STANDING, cell(0, 0), false, 0, 0.5F, 0, -0.2F, 0, 0, 0, 0, 0, 0, false),
    /** The door at the top of the stairs. */
    NR_TOP_DOOR("nr_top_door", Sheet.NR_TOP_DOOR, Pose.STANDING, cell(0, 0), false, 0, 0.5F, 0, 0.3F, 0, 0, 0, 16, 16, 16, true),
    /** The stairs' white posts with their lamps (two at the bottom, two at the top). */
    NR_POST("nr_post", Sheet.NR_OBJECTS, Pose.POST, cell(0, 0), false, 0, 0, 0, -0.45F, 0, 0, 0, 0, 0, 0, false),
    /**
     * The way back to WHITE SPACE at the bottom of the room: WHITE SPACE's own door (OMORI, 2D, doesn't show it), in
     * the floor's notch; its other blocks are NeighborsBlocks.EXIT_PART.
     */
    NR_EXIT_DOOR("nr_exit_door", Sheet.DOOR, Pose.STANDING, cell(0, 0), false, 0, -0.5F, 0, 0, 0, 0, 7, 16, 16, 9, true),
    /** What lies on the floor (little x's, cards, fried eggs), one picture over the whole floor. */
    NR_FLOOR_DECOR("nr_floor_decor", Sheet.NR_FLOOR, Pose.FLOOR_DECOR, cell(0, 0), false, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, false),
    /** The big yellow cat over the wall ([SF]Silent_Cat), its eyes on whoever looks (NB_CATEYES). */
    NR_CAT("nr_cat", Sheet.NR_CAT, Pose.CAT, cell(0, 0), false, 0, 0, 0, 0.55F, 0, 0, 0, 0, 0, 0, false),
    /** The table (6 x 4 blocks), drawn whole from its corner block; the rest are NeighborsBlocks.TABLE parts. */
    NR_TABLE("nr_table", Sheet.NR_OBJECTS, Pose.TABLE, cell(0, 0), false, 0, 0, 0, 0, 0, 13, 0, 16, 16, 16, true);

    /** Where a thing belongs. */
    public enum Place { WHITE_SPACE, NEIGHBORS_ROOM, BLACK_SPACE }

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
        FACING_CAMERA,
        /** Hanging on the wall behind the block (against its back face). */
        ON_WALL,
        /** The big yellow cat and its eyes (see the renderer). */
        CAT,
        /** NEIGHBOR'S ROOM's table, posts, TENTACLE and what lies on its floor (see the renderer). */
        TABLE, POST, TENTACLE, FLOOR_DECOR
    }

    /** Where the pictures come from, and how many of their pixels make a block. */
    public enum Sheet {
        /** An RPG Maker character sheet: 4 x 2 characters of 3 frames x 4 directions, 32 px a tile (a block); 2 px thick. */
        OBJECTS("textures/whitespace/dw_objects_wsnb.png", 384, 256, 32, 32, 32, 2),
        /** ws_door, cut out of its picture: 89 x 274, two blocks high, as thick as a door (an eighth of a block). */
        DOOR("textures/whitespace/white_door.png", 89, 274, 89, 274, 137, 17),
        /** The TISSUE BOX's faces and its tissue (1 px thick), 32 px a block. */
        TISSUE_BOX("textures/whitespace/tissue_box.png", 32, 32, 32, 32, 32, 1),
        /** NEIGHBOR'S ROOM's small things, 32 px a block like WHITE SPACE's. */
        NR_OBJECTS("textures/neighbors/objects.png", 320, 320, 32, 32, 32, 2),
        /**
         * The same pictures twice as big: the room is laid out 2 blocks a tile, and its walls' things keep its
         * proportions (16 px a block).
         */
        NR_DECOR("textures/neighbors/objects.png", 320, 320, 32, 32, 16, 2),
        /** The TENTACLE of ABBI's pools alone (client/PoolTentacle: tools/abyss/PoolTentacleArt), six drawings in a row. */
        POOL_TENTACLE("textures/entity/abyss/pool_tentacle.png", 192, 32, 32, 32, 16, 2),
        NR_TREE("textures/neighbors/tree.png", 128, 128, 128, 128, 16, 2),
        NR_LEAVES("textures/neighbors/leaves.png", 480, 96, 480, 96, 16, 1),
        NR_TOP_DOOR("textures/neighbors/top_door.png", 66, 54, 66, 54, 16, 2),
        NR_FLOOR("textures/neighbors/floor_decor.png", 448, 288, 448, 288, 16, 0),
        NR_CAT("textures/neighbors/cat.png", 149, 167, 149, 167, 16, 1);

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
    private final Place place;
    private final Sheet sheet;
    private final Pose pose;
    /** Its drawings (in frames of the sheet: column, row), and whether they step (0, 1, 2, 1) or just go round. */
    private final int[][] cells;
    private final boolean stepping;
    private final int frameMillis;
    /** Moved from the block's bottom middle, in blocks: right, up and forward (as it faces). */
    private final float offsetX, offsetY, offsetZ;
    /** Its shape facing north or south, and turned for east or west. */
    private final VoxelShape shapeNorthSouth, shapeEastWest;
    private final boolean solid;

    /** A WHITE SPACE thing: RPG Maker character {@code character}, direction row {@code row}, frame {@code pattern}. */
    WhiteSpaceObject(String id, Sheet sheet, Pose pose, int character, int row, int pattern, int frameMillis,
                     double x0, double y0, double z0, double x1, double y1, double z1, boolean solid) {
        this(id, Place.WHITE_SPACE, sheet, pose, characterCells(character, row, frameMillis > 0 ? -1 : pattern),
                frameMillis > 0, frameMillis, 0, 0, 0, x0, y0, z0, x1, y1, z1, solid);
    }

    /** A NEIGHBOR'S ROOM thing. */
    WhiteSpaceObject(String id, Sheet sheet, Pose pose, int[][] cells, boolean stepping, int frameMillis,
                     float offsetX, float offsetY, float offsetZ,
                     double x0, double y0, double z0, double x1, double y1, double z1, boolean solid) {
        this(id, Place.NEIGHBORS_ROOM, sheet, pose, cells, stepping, frameMillis, offsetX, offsetY, offsetZ, x0, y0, z0, x1, y1, z1, solid);
    }

    WhiteSpaceObject(String id, Place place, Sheet sheet, Pose pose, int[][] cells, boolean stepping, int frameMillis,
                     float offsetX, float offsetY, float offsetZ,
                     double x0, double y0, double z0, double x1, double y1, double z1, boolean solid) {
        this.id = id;
        this.place = place;
        this.sheet = sheet;
        this.pose = pose;
        this.cells = cells;
        this.stepping = stepping;
        this.frameMillis = frameMillis;
        this.offsetX = offsetX;
        this.offsetY = offsetY;
        this.offsetZ = offsetZ;
        this.shapeNorthSouth = Block.box(x0, y0, z0, x1, y1, z1);
        this.shapeEastWest = Block.box(z0, y0, x0, z1, y1, x1);
        this.solid = solid;
    }

    /** Frames 0 to 2 of an RPG Maker character's direction row (all three, or just {@code pattern}). */
    private static int[][] characterCells(int character, int row, int pattern) {
        int x = (character % 4) * 3, y = (character / 4) * 4 + row;
        return pattern < 0 ? new int[][]{{x, y}, {x + 1, y}, {x + 2, y}} : new int[][]{{x + pattern, y}};
    }

    /** The first {@code count} frames of a row of a NEIGHBOR'S ROOM sheet. */
    private static int[][] row(int row, int count) {
        int[][] cells = new int[count][];
        for (int i = 0; i < count; i++) {
            cells[i] = new int[]{i, row};
        }
        return cells;
    }

    private static int[][] cell(int row, int column) {
        return new int[][]{{column, row}};
    }

    public String id() {
        return id;
    }

    public Place place() {
        return place;
    }

    public Pose pose() {
        return pose;
    }

    public Sheet sheet() {
        return sheet;
    }

    public float offsetX() {
        return offsetX;
    }

    public float offsetY() {
        return offsetY;
    }

    public float offsetZ() {
        return offsetZ;
    }

    public VoxelShape shape(Direction facing) {
        return facing.getAxis() == Direction.Axis.X ? shapeEastWest : shapeNorthSouth;
    }

    /** Whether it can be walked through (the LIGHTBULB hangs in the air). */
    public boolean solid() {
        return solid;
    }

    /** Whether it goes through its drawings. */
    public boolean animated() {
        return frameMillis > 0 && cells.length > 1;
    }

    /** Top-left pixel of the drawing shown at {@code millis}. */
    public int[] frame(long millis) {
        int shown = 0;
        if (animated()) {
            int step = (int) (millis / frameMillis);
            shown = stepping ? new int[]{0, 1, 2, 1}[step % 4] % cells.length : step % cells.length;
        }
        return cellPixels(cells[shown][0], cells[shown][1]);
    }

    /** Top-left pixel of a frame of its sheet. */
    public int[] cellPixels(int column, int row) {
        return new int[]{column * sheet.frameWidth, row * sheet.frameHeight};
    }
}
