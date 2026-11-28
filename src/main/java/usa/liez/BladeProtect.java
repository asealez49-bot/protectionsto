package usa.liez;

import cn.nukkit.command.Command;
import cn.nukkit.plugin.PluginBase;
import cn.nukkit.utils.Config;

public class BladeProtect extends PluginBase {
   private Config config;
   private DatabaseManager databaseManager;
   private BlockManager blockManager;
   private RegionManager regionManager;
   private EventListener eventListener;
   private CommandHandler commandHandler;
   private LanguageManager languageManager;

   public void onEnable() {
      this.saveDefaultConfig();
      this.config = this.getConfig();
      
      // Инициализируем менеджер языков
      this.languageManager = new LanguageManager(this);
      
      // Инициализируем менеджер базы данных
      this.databaseManager = new DatabaseManager(this);
      
      // Инициализируем менеджер блоков
      this.blockManager = new BlockManager(this, this.databaseManager);
      
      this.regionManager = new RegionManager(this, this.config, this.databaseManager);
      this.eventListener = new EventListener(this, this.regionManager);
      this.commandHandler = new CommandHandler(this, this.regionManager, this.eventListener);
      this.getServer().getPluginManager().registerEvents(this.eventListener, this);
      Command existingCommand = this.getServer().getCommandMap().getCommand("rg");
      if (existingCommand != null) {
         this.getServer().getCommandMap().getCommands().remove("rg");
      }

      boolean registered = this.getServer().getCommandMap().register("rg", this.commandHandler);
   }

   public void onDisable() {
      if (this.regionManager != null) {
         this.regionManager.saveRegions();
      }
      if (this.databaseManager != null) {
         this.databaseManager.closeConnection();
      }
   }

   public Config getPluginConfig() {
      return this.config;
   }

   public DatabaseManager getDatabaseManager() {
      return this.databaseManager;
   }

   public BlockManager getBlockManager() {
      return this.blockManager;
   }

   public LanguageManager getLanguageManager() {
      return this.languageManager;
   }
}
