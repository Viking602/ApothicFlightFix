package com.apothic.flightfix;

import org.bukkit.entity.Player;

import java.lang.reflect.Method;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * NMS 辅助类，用于访问 NeoForge 的 mayFly() 方法
 * 通过反射访问 ServerPlayer 实现的 IPlayerExtension 接口
 */
public class NMSHelper {

    private final Logger logger;
    private Method getHandleMethod;
    private Method mayFlyMethod;
    private boolean supported = false;

    public NMSHelper(Logger logger) {
        this.logger = logger;
        initialize();
    }

    private void initialize() {
        try {
            // 获取 CraftPlayer.getHandle() 方法
            Class<?> craftPlayerClass = Class.forName("org.bukkit.craftbukkit.entity.CraftPlayer");
            getHandleMethod = craftPlayerClass.getMethod("getHandle");
            getHandleMethod.setAccessible(true);

            // 获取 ServerPlayer 类并查找 mayFly() 方法
            // ServerPlayer 实现了 IPlayerExtension 接口
            Object testHandle = null;

            // 尝试获取 mayFly 方法 - 它来自 IPlayerExtension
            // 由于 ServerPlayer 实现了这个接口，可以直接调用
            Class<?> serverPlayerClass = Class.forName("net.minecraft.server.level.ServerPlayer");

            // 查找 mayFly 方法（可能在父类或接口中）
            mayFlyMethod = findMayFlyMethod(serverPlayerClass);

            if (mayFlyMethod != null) {
                mayFlyMethod.setAccessible(true);
                supported = true;
                logger.info("NMSHelper 初始化成功 - 支持 NeoForge mayFly() 检测");
            } else {
                logger.warning("未找到 mayFly() 方法，将使用备用逻辑");
            }
        } catch (ClassNotFoundException e) {
            logger.warning("未找到 CraftPlayer 类，可能不是 Youer/Mohist 服务器: " + e.getMessage());
        } catch (NoSuchMethodException e) {
            logger.warning("未找到 getHandle 方法: " + e.getMessage());
        } catch (Exception e) {
            logger.log(Level.WARNING, "NMSHelper 初始化失败", e);
        }
    }

    /**
     * 在类层次结构中查找 mayFly 方法
     */
    private Method findMayFlyMethod(Class<?> clazz) {
        // 首先尝试直接获取
        try {
            return clazz.getMethod("mayFly");
        } catch (NoSuchMethodException ignored) {
        }

        // 查找声明的方法
        try {
            return clazz.getDeclaredMethod("mayFly");
        } catch (NoSuchMethodException ignored) {
        }

        // 在接口中查找
        for (Class<?> iface : clazz.getInterfaces()) {
            try {
                return iface.getMethod("mayFly");
            } catch (NoSuchMethodException ignored) {
            }
        }

        // 在父类中查找
        Class<?> superClass = clazz.getSuperclass();
        if (superClass != null && superClass != Object.class) {
            return findMayFlyMethod(superClass);
        }

        return null;
    }

    /**
     * 检查是否支持 NeoForge mayFly 检测
     */
    public boolean isSupported() {
        return supported;
    }

    /**
     * 检查玩家是否可以飞行（通过 NeoForge 的 mayFly() 方法）
     *
     * mayFly() 检查:
     * - abilities.mayfly（原版/Bukkit 飞行权限）
     * - CREATIVE_FLIGHT 属性值 > 0（NeoForge 属性，如 Apothic-Attributes 的飞行药水）
     *
     * @param player 要检查的玩家
     * @return 如果玩家应该能飞行返回 true
     */
    public boolean mayFly(Player player) {
        if (!supported || player == null) {
            return false;
        }

        try {
            // 获取 NMS ServerPlayer
            Object serverPlayer = getHandleMethod.invoke(player);
            if (serverPlayer == null) {
                return false;
            }

            // 调用 mayFly() 方法
            Object result = mayFlyMethod.invoke(serverPlayer);
            return result instanceof Boolean && (Boolean) result;
        } catch (Exception e) {
            logger.log(Level.FINE, "检查 mayFly 时出错: " + e.getMessage());
            return false;
        }
    }

    /**
     * 检查是否需要恢复飞行
     *
     * @param player 玩家
     * @return 如果 NeoForge 说可以飞但 Bukkit 说不行，返回 true
     */
    public boolean shouldRestoreFlight(Player player) {
        if (player == null) {
            return false;
        }

        // 如果 Bukkit API 已经允许飞行，不需要恢复
        if (player.getAllowFlight()) {
            return false;
        }

        // 检查 NeoForge 的 mayFly()
        return mayFly(player);
    }
}
