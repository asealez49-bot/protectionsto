package usa.liez;

import cn.nukkit.Player;
import cn.nukkit.block.Block;
import cn.nukkit.event.EventHandler;
import cn.nukkit.event.Listener;
import cn.nukkit.event.block.BlockBreakEvent;
import cn.nukkit.event.block.BlockPlaceEvent;
import cn.nukkit.event.block.BlockPistonEvent;
import cn.nukkit.event.entity.EntityExplodeEvent;
import cn.nukkit.event.player.PlayerInteractEvent;
import cn.nukkit.event.player.PlayerMoveEvent;
import cn.nukkit.utils.TextFormat;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public class EventListener implements Listener {
   private final BladeProtect plugin;
   private final RegionManager regionManager;
   private final Map<Player, Region> lastRegion;
   private final Map<String, Boolean> playerToggleStates = new HashMap<>();

   public EventListener(BladeProtect plugin, RegionManager regionManager) {
      this.plugin = plugin;
      this.regionManager = regionManager;
      this.lastRegion = new HashMap();
   }

   public boolean isProtectionEnabled(Player player) {
      return playerToggleStates.getOrDefault(player.getName(), true);
   }

   public void setProtectionEnabled(Player player, boolean enabled) {
      playerToggleStates.put(player.getName(), enabled);
   }

   @EventHandler
   public void onBlockPlace(BlockPlaceEvent event) {
      Player player = event.getPlayer();
      Block block = event.getBlock();
      int var10000 = block.getId();
      String blockId = var10000 + ":" + block.getDamage();
      
      // Проверяем, включен ли приват у игрока
      if (!isProtectionEnabled(player)) {
         return; // Если приват отключен, не сохраняем блок и не создаем регион
      }
      
      // Сохраняем информацию о размещенном блоке в SQLite только если приват включен
      int x = (int)block.getX();
      int y = (int)block.getY();
      int z = (int)block.getZ();
      String world = block.getLevel().getName();
      
      // Сохраняем блок в базу данных
      this.regionManager.getDatabaseManager().saveBlock(x, y, z, world, blockId, block.getDamage(), player.getName());
      
      if (this.regionManager.isProtectedBlock(blockId)) {
         int radius = this.regionManager.getRadius(blockId);
         String regionKey = x + "_" + y + "_" + z + "_" + world;
         if (this.regionManager.isRegionOverlapping(x, y, z, world, radius)) {
            player.sendMessage(TextFormat.colorize(this.plugin.getLanguageManager().getMessage("region-overlap")));
            event.setCancelled(true);
            return;
         }

         // Проверяем максимальное количество регионов с настраиваемыми правами
         int maxRegions = this.plugin.getPluginConfig().getInt("default-max-regions", 5);
         
         // Проверяем права на неограниченное количество
         if (player.hasPermission("bladeprotect.max.unlimited")) {
            maxRegions = Integer.MAX_VALUE;
         } else {
            // Проверяем настраиваемые права из конфига
            var customPermissions = this.plugin.getPluginConfig().getSection("custom-permissions");
            if (customPermissions != null) {
               for (String permission : customPermissions.getKeys(false)) {
                  if (player.hasPermission(permission)) {
                     int limit = customPermissions.getInt(permission);
                     if (limit > maxRegions) {
                        maxRegions = limit;
                     }
                  }
               }
            }
         }

         if (this.regionManager.countPlayerRegions(player.getName()) >= maxRegions) {
            player.sendMessage(TextFormat.colorize(this.plugin.getLanguageManager().getMessage("max-regions-reached")));
            event.setCancelled(true);
            return;
         }

         this.regionManager.addRegion(regionKey, new Region(player.getName(), x, y, z, world, radius));
         player.sendMessage(TextFormat.colorize(this.plugin.getLanguageManager().getMessage("region-created")));
      }

   }

   @EventHandler
   public void onBlockBreak(BlockBreakEvent event) {
      Player player = event.getPlayer();
      Block block = event.getBlock();
      int x = (int)block.getX();
      int y = (int)block.getY();
      int z = (int)block.getZ();
      String world = block.getLevel().getName();
      int var10000 = block.getId();
      String blockId = var10000 + ":" + block.getDamage();
      String regionKey = x + "_" + y + "_" + z + "_" + world;
      
      // Проверяем, был ли этот блок размещен игроком (есть в базе данных)
      String placedBy = this.regionManager.getDatabaseManager().getBlockPlacedBy(x, y, z, world);
      
      // Удаляем информацию о блоке из SQLite
      this.regionManager.getDatabaseManager().removeBlock(x, y, z, world);
      
      // Проверяем защиту региона только если блок был размещен игроком
      if (placedBy != null) {
         Region region = this.regionManager.getRegionAt(x, y, z, world);
         if (region != null && !region.owner.equals(player.getName()) && !region.members.contains(player.getName())) {
            String msg = this.plugin.getLanguageManager().getMessage("no-break-permission").replace("{owner}", region.owner);
            player.sendMessage(TextFormat.colorize(msg));
            event.setCancelled(true);
            return;
         }
         
         // Удаляем регион только если блок был размещен игроком и это защищенный блок
         if (this.regionManager.isProtectedBlock(blockId)) {
            region = this.regionManager.getRegionAt(x, y, z, world);
            if (region != null && region.owner.equals(player.getName())) {
               this.regionManager.removeRegion(regionKey);
               player.sendMessage(TextFormat.colorize(this.plugin.getLanguageManager().getMessage("region-removed")));
            }
         }
      }
   }

   @EventHandler
   public void onPlayerInteract(PlayerInteractEvent event) {
      Player player = event.getPlayer();
      Block block = event.getBlock();
      int x = (int)block.getX();
      int y = (int)block.getY();
      int z = (int)block.getZ();
      String world = block.getLevel().getName();
      
      // Проверяем, был ли этот блок размещен игроком (есть в базе данных)
      String placedBy = this.regionManager.getDatabaseManager().getBlockPlacedBy(x, y, z, world);
      
      // Защищаем только блоки, размещенные игроками
      if (placedBy != null) {
         Region region = this.regionManager.getRegionAt(x, y, z, world);
         if (region != null && !region.owner.equals(player.getName()) && !region.members.contains(player.getName())) {
            String msg;
            switch(block.getId()) {
            case 54:
            case 146:
               msg = this.plugin.getLanguageManager().getMessage("no-interact-chest").replace("{owner}", region.owner);
               break;
            case 61:
            case 62:
               msg = this.plugin.getLanguageManager().getMessage("no-interact-furnace").replace("{owner}", region.owner);
               break;
            default:
               msg = this.plugin.getLanguageManager().getMessage("no-interact-generic").replace("{owner}", region.owner);
            }

            player.sendMessage(TextFormat.colorize(msg));
            event.setCancelled(true);
         }
      }

   }

   @EventHandler
   public void onPiston(BlockPistonEvent event) {
      // Проверяем все блоки, которые будут двигаться поршнем
      for (Block block : event.getBlocks()) {
         int x = (int)block.getX();
         int y = (int)block.getY();
         int z = (int)block.getZ();
         String world = block.getLevel().getName();
         
         // Проверяем, был ли этот блок размещен игроком
         String placedBy = this.regionManager.getDatabaseManager().getBlockPlacedBy(x, y, z, world);
         
         if (placedBy != null) {
            // Блок был размещен игроком - отменяем движение поршня
            event.setCancelled(true);
            return;
         }
      }
   }

   @EventHandler
   public void onExplosion(EntityExplodeEvent event) {
      Iterator blocks = event.getBlockList().iterator();

      while(blocks.hasNext()) {
         Block block = (Block)blocks.next();
         int x = (int)block.getX();
         int y = (int)block.getY();
         int z = (int)block.getZ();
         String world = block.getLevel().getName();
         
         // Удаляем информацию о разрушенном блоке из SQLite
         this.regionManager.getDatabaseManager().removeBlock(x, y, z, world);
         
         Region region = this.regionManager.getRegionAt(x, y, z, world);
         if (region != null) {
            String regionKey = region.x + "_" + region.y + "_" + region.z + "_" + region.world;
            this.regionManager.removeRegion(regionKey);
         }
      }

   }

   @EventHandler
   public void onPlayerMove(PlayerMoveEvent event) {
      Player player = event.getPlayer();
      int x = (int)player.getX();
      int y = (int)player.getY();
      int z = (int)player.getZ();
      String world = player.getLevel().getName();
      Region currentRegion = this.regionManager.getRegionAt(x, y, z, world);
      Region last = (Region)this.lastRegion.get(player);
      String msg;
      if (currentRegion == null || last != null && last.isInRegion(x, y, z, world)) {
         if (currentRegion == null && last != null) {
            msg = this.plugin.getLanguageManager().getMessage("exit-region").replace("{owner}", last.owner);
            player.sendActionBar(TextFormat.colorize(msg));
            this.lastRegion.remove(player);
         }
      } else {
         msg = this.plugin.getLanguageManager().getMessage("enter-region").replace("{owner}", currentRegion.owner);
         player.sendActionBar(TextFormat.colorize(msg));
         this.lastRegion.put(player, currentRegion);
      }

   }
}
