package usa.liez;

import cn.nukkit.Player;
import cn.nukkit.command.Command;
import cn.nukkit.command.CommandSender;
import cn.nukkit.utils.TextFormat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Iterator;

public class CommandHandler extends Command {
   private final BladeProtect plugin;
   private final RegionManager regionManager;
   private final EventListener eventListener;

   public CommandHandler(BladeProtect plugin, RegionManager regionManager, EventListener eventListener) {
      super("rg", "Управление регионами BladeProtect", "/rg <add|del|info|help|toggle|deladm>");
      this.plugin = plugin;
      this.regionManager = regionManager;
      this.eventListener = eventListener;
   }

   public boolean execute(CommandSender sender, String label, String[] args) {
      if (!(sender instanceof Player)) {
         sender.sendMessage(TextFormat.colorize(this.plugin.getLanguageManager().getMessage("only-players")));
         return true;
      }

      Player player = (Player) sender;

      if (args.length == 0) {
         this.showHelp(player);
         return true;
      }

      String command = args[0].toLowerCase();

      if (command.equals("add")) {
         if (args.length < 2) {
            player.sendMessage(TextFormat.colorize(this.plugin.getLanguageManager().getMessage("add-usage")));
            return true;
         }
         this.addMember(player, args[1]);
      } else if (command.equals("del")) {
         if (args.length < 2) {
            player.sendMessage(TextFormat.colorize(this.plugin.getLanguageManager().getMessage("del-usage")));
            return true;
         }
         this.removeMember(player, args[1]);
      } else if (command.equals("info")) {
         this.showRegionInfo(player);
      } else if (command.equals("help")) {
         this.showHelp(player);
      } else if (command.equals("toggle")) {
         this.toggleProtection(player);
      } else if (command.equals("deladm")) {
         if (!player.isOp() && !player.hasPermission("bladeprotect.admin")) {
            player.sendMessage(TextFormat.colorize("§cУ вас нет прав на эту команду."));
            return true;
         }
         if (args.length < 2) {
            player.sendMessage(TextFormat.colorize("§cИспользование: /rg deladm <ник>"));
            return true;
         }
         this.deleteAllPlayerRegions(player, args[1]);
      } else {
         this.showHelp(player);
      }

      return true;
   }

   private void addMember(Player player, String target) {
      Region region = this.regionManager.getRegionAt((int) player.getX(), (int) player.getY(), (int) player.getZ(), player.getLevel().getName());
      if (region != null && region.owner.equals(player.getName())) {
         if (!region.members.contains(target)) {
            region.members.add(target);
            player.sendMessage(TextFormat.colorize(this.plugin.getLanguageManager().getMessage("member-added").replace("{player}", target)));
         } else {
            player.sendMessage(TextFormat.colorize(this.plugin.getLanguageManager().getMessage("member-already-added")));
         }
      } else {
         player.sendMessage(TextFormat.colorize(this.plugin.getLanguageManager().getMessage("not-owner")));
      }
   }

   private void removeMember(Player player, String target) {
      Region region = this.regionManager.getRegionAt((int) player.getX(), (int) player.getY(), (int) player.getZ(), player.getLevel().getName());
      if (region != null && region.owner.equals(player.getName())) {
         if (region.members.remove(target)) {
            player.sendMessage(TextFormat.colorize(this.plugin.getLanguageManager().getMessage("member-removed").replace("{player}", target)));
         } else {
            player.sendMessage(TextFormat.colorize(this.plugin.getLanguageManager().getMessage("member-not-found")));
         }
      } else {
         player.sendMessage(TextFormat.colorize(this.plugin.getLanguageManager().getMessage("not-owner")));
      }
   }

   private void showRegionInfo(Player player) {
      Region region = this.regionManager.getRegionAt((int) player.getX(), (int) player.getY(), (int) player.getZ(), player.getLevel().getName());
      if (region == null) {
         player.sendMessage(TextFormat.colorize(this.plugin.getLanguageManager().getMessage("no-region")));
      } else {
         String info = this.plugin.getLanguageManager().getMessage("region-info")
                 .replace("{owner}", region.owner)
                 .replace("{x}", String.valueOf(region.x))
                 .replace("{y}", String.valueOf(region.y))
                 .replace("{z}", String.valueOf(region.z))
                 .replace("{world}", region.world)
                 .replace("{radius}", String.valueOf(region.radius))
                 .replace("{members}", String.join(", ", region.members));
         player.sendMessage(TextFormat.colorize(info));
      }
   }

   private void toggleProtection(Player player) {
      boolean currentState = eventListener.isProtectionEnabled(player);
      boolean newState = !currentState;
      eventListener.setProtectionEnabled(player, newState);

      if (newState) {
         player.sendMessage(TextFormat.colorize(this.plugin.getLanguageManager().getMessage("toggle-enabled")));
      } else {
         player.sendMessage(TextFormat.colorize(this.plugin.getLanguageManager().getMessage("toggle-disabled")));
      }
   }

   private void showHelp(Player player) {
      String help = this.plugin.getLanguageManager().getMessage("help");
      player.sendMessage(TextFormat.colorize(help));
   }

   private void deleteAllPlayerRegions(Player admin, String targetName) {
      List<String> keysToRemove = new ArrayList<>();

      Iterator<Map.Entry<String, Region>> iterator = this.regionManager.getRegions().entrySet().iterator();
      while (iterator.hasNext()) {
         Map.Entry<String, Region> entry = iterator.next();
         if (entry.getValue().owner.equalsIgnoreCase(targetName)) {
            keysToRemove.add(entry.getKey());
         }
      }

      if (keysToRemove.isEmpty()) {
         admin.sendMessage(TextFormat.colorize("§cУ игрока §e" + targetName + " §cнет регионов."));
         return;
      }

      for (String key : keysToRemove) {
         this.regionManager.removeRegion(key);
      }

      admin.sendMessage(TextFormat.colorize("§aУдалено §e" + keysToRemove.size() + " §aрегион(ов) игрока §e" + targetName + "§a."));
      plugin.getLogger().info("[BladeProtect] " + admin.getName() + " удалил все регионы игрока " + targetName + " (" + keysToRemove.size() + ")");
   }
}