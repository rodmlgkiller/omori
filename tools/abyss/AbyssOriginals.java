import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/**
 * THE ABYSS's own pictures and sounds out of OMORI's (OmoriSource, downloaded with the user's leave to DOWNLOADS: img/,
 * audio/, anim strips rendered by tools/SkillStrips), apart from its maps (tools/abyss/AbyssMaps: its grounds and what
 * stands on them):
 * <ul>
 * <li>its battlers, cut to what is drawn (rows: neutral, hurt, defeated, sad, angry, happy; 4 frames each), halved where
 * huge: ANGI (textures/entity/something/angi.png, its neutral row), ABBI and her TENTACLE (textures/entity/abyss/);</li>
 * <li>its blocks' pictures (textures/block/): its caves' dark purple spikes (the one bit of them that is whole all over,
 * going on from tile to tile), the pink ladder (a tile of it, going on up); its waterfall (textures/abyss/);</li>
 * <li>its sounds and music (sounds/music, sounds/abyss, sounds/something/se), its attacks' new strips.</li>
 * </ul>
 * java AbyssOriginals.java DOWNLOADS_DIR RESOURCES_DIR(src/main/resources)
 */
public class AbyssOriginals {

    public static void main(String[] a) throws Exception {
        File dl = new File(a[0]), res = new File(a[1], "assets/omori");
        BufferedImage tiles = ImageIO.read(new File(dl, "img/DW_Abyss.png"));
        File entity = new File(res, "textures/entity/abyss"), block = new File(res, "textures/block");
        entity.mkdirs();
        // Battlers.
        battler(new File(dl, "img/!battle_angi.png"), 414, 424, new int[]{0}, 1.0, new File(res, "textures/entity/something/angi.png"));
        battler(new File(dl, "img/!battle_abbi.png"), 761, 446, new int[]{0, 1, 2, 3, 4, 5}, 0.5, new File(entity, "abbi.png"));
        battler(new File(dl, "img/!battle_abbi_tentacle.png"), 180, 504, new int[]{0, 1, 2, 3, 4, 5}, 0.5, new File(entity, "tentacle.png"));
        // Blocks.
        ImageIO.write(tiles.getSubimage(192, 128, 32, 32), "png", new File(block, "abyss_rock.png"));
        ImageIO.write(tiles.getSubimage(416, 64, 32, 32), "png", new File(block, "abyss_ladder.png"));
        ImageIO.write(tiles.getSubimage(448, 160, 32, 64), "png", new File(res, "textures/abyss/waterfall.png"));
        // Sounds and music.
        File audio = new File(dl, "audio");
        copyFile(new File(audio, "dw_abyss.ogg"), new File(res, "sounds/music/dw_abyss.ogg"));
        copyFile(new File(audio, "bs_loop9.ogg"), new File(res, "sounds/music/bs_loop9.ogg"));
        for (String[] s : new String[][]{{"BGS_Waterfall", "bgs_waterfall"}, {"AMB_sub_bass", "amb_sub_bass"}, {"bs_loop7", "bs_loop7"},
                {"BA_roar", "ba_roar"}, {"se_evil9", "se_evil9"}, {"SE_little_basil1", "se_little_basil1"}, {"ft_gloop", "ft_gloop"},
                {"SE_sorry", "se_sorry"}}) {
            copyFile(new File(audio, s[0] + ".ogg"), new File(res, "sounds/abyss/" + s[1] + ".ogg"));
        }
        for (String[] s : new String[][]{{"GEN_Bite", "gen_bite"}, {"ba_goop", "ba_goop"}, {"SE_bs_scare6", "se_bs_scare6"}}) {
            copyFile(new File(audio, s[0] + ".ogg"), new File(res, "sounds/something/se/" + s[1] + ".ogg"));
        }
        for (String id : new String[]{"157", "188", "291"}) {
            copyFile(new File(dl, "strips/" + id + ".png"), new File(res, "textures/effect/something/" + id + ".png"));
        }
        System.out.println("battlers, blocks, sounds, strips");
    }

    static void copyFile(File from, File to) throws Exception {
        to.getParentFile().mkdirs();
        Files.copy(from.toPath(), to.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }

    /** Those rows of a battler sheet (4 frames a row), each frame cut to the box of all of them, scaled. */
    static void battler(File in, int fw, int fh, int[] rows, double scale, File out) throws Exception {
        BufferedImage img = ImageIO.read(in);
        int x0 = fw, y0 = fh, x1 = -1, y1 = -1;
        for (int r : rows) {
            for (int c = 0; c < 4; c++) {
                for (int y = 0; y < fh; y++) {
                    for (int x = 0; x < fw; x++) {
                        int px = c * fw + x, py = r * fh + y;
                        if (px < img.getWidth() && py < img.getHeight() && (img.getRGB(px, py) >>> 24) > 10) {
                            x0 = Math.min(x0, x);
                            y0 = Math.min(y0, y);
                            x1 = Math.max(x1, x);
                            y1 = Math.max(y1, y);
                        }
                    }
                }
            }
        }
        int cw = x1 - x0 + 1, ch = y1 - y0 + 1, sw = (int) Math.round(cw * scale), sh = (int) Math.round(ch * scale);
        BufferedImage sheet = new BufferedImage(sw * 4, sh * rows.length, BufferedImage.TYPE_INT_ARGB);
        for (int ri = 0; ri < rows.length; ri++) {
            for (int c = 0; c < 4; c++) {
                for (int y = 0; y < sh; y++) {
                    for (int x = 0; x < sw; x++) {
                        // (Each target pixel the average of the source pixels it covers: smoother than nearest when halved.)
                        int sx0 = (int) (x / scale), sy0 = (int) (y / scale), n = Math.max(1, (int) Math.round(1 / scale));
                        long ar = 0, rr = 0, gg = 0, bb = 0;
                        int count = 0;
                        for (int dy = 0; dy < n; dy++) {
                            for (int dx = 0; dx < n; dx++) {
                                int px = c * fw + x0 + Math.min(cw - 1, sx0 + dx), py = rows[ri] * fh + y0 + Math.min(ch - 1, sy0 + dy);
                                int p = px < img.getWidth() && py < img.getHeight() ? img.getRGB(px, py) : 0;
                                int al = p >>> 24;
                                ar += al;
                                rr += (p >> 16 & 255) * al;
                                gg += (p >> 8 & 255) * al;
                                bb += (p & 255) * al;
                                count++;
                            }
                        }
                        int al = (int) (ar / count);
                        int argb = ar == 0 ? 0 : al << 24 | (int) (rr / ar) << 16 | (int) (gg / ar) << 8 | (int) (bb / ar);
                        sheet.setRGB(c * sw + x, ri * sh + y, argb);
                    }
                }
            }
        }
        out.getParentFile().mkdirs();
        ImageIO.write(sheet, "png", out);
        System.out.println(out.getName() + " cell " + sw + "x" + sh + " rows " + rows.length + " (box " + x0 + "," + y0 + " " + cw + "x" + ch + ")");
    }
}
