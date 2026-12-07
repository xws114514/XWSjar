package com.yourname.myfirstplugin;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.BoundingBox;

import io.github.thebusybiscuit.slimefun4.api.events.PlayerRightClickEvent;
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.core.handlers.ItemUseHandler;
import me.mrCookieSlime.Slimefun.api.BlockStorage;

public class AreaClearer extends SlimefunItem {

    private final NamespacedKey modeKey;
    private final NamespacedKey pos1Key;
    
    // 冷却机制
    private final Map<UUID, Long> cooldowns = new HashMap<>();
    private static final long COOLDOWN_TIME = 1000L; // 1秒冷却

    // 【防连点机制】：记录上一次触发右键的时间
    private final Map<UUID, Long> lastClickTime = new HashMap<>();
    private static final long CLICK_DEBOUNCE = 300L; // 300毫秒防抖

    public AreaClearer(Main plugin, ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe) {
        super(itemGroup, item, recipeType, recipe);
        this.modeKey = new NamespacedKey(plugin, "clear_mode");
        this.pos1Key = new NamespacedKey(plugin, "clear_pos1");
    }

    @Override
    public void preRegister() {
        ItemUseHandler itemUseHandler = this::onItemRightClick;
        addItemHandler(itemUseHandler);
    }

    private void onItemRightClick(PlayerRightClickEvent event) {
        Player player = event.getPlayer();
        
        // 【核心修复】：强制从玩家主手实时获取物品，不要用 event.getItem()
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item == null || !item.hasItemMeta()) return;

        // 蹲下右键：切换模式
        if (player.isSneaking()) {
            switchMode(player, item);
            return;
        }

        Block clickedBlock = event.getClickedBlock().orElse(null);
        if (clickedBlock == null) return;

        // 【核心修复】：防连点机制，如果是300ms内第二次触发，直接忽略
        long now = System.currentTimeMillis();
        if (lastClickTime.containsKey(player.getUniqueId()) && now - lastClickTime.get(player.getUniqueId()) < CLICK_DEBOUNCE) {
            return;
        }
        lastClickTime.put(player.getUniqueId(), now);

        event.cancel(); // 阻止默认方块交互

        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        
        String pos1Str = pdc.get(pos1Key, PersistentDataType.STRING);

