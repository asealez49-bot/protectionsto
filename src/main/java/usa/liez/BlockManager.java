package usa.liez;

import cn.nukkit.block.Block;
import cn.nukkit.plugin.PluginBase;
import java.util.List;

public class BlockManager {
    private final DatabaseManager databaseManager;
    private final PluginBase plugin;

    public BlockManager(PluginBase plugin, DatabaseManager databaseManager) {
        this.plugin = plugin;
        this.databaseManager = databaseManager;
    }

    /**
     * Сохраняет информацию о блоке в базу данных
     */
    public void saveBlock(Block block, String placedBy) {
        int x = (int) block.getX();
        int y = (int) block.getY();
        int z = (int) block.getZ();
        String world = block.getLevel().getName();
        String blockId = block.getId() + ":" + block.getDamage();
        
        databaseManager.saveBlock(x, y, z, world, blockId, block.getDamage(), placedBy);
    }

    /**
     * Удаляет информацию о блоке из базы данных
     */
    public void removeBlock(Block block) {
        int x = (int) block.getX();
        int y = (int) block.getY();
        int z = (int) block.getZ();
        String world = block.getLevel().getName();
        
        databaseManager.removeBlock(x, y, z, world);
    }

    /**
     * Проверяет, существует ли блок в базе данных
     */
    public boolean isBlockExists(Block block) {
        int x = (int) block.getX();
        int y = (int) block.getY();
        int z = (int) block.getZ();
        String world = block.getLevel().getName();
        
        return databaseManager.isBlockExists(x, y, z, world);
    }

    /**
     * Получает имя игрока, который разместил блок
     */
    public String getBlockPlacedBy(Block block) {
        int x = (int) block.getX();
        int y = (int) block.getY();
        int z = (int) block.getZ();
        String world = block.getLevel().getName();
        
        return databaseManager.getBlockPlacedBy(x, y, z, world);
    }

    /**
     * Получает все блоки в указанном мире
     */
    public List<DatabaseManager.BlockInfo> getBlocksInWorld(String world) {
        return databaseManager.getBlocksInWorld(world);
    }

    /**
     * Получает все блоки, размещенные указанным игроком
     */
    public List<DatabaseManager.BlockInfo> getBlocksByPlayer(String playerName) {
        return databaseManager.getBlocksByPlayer(playerName);
    }

    /**
     * Получает количество блоков в указанном мире
     */
    public int getBlockCountInWorld(String world) {
        return databaseManager.getBlockCountInWorld(world);
    }

    /**
     * Получает количество блоков, размещенных указанным игроком
     */
    public int getBlockCountByPlayer(String playerName) {
        return databaseManager.getBlockCountByPlayer(playerName);
    }
} 