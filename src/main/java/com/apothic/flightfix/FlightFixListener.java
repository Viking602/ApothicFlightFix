package com.apothic.flightfix;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

/**
 * 事件监听器 - 在 Essentials 等插件禁用飞行后恢复飞行能力
 *
 * 使用 HIGHEST 优先级确保在大多数插件（如 Essentials 的 NORMAL）之后执行
 */
public class FlightFixListener implements Listener {

    private final ApothicFlightFix plugin;

    public FlightFixListener(ApothicFlightFix plugin) {
        this.plugin = plugin;
    }

    /**
     * 世界切换事件 - 这是 Essentials 重置飞行的主要场景
     *
     * Essentials 在 PlayerChangedWorldEvent 中检查 essentials.fly 权限,
     * 如果没有权限则调用 setAllowFlight(false)。
     *
     * 我们使用 HIGHEST 优先级在 Essentials (NORMAL) 之后执行,
     * 检查 NeoForge 的 mayFly() 并恢复飞行。
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerChangedWorld(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();

        // 延迟 1 tick 执行，确保 Essentials 等插件的处理已完成
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            restoreFlightIfNeeded(player, "世界切换");
        }, 1L);
    }

    /**
     * 玩家加入事件 - 登录时可能需要恢复飞行
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        // 延迟几个 tick，确保所有初始化完成
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            restoreFlightIfNeeded(player, "玩家登录");
        }, 5L);
    }

    /**
     * 游戏模式变更事件 - 模式改变后可能需要恢复飞行
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onGameModeChange(PlayerGameModeChangeEvent event) {
        Player player = event.getPlayer();

        // 延迟执行，确保模式变更处理完成
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            restoreFlightIfNeeded(player, "游戏模式变更");
        }, 2L);
    }

    /**
     * 玩家重生事件 - 重生后可能需要恢复飞行
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();

        // 延迟执行
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            restoreFlightIfNeeded(player, "玩家重生");
        }, 3L);
    }

    /**
     * 如果需要，恢复玩家的飞行能力
     *
     * @param player 玩家
     * @param reason 触发原因（用于日志）
     */
    private void restoreFlightIfNeeded(Player player, String reason) {
        // 检查玩家是否仍在线
        if (player == null || !player.isOnline()) {
            return;
        }

        NMSHelper nmsHelper = plugin.getNMSHelper();

        // 检查是否需要恢复飞行
        if (nmsHelper.shouldRestoreFlight(player)) {
            // NeoForge 说可以飞，但 Bukkit 说不行
            // 恢复飞行能力
            player.setAllowFlight(true);
            player.setFallDistance(0); // 防止摔落伤害

            plugin.getLogger().fine(
                    "已为玩家 " + player.getName() + " 恢复飞行能力 (原因: " + reason + ")"
            );
        }
    }
}
