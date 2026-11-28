package usa.liez;

import cn.nukkit.plugin.PluginBase;
import cn.nukkit.utils.Config;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class RegionManager {
   private final Config config;
   private final DatabaseManager databaseManager;
   private final Object2ObjectMap<String, Integer> protectedBlocks;
   private final Object2ObjectMap<String, Region> regions;
   private final PluginBase plugin;

   public RegionManager(PluginBase plugin, Config config, DatabaseManager databaseManager) {
      this.plugin = plugin;
      this.config = config;
      this.databaseManager = databaseManager;
      this.protectedBlocks = new Object2ObjectOpenHashMap();
      this.regions = new Object2ObjectOpenHashMap();
      this.loadProtectedBlocks();
      this.loadRegions();
   }

   private void loadProtectedBlocks() {
      Map<String, Object> blocks = this.config.getSection("protected-blocks");
      for (Map.Entry<String, Object> entry : blocks.entrySet()) {
         this.protectedBlocks.put(entry.getKey(), (Integer) entry.getValue());
      }
   }

   private void loadRegions() {
      this.regions.clear();
      List<Region> loadedRegions = this.databaseManager.loadAllRegions();

      for (Region region : loadedRegions) {
         // Единый ключ региона: owner_x_y_z_world
         String regionKey = buildRegionKey(region.owner, region.x, region.y, region.z, region.world);
         this.regions.put(regionKey, region);
      }
   }

   /** Единый формат ключа региона. Используется везде (создание, загрузка, удаление). */
   public static String buildRegionKey(String owner, int x, int y, int z, String world) {
      return owner + "_" + x + "_" + y + "_" + z + "_" + world;
   }

   public void saveRegions() {
      for (Map.Entry<String, Region> entry : this.regions.entrySet()) {
         Region region = entry.getValue();
         String regionKey = entry.getKey();

         this.databaseManager.saveRegion(regionKey, region.owner, region.x, region.y, region.z, region.world, region.radius);
         this.databaseManager.saveRegionMembers(regionKey, region.members);
      }
   }

   public boolean isProtectedBlock(String blockId) {
      return this.protectedBlocks.containsKey(blockId);
   }

   public boolean isBlockProtected(int x, int y, int z, String world) {
      return this.databaseManager.isBlockExists(x, y, z, world);
   }

   public int getRadius(String blockId) {
      Integer radius = this.protectedBlocks.get(blockId);
      return radius != null ? radius : 0;
   }

   public Region getRegionAt(int x, int y, int z, String world) {
      for (Region region : this.regions.values()) {
         if (region.isInRegion(x, y, z, world)) {
            return region;
         }
      }
      return null;
   }

   public boolean isRegionOverlapping(int x, int y, int z, String world, int radius) {
      for (Region region : this.regions.values()) {
         if (!region.world.equals(world)) continue;
         if (Math.abs(region.x - x) > region.radius + radius) continue;
         if (Math.abs(region.y - y) > region.radius + radius) continue;
         if (Math.abs(region.z - z) > region.radius + radius) continue;
         return true;
      }
      return false;
   }

   public void addRegion(String key, Region region) {
      this.regions.put(key, region);
      this.saveRegions();
   }

   public void removeRegion(String key) {
      this.regions.remove(key);
      this.databaseManager.removeRegion(key);
   }

   /**
    * Удаляет абсолютно все регионы указанного игрока (по владельцу).
    * Удаляет из памяти и из БД (регионы + участники).
    *
    * @param ownerName ник владельца (регистронезависимо)
    * @return количество удалённых регионов
    */
   public int removeAllRegionsByOwner(String ownerName) {
      List<String> keysToRemove = new ArrayList<>();

      for (Map.Entry<String, Region> entry : this.regions.entrySet()) {
         if (entry.getValue().owner.equalsIgnoreCase(ownerName)) {
            keysToRemove.add(entry.getKey());
         }
      }

      for (String key : keysToRemove) {
         this.regions.remove(key);
         this.databaseManager.removeRegion(key);
      }

      return keysToRemove.size();
   }

   public int countPlayerRegions(String playerName) {
      int count = 0;
      for (Region region : this.regions.values()) {
         if (region.owner.equals(playerName)) {
            ++count;
         }
      }
      return count;
   }

   public Object2ObjectMap<String, Region> getRegions() {
      return this.regions;
   }

   public DatabaseManager getDatabaseManager() {
      return this.databaseManager;
   }
}