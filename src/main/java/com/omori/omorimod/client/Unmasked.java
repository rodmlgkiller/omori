package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.classes.OmoriUnmask;
import com.omori.omorimod.network.OmoriUnmaskPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * This client's side of an OMORI player seen as of no OMORI class (classes/OmoriUnmask): its name its own in the player
 * list and the chat (in what was said before too), its face in the list its own; what is kept of names worked out again
 * as the flicker changes them. Its HUD, name tag, skin and font ask OmoriUnmask themselves.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class Unmasked {

    /** Those seen so now. */
    private static final Set<UUID> NOW = new HashSet<>();

    private Unmasked() {
    }

    /** Whether the player of that id is seen now as of no OMORI class. */
    public static boolean plain(UUID id) {
        Long since = OmoriUnmaskPayload.client(id);
        Minecraft mc = Minecraft.getInstance();
        return since != null && mc.level != null && OmoriUnmask.plainAt(mc.level.getGameTime() - since);
    }

    /** Its name in the player list, or null: as the game has it (PlayerTabOverlayMixin). */
    @Nullable
    public static Component tabName(PlayerInfo info) {
        return plain(info.getProfile().getId()) ? Component.literal(info.getProfile().getName()) : null;
    }

    /**
     * A message as it is seen now (ChatComponentMixin): a struck through name of one seen as of no OMORI class, followed by
     * the name OMORI players go by (classes/OmoriNames#struck), its own name again, wherever in it.
     */
    public static Component seen(Component message) {
        if (NOW.isEmpty()) {
            return message;
        }
        Set<String> names = new HashSet<>();
        Minecraft mc = Minecraft.getInstance();
        for (UUID id : NOW) {
            PlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(id);
            if (info != null) {
                names.add(info.getProfile().getName());
            }
        }
        return names.isEmpty() ? message : unstruck(message, names);
    }

    private static Component unstruck(Component message, Set<String> names) {
        List<Component> siblings = message.getSiblings();
        if (!siblings.isEmpty() && siblings.get(0).getStyle().isStrikethrough() && names.contains(siblings.get(0).getString())) {
            // (Its own style kept: what one clicks and hovers over.)
            return Component.literal(siblings.get(0).getString()).withStyle(message.getStyle());
        }
        MutableComponent out;
        if (message.getContents() instanceof TranslatableContents words) {
            Object[] args = words.getArgs().clone();
            for (int i = 0; i < args.length; i++) {
                if (args[i] instanceof Component part) {
                    args[i] = unstruck(part, names);
                }
            }
            out = MutableComponent.create(new TranslatableContents(words.getKey(), words.getFallback(), args));
        } else {
            out = MutableComponent.create(message.getContents());
        }
        out.setStyle(message.getStyle());
        for (Component sibling : siblings) {
            out.append(unstruck(sibling, names));
        }
        return out;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        Set<UUID> now = new HashSet<>();
        if (mc.level != null) {
            for (UUID id : OmoriUnmaskPayload.clientAll().keySet()) {
                if (plain(id)) {
                    now.add(id);
                }
            }
        }
        if (now.equals(NOW)) {
            return;
        }
        Set<UUID> changed = new HashSet<>(now);
        changed.addAll(NOW);
        NOW.clear();
        NOW.addAll(now);
        if (mc.level != null) {
            for (UUID id : changed) {
                Player player = mc.level.getPlayerByUUID(id);
                if (player != null) {
                    player.refreshDisplayName();
                }
            }
        }
        // (What the chat shows of what was already said, worked out again.)
        mc.gui.getChat().rescaleChat();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        NOW.clear();
        OmoriUnmaskPayload.clientClear();
    }
}
