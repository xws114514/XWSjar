package com.yourname.myfirstplugin;

import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

public class Utils {

    // 原来的方法：默认返回 1 个
    public static ItemStack SF(String id) {
        return SF(id, 1);
    }

    // 【全新升级】：可以直接指定数量！
    public static ItemStack SF(String id, int amount) {
        SlimefunItem item = SlimefunItem.getById(id);
        ItemStack result;
        
        if (item != null) {
            result = item.getItem().clone(); // 找到了，复制一份
        } else {
            result = new ItemStack(Material.NETHER_STAR); // 找不到，用下界之星兜底防崩
        }
        
        // 设置数量
        result.setAmount(amount);
        return result;
    }
}