        if (pos1Str == null) {
            // 【第一步】：记录点 1
            Location loc1 = clickedBlock.getLocation();
            pdc.set(pos1Key, PersistentDataType.STRING, serializeLocation(loc1));
            item.setItemMeta(meta);
            
            player.sendMessage("§a已设置点 1 (右键): §e" + loc1.getBlockX() + ", " + loc1.getBlockY() + ", " + loc1.getBlockZ());
            player.sendMessage("§7请再次右键点击第二个点执行清理。");
        } else {
            // 【第二步】：触发清理
            if (cooldowns.containsKey(player.getUniqueId()) && cooldowns.get(player.getUniqueId()) > now) {
                long remaining = cooldowns.get(player.getUniqueId()) - now;
                player.sendMessage("§c清理机正在冷却中！请等待 §e" + (remaining / 1000.0) + " 秒 §c后再试。");
                return; 
            }

            Location p1 = deserializeLocation(pos1Str);
            Location p2 = clickedBlock.getLocation();
            
            if (p1 != null) {
                player.sendMessage("§a已设置点 2 (右键): §e" + p2.getBlockX() + ", " + p2.getBlockY() + ", " + p2.getBlockZ());
                
                // 执行清理
                executeClear(player, item, p1, p2);
                
                // 开启冷却
                cooldowns.put(player.getUniqueId(), System.currentTimeMillis() + COOLDOWN_TIME);
            }
            
            // 清除点 1 记忆
            pdc.remove(pos1Key);
            item.setItemMeta(meta);
        }
    }

    private void executeClear(Player player, ItemStack item, Location p1, Location p2) {
        if (!p1.getWorld().equals(p2.getWorld())) {
            player.sendMessage("§c两个点必须在同一个世界！请重新选点。");
            return;
        }

        int mode = item.getItemMeta().getPersistentDataContainer().getOrDefault(modeKey, PersistentDataType.INTEGER, 0);

        int minX = Math.min(p1.getBlockX(), p2.getBlockX());
        int minY = Math.min(p1.getBlockY(), p2.getBlockY());
        int minZ = Math.min(p1.getBlockZ(), p2.getBlockZ());
        int maxX = Math.max(p1.getBlockX(), p2.getBlockX());
        int maxY = Math.max(p1.getBlockY(), p2.getBlockY());
        int maxZ = Math.max(p1.getBlockZ(), p2.getBlockZ());

        long volume = (long) (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
        if (volume > 50000) {
            player.sendMessage("§c选区太大了！最多只能清理 50,000 个方块 (当前: " + volume + ")");
            return;
        }

        World world = p1.getWorld();

        // 第一步：先清理选区内的所有掉落物实体
        BoundingBox box = new BoundingBox(minX, minY, minZ, maxX + 1, maxY + 1, maxZ + 1);
        int itemCount = 0;
        for (Entity entity : world.getNearbyEntities(box)) {
            if (entity instanceof Item) {
                entity.remove();
                itemCount++;
            }
        }

        // 第二步：开始清理方块
        int count = 0;
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    
                    if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                        world.loadChunk(x >> 4, z >> 4);
                    }

                    Block block = world.getBlockAt(x, y, z);
                    Material type = block.getType();
                    
                    if (type.isAir() || type == Material.CAVE_AIR || type == Material.VOID_AIR) continue;

                    boolean isSlimefunBlock = BlockStorage.check(block) != null;
                    Location loc = block.getLocation();

                    // 模式 0: 普通
                    if (mode == 0) {
                        if (type == Material.BEDROCK || isSlimefunBlock || type == Material.SPAWNER) continue;
                        block.setType(Material.AIR, false); 
                        count++;
                    }
                    // 模式 1: 暴力
                    else if (mode == 1) {
                        if (isSlimefunBlock) BlockStorage.clearBlockInfo(loc);
                        block.setType(Material.AIR, false);
                        count++;
                    }
                    // 模式 2: 掉落
                    else if (mode == 2) {
                        if (type == Material.SPAWNER) {
                            block.setType(Material.AIR, false);
                        } 
                        else if (type == Material.BEDROCK) {
                            world.dropItemNaturally(loc, new ItemStack(type));
                            block.setType(Material.AIR, false);
                        } 
                        else {
                            Collection<ItemStack> drops = block.getDrops();
                            if (drops.isEmpty()) {
                                if (type.isItem()) {
                                    world.dropItemNaturally(loc, new ItemStack(type));
                                }
                            } else {
                                for (ItemStack drop : drops) {
                                    world.dropItemNaturally(loc, drop);
                                }
                            }

                            if (block.getState() instanceof Container) {
                                Container container = (Container) block.getState();
                                for (ItemStack invItem : container.getInventory().getContents()) {
                                    if (invItem != null && invItem.getType() != Material.AIR) {
                                        world.dropItemNaturally(loc, invItem);
                                    }
                                }
                                container.getInventory().clear();
                            }

                            if (isSlimefunBlock) {
                                BlockStorage.clearBlockInfo(loc);
                            }
                            
                            block.setType(Material.AIR, false);
                        }
                        count++;
                    }
                }
            }
        }

        for (int cx = minX >> 4; cx <= maxX >> 4; cx++) {
            for (int cz = minZ >> 4; cz <= maxZ >> 4; cz++) {
                world.refreshChunk(cx, cz);
            }
        }

        player.sendMessage("§a[清理机] 清理完毕！共处理了 " + count + " 个方块，扫除了 " + itemCount + " 个掉落物。");
    }

    private void switchMode(Player player, ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        
        int mode = pdc.getOrDefault(modeKey, PersistentDataType.INTEGER, 0);
        mode = (mode + 1) % 3; 
        
        pdc.set(modeKey, PersistentDataType.INTEGER, mode);
        
        String modeName = "";
        if (mode == 0) modeName = "§a普通模式 (跳过机器/基岩)";
        else if (mode == 1) modeName = "§c暴力模式 (毁灭一切无掉落)";
        else if (mode == 2) modeName = "§e掉落模式 (机器正常掉落)";

        meta.setLore(Arrays.asList(
            "§7当前模式: " + modeName,
            "§b右键第 1 次 §7选择点1",
            "§b右键第 2 次 §7选择点2并执行",
            "§e蹲下右键 §7切换模式"
        ));
        
        item.setItemMeta(meta);
        player.sendMessage("§a[清理机] 模式已切换为: " + modeName);
    }

    private String serializeLocation(Location loc) {
        return loc.getWorld().getName() + "," + loc.getX() + "," + loc.getY() + "," + loc.getZ();
    }

    private Location deserializeLocation(String str) {
        String[] parts = str.split(",");
        World w = Bukkit.getWorld(parts[0]);
        if (w == null) return null;
        return new Location(w, Double.parseDouble(parts[1]), Double.parseDouble(parts[2]), Double.parseDouble(parts[3]));
    }
}
