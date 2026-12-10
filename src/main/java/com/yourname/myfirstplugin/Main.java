package com.yourname.myfirstplugin;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import io.github.thebusybiscuit.slimefun4.api.SlimefunAddon;
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.libraries.dough.items.CustomItemStack;

public final class Main extends JavaPlugin implements SlimefunAddon {

    @Override
    public void onEnable() {
        // 1. 创建分类
        NamespacedKey categoryId = new NamespacedKey(this, "xws_category");
        CustomItemStack categoryItem = new CustomItemStack(Material.DIAMOND_BLOCK,"&l&cX&l&eW&bS&d科&a技");
        ItemGroup itemGroup = new ItemGroup(categoryId, categoryItem);
        itemGroup.register(this);

        // ==========================================
        // 【区域方块清理机】 注册与配方区
        // ==========================================
        SlimefunItemStack areaClearerItem = new SlimefunItemStack("AREA_CLEARER", Material.NETHER_STAR, "&b区域方块清理机");
        
        // 【修改这里】区域清理机的配方
        ItemStack[] areaClearerRecipe = {
            new ItemStack(Material.TNT),
            Utils.SF("MOMOTECH_ENERGY_INGOT"),
            new ItemStack(Material.TNT),
            Utils.SF("MOMOTECH_ENERGY_QUANTUM"),
            new ItemStack(Material.STONECUTTER),
            Utils.SF("MOMOTECH_ENERGY_QUANTUM"),
            new ItemStack(Material.TNT),
            Utils.SF("MOMOTECH_SHINE_AND_DARK_INGOT"),
            new ItemStack(Material.TNT)
        };

        AreaClearer areaClearer = new AreaClearer(this, itemGroup, areaClearerItem, RecipeType.ENHANCED_CRAFTING_TABLE, areaClearerRecipe);
        areaClearer.register(this);

        // ==========================================
        // 【物质对撞机】 注册与配方区
        // ==========================================
        SlimefunItemStack colliderItem = new SlimefunItemStack(
                "MATTER_COLLIDER", 
                Material.TINTED_GLASS, 
                "&d物质对撞机",
                "&7通过量子对撞产生新物质",
                "&8&o耗电:&c⚡10000 J"
        );

        // 【修改这里】物质对撞机本身的工作台合成配方
        // 这里演示了如何混合使用原版物品和附属物品（用 Utils.SF("ID")）
        ItemStack[] colliderRecipe = {
            Utils.SF("LOGITECH_SOLAR_REACTOR_FRAME"),
            Utils.SF("MOMOTECH_ENERGY_INGOT"),
            Utils.SF("LOGITECH_SOLAR_REACTOR_FRAME"),
            Utils.SF("MOMOTECH_ENERGY_QUANTUM"),
            Utils.SF("INFINITE_INGOT"),
            Utils.SF("MOMOTECH_ENERGY_QUANTUM"),
            Utils.SF("LOGITECH_SOLAR_REACTOR_FRAME"),
            Utils.SF("MOMOTECH_SHINE_AND_DARK_INGOT"),
            Utils.SF("LOGITECH_SOLAR_REACTOR_FRAME")
        };

        MatterCollider matterCollider = new MatterCollider(itemGroup, colliderItem, RecipeType.ENHANCED_CRAFTING_TABLE, colliderRecipe);
        matterCollider.register(this);
        
        getLogger().info("响尾蛇科技加载力~");
    }

    @Override
    public JavaPlugin getJavaPlugin() {
        return this;
    }

    @Override
    public String getBugTrackerURL() {
        return null; 
    }
}