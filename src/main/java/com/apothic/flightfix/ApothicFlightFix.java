package com.apothic.flightfix;

import org.bukkit.plugin.java.JavaPlugin;

/**
 * ApothicFlightFix - 修复 Apothic-Attributes 飞行药水与 Essentials 的冲突
 *
 * 问题根源:
 * - Apothic-Attributes 通过 NeoForge 的 CREATIVE_FLIGHT 属性实现飞行效果
 * - Essentials 在世界切换时检查 essentials.fly 权限，没有权限则禁用飞行
 * - Bukkit API 的 getAllowFlight() 只检查 abilities.mayfly，不检查 CREATIVE_FLIGHT
 *
 * 解决方案:
 * - 监听世界切换等事件，使用 HIGHEST 优先级在 Essentials 之后执行
 * - 通过反射调用 NeoForge 的 mayFly() 方法检查玩家是否应该能飞行
 * - 如果 mayFly() 返回 true 但 getAllowFlight() 返回 false，恢复飞行能力
 */
public final class ApothicFlightFix extends JavaPlugin {

    private static ApothicFlightFix instance;
    private NMSHelper nmsHelper;

    @Override
    public void onEnable() {
        instance = this;

        // 初始化 NMS 辅助类
        nmsHelper = new NMSHelper(getLogger());

        if (!nmsHelper.isSupported()) {
            getLogger().severe("此服务器不支持 NeoForge mayFly() 检测！");
            getLogger().severe("请确保使用 Youer/Mohist 等 NeoForge 混合服务器。");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        // 注册事件监听器
        getServer().getPluginManager().registerEvents(new FlightFixListener(this), this);

        getLogger().info("ApothicFlightFix v" + getDescription().getVersion() + " 已启用");
        getLogger().info("修复 Apothic-Attributes 飞行药水与 Essentials 的冲突");
    }

    @Override
    public void onDisable() {
        getLogger().info("ApothicFlightFix 已禁用");
        instance = null;
    }

    /**
     * 获取插件实例
     */
    public static ApothicFlightFix getInstance() {
        return instance;
    }

    /**
     * 获取 NMS 辅助类
     */
    public NMSHelper getNMSHelper() {
        return nmsHelper;
    }
}
