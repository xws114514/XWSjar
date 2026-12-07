package com.yourname.myfirstplugin;

import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.core.attributes.EnergyNetComponent;
import io.github.thebusybiscuit.slimefun4.core.handlers.BlockBreakHandler;
import io.github.thebusybiscuit.slimefun4.core.handlers.BlockUseHandler;
import io.github.thebusybiscuit.slimefun4.core.networks.energy.EnergyNetComponentType;
import io.github.thebusybiscuit.slimefun4.libraries.dough.items.CustomItemStack;
import me.mrCookieSlime.Slimefun.api.BlockStorage;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenuPreset;
import me.mrCookieSlime.Slimefun.api.item_transport.ItemTransportFlow;
import me.mrCookieSlime.CSCoreLibPlugin.Configuration.Config;
import me.mrCookieSlime.Slimefun.Objects.handlers.BlockTicker;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;

public class MatterCollider extends SlimefunItem implements EnergyNetComponent {

    private static final int ENERGY_CONSUMPTION = 10000;
    private static final int CAPACITY = 100000;

    // 定义界面槽位
    private static final int[] INPUT_SLOTS = {0, 1, 2, 9, 10, 11}; // 左侧 6 个输入槽
    private static final int[] OUTPUT_SLOTS = {6, 7, 8, 15, 16, 17}; // 右侧 6 个输出槽
    private static final int STAR_SLOT = 22; // 正下方：下界之星消耗槽

    // 内部类：配方模板
    private static class ColliderRecipe {
        ItemStack[] inputs;  // 需要的材料种类与数量
        ItemStack[] outputs; // 产出的物品及数量 (支持多产物)

        public ColliderRecipe(ItemStack[] inputs, ItemStack[] outputs) {
            this.inputs = inputs;
            this.outputs = outputs;
        }
        
        // 重载方法：兼容只产出1种物品的配方，方便你写
        public ColliderRecipe(ItemStack[] inputs, ItemStack output) {
            this(inputs, new ItemStack[]{output});
        }
    }

    private final List<ColliderRecipe> recipes = new ArrayList<>();

