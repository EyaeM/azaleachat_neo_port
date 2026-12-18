package site.remlit.azaleachat.subscriber;

import net.luckperms.api.cacheddata.CachedMetaData;
import net.luckperms.api.model.user.User;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;
import site.remlit.azaleachat.AzaleaChat;
import site.remlit.azaleachat.service.ChannelService;
import site.remlit.azaleachat.service.ComponentService;
import site.remlit.azaleachat.service.LuckPermsService;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

@EventBusSubscriber(modid = AzaleaChat.MODID)
public class PlayerEventSubscriber {
    @SubscribeEvent
    public static void onPlayerLoggedIn(@NotNull PlayerEvent.PlayerLoggedInEvent e) {
        if(e.getEntity() instanceof ServerPlayer player) reloadPlayerName(player, true);
    }
    @SubscribeEvent
    public static void onPlayerLoggedOut(@NotNull PlayerEvent.PlayerLoggedOutEvent e) {
        if(e.getEntity() instanceof ServerPlayer player) reloadPlayerName(player, true);
    }
    @SubscribeEvent
    public static void onPlayerDie(@NotNull LivingDeathEvent e) {
        if(e.getEntity() instanceof ServerPlayer player) reloadPlayerName(player, true);
    }

    private static final @NotNull Pattern LUCKPERMS_META_PATTERN = Pattern.compile("%luckperms_meta_([a-zA-Z0-9]*)%");

    //This sucks
    private static final @NotNull Pattern UNDERLINE_LEGACY_PATTERN = Pattern.compile("__([^_]+)__");
    private static final @NotNull Pattern STRIKE_LEGACY_PATTERN = Pattern.compile("~~([^~]+)~~");
    private static final @NotNull Pattern OBF_LEGACY_PATTERN = Pattern.compile("~([^~]+)~");
    private static final @NotNull Pattern BOLD_LEGACY_PATTERN = Pattern.compile("\\*\\*([^*]+)\\*\\*");
    private static final @NotNull Pattern ITALIC_LEGACY_PATTERN = Pattern.compile("\\*([^*]+)\\*");

    private static final Map<String, String> L_TO_MINI = Map.ofEntries(
            Map.entry("&0", "<black>"),
            Map.entry("&1", "<dark_blue>"),
            Map.entry("&2", "<dark_green>"),
            Map.entry("&3", "<dark_aqua>"),
            Map.entry("&4", "<dark_red>"),
            Map.entry("&5", "<dark_purple>"),
            Map.entry("&6", "<gold>"),
            Map.entry("&7", "<gray>"),
            Map.entry("&8", "<dark_gray>"),
            Map.entry("&9", "<blue>"),
            Map.entry("&a", "<green>"),
            Map.entry("&b", "<aqua>"),
            Map.entry("&c", "<red>"),
            Map.entry("&d", "<light_purple>"),
            Map.entry("&e", "<yellow>"),
            Map.entry("&f", "<white>"),
            Map.entry("&k", "<obfuscated>"),
            Map.entry("&l", "<bold>"),
            Map.entry("&m", "<strikethrough>"),
            Map.entry("&n", "<underlined>"),
            Map.entry("&o", "<italic>"),
            Map.entry("&r", "<reset>")
    );

    public static void reloadPlayerName(@NotNull ServerPlayer player, boolean refresh) {
        AzaleaChat.LOGGER.debug("Refreshing player name!");

        if (refresh) {
            player.refreshTabListName();
            player.refreshDisplayName();
        }

        String name = player.getDisplayName().getString();

        String formatted = ChannelService.getFormat("tab");

        formatted = formatted
                .replace("%name%", name);

        if (LuckPermsService.enabled && !Objects.isNull(LuckPermsService.api)) {
            User lpUser = LuckPermsService.api.getUserManager()
                    .getUser(player.getUUID());
            if (Objects.isNull(lpUser)) return;

            CachedMetaData cachedMetaData = lpUser.getCachedData().getMetaData();

            // Prefix and Suffix
            String prefix = cachedMetaData.getPrefix();
            if (Objects.isNull(prefix)) prefix = "";

            String suffix = cachedMetaData.getSuffix();
            if (Objects.isNull(suffix)) suffix = "";

            formatted = formatted
                    .replace("%luckperms_prefix%", prefix)
                    .replace("%luckperms_suffix%", suffix);

            // Meta
            List<String> metaMatches = LUCKPERMS_META_PATTERN.matcher(formatted)
                    .results()
                    .map(MatchResult::group)
                    .toList();

            for (String metaMatch : metaMatches) {
                String meta = metaMatch
                        .replace("%luckperms_meta_", "")
                        .replace("%", "");

                String metaValue = cachedMetaData.getMetaValue(meta);
                if (Objects.isNull(metaValue)) metaValue = "";

                formatted = formatted.replace(metaMatch, metaValue);
            }
        }

        for (Map.Entry<String, String> entry : L_TO_MINI.entrySet()) {
            formatted = formatted.replace(entry.getKey(), entry.getValue());
        }

        formatted = UNDERLINE_LEGACY_PATTERN.matcher(formatted).replaceAll("<u>$1</u>");
        formatted = STRIKE_LEGACY_PATTERN.matcher(formatted).replaceAll("<st>$1</st>");
        formatted = OBF_LEGACY_PATTERN.matcher(formatted).replaceAll("<obf>$1</obf>");
        formatted = BOLD_LEGACY_PATTERN.matcher(formatted).replaceAll("<b>$1</b>");
        formatted = ITALIC_LEGACY_PATTERN.matcher(formatted).replaceAll("<i>$1</i>");

        Component finalName = ComponentService.c2mc(
                ComponentService.mm(formatted.trim()), player.registryAccess()
        );

        player.setCustomName(finalName);
        player.setCustomNameVisible(true);
    }

    @SubscribeEvent
    public static void onTabListNameFormatEvent(PlayerEvent.TabListNameFormat e) {
        if ((e.getEntity() instanceof ServerPlayer player)) {
            reloadPlayerName(player, false);
            e.setDisplayName(player.getCustomName());
        }
    }
}