    public MatterCollider(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe) {
        super(itemGroup, item, recipeType, recipe);

        // ==========================================
        // 【配方添加区】支持多材料、多产物任意混搭！
        // ==========================================
        recipes.add(new ColliderRecipe(
            new ItemStack[]{ 
                Utils.SF("LOGITECH_BUG", 64), 
                Utils.SF("MOMOTECH_SHINE_AND_DARK_INGOT", 1)
            },
            new ItemStack[]{ 
                Utils.SF("MOMOTECH_DARK1", 6),
                Utils.SF("MOMOTECH_SHINE1", 6)
            }
        ));

        recipes.add(new ColliderRecipe(
            new ItemStack[]{ 
                Utils.SF("MOMOTECH_FOREVER_", 1), 
                Utils.SF("LOGITECH_BUG", 64) 
            },
            new ItemStack[]{ 
                Utils.SF("MOMOTECH_FOREVER", 64)
            }
        ));

        recipes.add(new ColliderRecipe(
            new ItemStack[]{ 
                Utils.SF("MOMOTECH_SHINE_AND_DARK_INGOT", 1), 
                Utils.SF("LOGITECH_BUG", 64),
                Utils.SF("MOMOTECH_FOREVER_", 1),
                Utils.SF("MOMOTECH_RULE_ITEM", 1)
            },
            new ItemStack[]{ 
                Utils.SF("MOMOTECH_QY", 64)
            }
        ));

        recipes.add(new ColliderRecipe(
            new ItemStack[]{ 
                Utils.SF("MOMOTECH_SHINE_AND_DARK_INGOT", 1), 
                Utils.SF("LOGITECH_BUG", 64),
                Utils.SF("MOMOTECH_QY", 2),
                Utils.SF("MOMOTECH_RULE_ITEM", 64)
            },
            new ItemStack[]{ 
                Utils.SF("MOMOTECH_BUGGGG", 1),
                Utils.SF("MOMOTECH_RESOURCE", 1)
            }
        ));

        recipes.add(new ColliderRecipe(
            new ItemStack[]{ 
                Utils.SF("MOMOTECH_QY", 32), 
                Utils.SF("MOMOTECH_BUGGGG", 2)
            },
            new ItemStack[]{ 
                Utils.SF("MOMOTECH_BUG_CRYSTAL", 1)
            }
        ));

        // ==========================================
        // 界面绘制
        // ==========================================
        new BlockMenuPreset(getId(), "§d物质对撞机") {
            @Override
            public void init() {
                // 画出背景边框
                drawBackground(new CustomItemStack(Material.GRAY_STAINED_GLASS_PANE, " "), new int[]{
                        3, 4, 5, 12, 13, 14, 18, 19, 20, 21, 23, 24, 25
                });
                
                // 左侧输入区提示 (青蓝) - 放在背景槽3和12
                addItem(3, new CustomItemStack(Material.CYAN_STAINED_GLASS_PANE, "§b⬅ 材料输入区", "§7请在此放置配方材料"), (p, s, i, a) -> false);
                addItem(12, new CustomItemStack(Material.CYAN_STAINED_GLASS_PANE, "§b⬅ 材料输入区", "§7请在此放置配方材料"), (p, s, i, a) -> false);
                
                // 右侧输出区提示 (绿色) - 放在背景槽5和14
                addItem(5, new CustomItemStack(Material.LIME_STAINED_GLASS_PANE, "§a产物输出区 ➡", "§7机器运行后产物出现于此"), (p, s, i, a) -> false);
                addItem(14, new CustomItemStack(Material.LIME_STAINED_GLASS_PANE, "§a产物输出区 ➡", "§7机器运行后产物出现于此"), (p, s, i, a) -> false);

                // 状态显示
                addItem(4, new CustomItemStack(Material.LIGHT_BLUE_STAINED_GLASS_PANE, "§b下界之星库存"), (p, s, i, a) -> false);
                addItem(13, new CustomItemStack(Material.REDSTONE_BLOCK, "§c电力状态"), (p, s, i, a) -> false);

                // 【智能配方书】26号槽位
                addItem(26, new CustomItemStack(Material.BOOK, "§e点击查看支持的配方"), (player, slot, itemStack, clickAction) -> {
                    player.sendMessage("§d====== 物质对撞机配方 ======");
                    
                    for (ColliderRecipe r : recipes) {
                        StringBuilder inputStr = new StringBuilder();
                        for (int i = 0; i < r.inputs.length; i++) {
                            inputStr.append(getName(r.inputs[i]));
                            if (i < r.inputs.length - 1) inputStr.append(" §7+ ");
                        }

                        StringBuilder outputStr = new StringBuilder();
                        for (int i = 0; i < r.outputs.length; i++) {
                            outputStr.append(getName(r.outputs[i]));
                            if (i < r.outputs.length - 1) outputStr.append(" §7+ ");
                        }

                        player.sendMessage("§b▶ " + inputStr + " §f➜ " + outputStr);
                    }
                    
                    player.sendMessage("§d============================");
                    player.sendMessage("§e每次合成消耗: §c1个下界之星 §7与 §c" + ENERGY_CONSUMPTION + "J §7电量");
                    return false; 
                });
            }

            @Override
            public boolean canOpen(@Nonnull Block block, @Nonnull Player player) { return true; }

            @Override
            public int[] getSlotsAccessedByItemTransport(ItemTransportFlow flow) {
                if (flow == ItemTransportFlow.INSERT) return INPUT_SLOTS; 
                if (flow == ItemTransportFlow.WITHDRAW) return OUTPUT_SLOTS; 
                return new int[0];
            }
        };

        // 右键打开
        addItemHandler((BlockUseHandler) e -> {
            e.cancel();
            BlockMenu menu = BlockStorage.getInventory(e.getClickedBlock().get());
            if (menu != null) menu.open(e.getPlayer());
        });

        // 破坏掉落（只掉落输入、输出和下界之星，不会掉落玻璃板）
        addItemHandler(new BlockBreakHandler(false, false) {
            @Override
            public void onPlayerBreak(BlockBreakEvent e, ItemStack item, List<ItemStack> drops) {
                BlockMenu inv = BlockStorage.getInventory(e.getBlock());
                if (inv != null) {
                    inv.dropItems(e.getBlock().getLocation(), INPUT_SLOTS);
                    inv.dropItems(e.getBlock().getLocation(), OUTPUT_SLOTS);
                    inv.dropItems(e.getBlock().getLocation(), new int[]{STAR_SLOT});
                }
            }
        });

        // ==========================================
        // 机器运转逻辑
        // ==========================================
        addItemHandler(new BlockTicker() {
            @Override
            public boolean isSynchronized() { return true; }

            @Override
            public void tick(Block b, SlimefunItem sfItem, Config data) {
                BlockMenu inv = BlockStorage.getInventory(b);
                if (inv == null) return;

                ItemStack netherStar = inv.getItemInSlot(STAR_SLOT);
                int charge = getChargeManual(b);
                boolean hasEnergy = charge >= ENERGY_CONSUMPTION;

                // 刷新状态 UI
                if (hasEnergy) {
                    inv.replaceExistingItem(13, new CustomItemStack(Material.LAPIS_BLOCK, "§a电量充足 (" + charge + " J)"));
                } else {
                    inv.replaceExistingItem(13, new CustomItemStack(Material.REDSTONE_BLOCK, "§c电力不足 (" + charge + " / " + ENERGY_CONSUMPTION + " J)"));
                }

                if (netherStar != null && netherStar.getType() == Material.NETHER_STAR) {
                    inv.replaceExistingItem(4, new CustomItemStack(Material.BLUE_STAINED_GLASS_PANE, "§b下界之星: §f" + netherStar.getAmount()));
                } else {
                    inv.replaceExistingItem(4, new CustomItemStack(Material.LIGHT_BLUE_STAINED_GLASS_PANE, "§b下界之星: §c未放入"));
                }

                boolean hasStar = netherStar != null && netherStar.getType() == Material.NETHER_STAR && netherStar.getAmount() > 0;

                if (!hasStar) return;

                // 遍历配方的核心逻辑
                ColliderRecipe matchedRecipe = null;
                for (ColliderRecipe r : recipes) {
                    if (hasIngredients(inv, r.inputs)) {
                        matchedRecipe = r;
                        break; 
                    }
                }

                if (matchedRecipe != null) {
                    if (hasEnergy) {
                        // 判断是否能装下所有产物
                        if (canFitOutput(inv, matchedRecipe.outputs)) {
                            
                            // 开始合成
                            setChargeManual(b, charge - ENERGY_CONSUMPTION);
                            consumeIngredients(inv, matchedRecipe.inputs);
                            inv.consumeItem(STAR_SLOT, 1); // 消耗下界之星
                            pushOutput(inv, matchedRecipe.outputs); // 把多产物塞进去
                        }
                    }
                }
            }
        });
    }

    // ==========================================
    // 辅助算法：智能物品名字提取器 (保留原本颜色)
    // ==========================================
    private String getName(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) return "空";
        
        String name;
        if (item.hasItemMeta() && item.getItemMeta().hasDisplayName()) {
            // 直接提取原始名字，完美保留附属的中文与排版
            name = item.getItemMeta().getDisplayName();
        } else {
            name = "§f" + item.getType().name().toLowerCase().replace("_", " ");
        }

        if (item.getAmount() > 1) {
            name += " §ex" + item.getAmount();
        }
        
        return name;
    }

    // ==========================================
    // 辅助算法：检查材料
    // ==========================================
    private boolean hasIngredients(BlockMenu inv, ItemStack[] requiredItems) {
        List<ItemStack> available = new ArrayList<>();
        for (int slot : INPUT_SLOTS) {
            ItemStack item = inv.getItemInSlot(slot);
            if (item != null && item.getType() != Material.AIR) available.add(item.clone());
        }

        for (ItemStack req : requiredItems) {
            int needed = req.getAmount();
            for (ItemStack avail : available) {
                if (avail.isSimilar(req)) {
                    int take = Math.min(needed, avail.getAmount());
                    needed -= take;
                    avail.setAmount(avail.getAmount() - take);
                    if (needed <= 0) break;
                }
            }
            if (needed > 0) return false;
        }
        return true;
    }

    private void consumeIngredients(BlockMenu inv, ItemStack[] requiredItems) {
        for (ItemStack req : requiredItems) {
            int needed = req.getAmount();
            for (int slot : INPUT_SLOTS) {
                ItemStack item = inv.getItemInSlot(slot);
                if (item != null && item.isSimilar(req)) {
                    int take = Math.min(needed, item.getAmount());
                    inv.consumeItem(slot, take);
                    needed -= take;
                    if (needed <= 0) break;
                }
            }
        }
    }

    // ==========================================
    // 辅助算法：判断是否能装下【多种不同】的产物
    // ==========================================
    private boolean canFitOutput(BlockMenu inv, ItemStack[] outputs) {
        if (outputs == null || outputs.length == 0) return true;

        ItemStack[] simulatedSlots = new ItemStack[OUTPUT_SLOTS.length];
        for (int i = 0; i < OUTPUT_SLOTS.length; i++) {
            ItemStack item = inv.getItemInSlot(OUTPUT_SLOTS[i]);
            if (item != null && item.getType() != Material.AIR) simulatedSlots[i] = item.clone();
        }

        for (ItemStack out : outputs) {
            int remainingToPlace = out.getAmount();
            for (int i = 0; i < simulatedSlots.length; i++) {
                if (simulatedSlots[i] != null && simulatedSlots[i].isSimilar(out)) {
                    int space = simulatedSlots[i].getMaxStackSize() - simulatedSlots[i].getAmount();
                    int place = Math.min(space, remainingToPlace);
                    simulatedSlots[i].setAmount(simulatedSlots[i].getAmount() + place);
                    remainingToPlace -= place;
                    if (remainingToPlace <= 0) break;
                }
            }
            if (remainingToPlace > 0) {
                for (int i = 0; i < simulatedSlots.length; i++) {
                    if (simulatedSlots[i] == null) {
                        ItemStack newItem = out.clone();
                        newItem.setAmount(remainingToPlace);
                        simulatedSlots[i] = newItem;
                        remainingToPlace = 0;
                        break;
                    }
                }
            }
            if (remainingToPlace > 0) return false;
        }
        return true;
    }

    // ==========================================
    // 辅助算法：把【多种不同】的产物塞进去
    // ==========================================
    private void pushOutput(BlockMenu inv, ItemStack[] outputs) {
        if (outputs == null || outputs.length == 0) return;

        for (ItemStack out : outputs) {
            int remainingToPlace = out.getAmount();
            
            for (int slot : OUTPUT_SLOTS) {
                ItemStack item = inv.getItemInSlot(slot);
                if (item != null && item.isSimilar(out)) {
                    int space = item.getMaxStackSize() - item.getAmount();
                    int place = Math.min(space, remainingToPlace);
                    item.setAmount(item.getAmount() + place);
                    inv.replaceExistingItem(slot, item);
                    remainingToPlace -= place;
                    if (remainingToPlace <= 0) break;
                }
            }
            if (remainingToPlace > 0) {
                for (int slot : OUTPUT_SLOTS) {
                    ItemStack item = inv.getItemInSlot(slot);
                    if (item == null || item.getType() == Material.AIR) {
                        ItemStack newItem = out.clone();
                        newItem.setAmount(remainingToPlace);
                        inv.replaceExistingItem(slot, newItem);
                        remainingToPlace = 0;
                        break;
                    }
                }
            }
        }
    }

    // 电量读写
    private int getChargeManual(Block b) {
        String chargeStr = BlockStorage.getLocationInfo(b.getLocation(), "energy-charge");
        if (chargeStr != null) {
            try { return Integer.parseInt(chargeStr); } catch (NumberFormatException ignored) {}
        }
        return 0;
    }

    private void setChargeManual(Block b, int charge) {
        BlockStorage.addBlockInfo(b, "energy-charge", String.valueOf(Math.max(0, charge)), false);
    }

    @Override
    public int getCapacity() { return CAPACITY; }

    @Override
    public EnergyNetComponentType getEnergyComponentType() { return EnergyNetComponentType.CONSUMER; }
}