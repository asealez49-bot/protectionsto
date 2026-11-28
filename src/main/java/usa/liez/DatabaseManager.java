package usa.liez;

import cn.nukkit.plugin.PluginBase;
import me.hteppl.data.database.SQLiteDatabase;
import org.sql2o.Connection;
import org.sql2o.Sql2o;
import java.util.ArrayList;
import java.util.List;

public class DatabaseManager {
    private final PluginBase plugin;
    private SQLiteDatabase database;

    public DatabaseManager(PluginBase plugin) {
        this.plugin = plugin;
        initializeDatabase();
    }

    private void initializeDatabase() {
        try {
            // Создаем папку для данных если её нет
            if (!plugin.getDataFolder().exists()) {
                plugin.getDataFolder().mkdirs();
            }

            // Инициализируем SQLite базу данных через DataManager
            this.database = new SQLiteDatabase("bladeprotect");

            // Создаем таблицы
            createTables();

        } catch (Exception e) {
            plugin.getLogger().error("Ошибка при инициализации базы данных: " + e.getMessage());
        }
    }

    private void createTables() {
        String createBlocksTable = """
            CREATE TABLE IF NOT EXISTS blocks (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                x INTEGER NOT NULL,
                y INTEGER NOT NULL,
                z INTEGER NOT NULL,
                world TEXT NOT NULL,
                block_id TEXT NOT NULL,
                block_data INTEGER DEFAULT 0,
                placed_by TEXT,
                placed_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                UNIQUE(x, y, z, world)
            )
            """;

        String createRegionsTable = """
            CREATE TABLE IF NOT EXISTS regions (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                region_key TEXT UNIQUE NOT NULL,
                owner TEXT NOT NULL,
                x INTEGER NOT NULL,
                y INTEGER NOT NULL,
                z INTEGER NOT NULL,
                world TEXT NOT NULL,
                radius INTEGER NOT NULL,
                created_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            )
            """;

        String createRegionMembersTable = """
            CREATE TABLE IF NOT EXISTS region_members (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                region_key TEXT NOT NULL,
                member_name TEXT NOT NULL,
                added_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                UNIQUE(region_key, member_name),
                FOREIGN KEY (region_key) REFERENCES regions(region_key) ON DELETE CASCADE
            )
            """;

        try {
            database.executeScheme(createBlocksTable);
            database.executeScheme(createRegionsTable);
            database.executeScheme(createRegionMembersTable);
        } catch (Exception e) {
            plugin.getLogger().error("Ошибка при создании таблиц: " + e.getMessage());
        }
    }

    // Методы для работы с блоками
    public void saveBlock(int x, int y, int z, String world, String blockId, int blockData, String placedBy) {
        if (database == null) {
            return;
        }

        String sql = "INSERT OR REPLACE INTO blocks (x, y, z, world, block_id, block_data, placed_by) VALUES (:x, :y, :z, :world, :blockId, :blockData, :placedBy)";

        try (Connection connection = database.openConnection()) {
            connection.createQuery(sql)
                .addParameter("x", x)
                .addParameter("y", y)
                .addParameter("z", z)
                .addParameter("world", world)
                .addParameter("blockId", blockId)
                .addParameter("blockData", blockData)
                .addParameter("placedBy", placedBy)
                .executeUpdate();
        } catch (Exception e) {
            plugin.getLogger().error("Ошибка при сохранении блока: " + e.getMessage());
        }
    }

    public void removeBlock(int x, int y, int z, String world) {
        if (database == null) {
            return;
        }

        String sql = "DELETE FROM blocks WHERE x = :x AND y = :y AND z = :z AND world = :world";

        try (Connection connection = database.openConnection()) {
            connection.createQuery(sql)
                .addParameter("x", x)
                .addParameter("y", y)
                .addParameter("z", z)
                .addParameter("world", world)
                .executeUpdate();
        } catch (Exception e) {
            plugin.getLogger().error("Ошибка при удалении блока: " + e.getMessage());
        }
    }

    public boolean isBlockExists(int x, int y, int z, String world) {
        if (database == null) {
            return false;
        }

        String sql = "SELECT COUNT(*) FROM blocks WHERE x = :x AND y = :y AND z = :z AND world = :world";

        try (Connection connection = database.openConnection()) {
            Integer count = connection.createQuery(sql)
                .addParameter("x", x)
                .addParameter("y", y)
                .addParameter("z", z)
                .addParameter("world", world)
                .executeScalar(Integer.class);
            return count != null && count > 0;
        } catch (Exception e) {
            plugin.getLogger().error("Ошибка при проверке существования блока: " + e.getMessage());
        }
        return false;
    }

    public String getBlockPlacedBy(int x, int y, int z, String world) {
        if (database == null) {
            return null;
        }

        String sql = "SELECT placed_by FROM blocks WHERE x = :x AND y = :y AND z = :z AND world = :world";

        try (Connection connection = database.openConnection()) {
            return connection.createQuery(sql)
                .addParameter("x", x)
                .addParameter("y", y)
                .addParameter("z", z)
                .addParameter("world", world)
                .executeScalar(String.class);
        } catch (Exception e) {
            plugin.getLogger().error("Ошибка при получении информации о блоке: " + e.getMessage());
        }
        return null;
    }

    // Методы для работы с регионами
    public void saveRegion(String regionKey, String owner, int x, int y, int z, String world, int radius) {
        if (database == null) {
            return;
        }

        String sql = "INSERT OR REPLACE INTO regions (region_key, owner, x, y, z, world, radius) VALUES (:regionKey, :owner, :x, :y, :z, :world, :radius)";

        try (Connection connection = database.openConnection()) {
            connection.createQuery(sql)
                .addParameter("regionKey", regionKey)
                .addParameter("owner", owner)
                .addParameter("x", x)
                .addParameter("y", y)
                .addParameter("z", z)
                .addParameter("world", world)
                .addParameter("radius", radius)
                .executeUpdate();
        } catch (Exception e) {
            plugin.getLogger().error("Ошибка при сохранении региона: " + e.getMessage());
        }
    }

    public void removeRegion(String regionKey) {
        if (database == null) {
            return;
        }

        // Сначала удаляем участников региона (иначе останутся висячие записи,
        // т.к. SQLite по умолчанию не включает PRAGMA foreign_keys)
        String deleteMembersSql = "DELETE FROM region_members WHERE region_key = :regionKey";
        try (Connection connection = database.openConnection()) {
            connection.createQuery(deleteMembersSql)
                .addParameter("regionKey", regionKey)
                .executeUpdate();
        } catch (Exception e) {
            plugin.getLogger().error("Ошибка при удалении участников региона: " + e.getMessage());
        }

        // Затем сам регион
        String sql = "DELETE FROM regions WHERE region_key = :regionKey";
        try (Connection connection = database.openConnection()) {
            connection.createQuery(sql)
                .addParameter("regionKey", regionKey)
                .executeUpdate();
        } catch (Exception e) {
            plugin.getLogger().error("Ошибка при удалении региона: " + e.getMessage());
        }
    }

    public List<Region> loadAllRegions() {
        List<Region> regions = new ArrayList<>();

        if (database == null) {
            return regions;
        }

        String sql = "SELECT * FROM regions";

        try (Connection connection = database.openConnection()) {
            List<org.sql2o.data.Row> rows = connection.createQuery(sql).executeAndFetchTable().rows();

            for (org.sql2o.data.Row row : rows) {
                String regionKey = row.getString("region_key");
                String owner = row.getString("owner");
                int x = row.getInteger("x");
                int y = row.getInteger("y");
                int z = row.getInteger("z");
                String world = row.getString("world");
                int radius = row.getInteger("radius");

                // Загружаем участников региона
                List<String> members = loadRegionMembers(regionKey);

                Region region = new Region(owner, x, y, z, world, radius, members);
                regions.add(region);
            }
        } catch (Exception e) {
            plugin.getLogger().error("Ошибка при загрузке регионов: " + e.getMessage());
        }

        return regions;
    }

    public void saveRegionMembers(String regionKey, List<String> members) {
        if (database == null) {
            return;
        }

        // Сначала удаляем всех участников
        String deleteSql = "DELETE FROM region_members WHERE region_key = :regionKey";
        try (Connection connection = database.openConnection()) {
            connection.createQuery(deleteSql)
                .addParameter("regionKey", regionKey)
                .executeUpdate();
        } catch (Exception e) {
            plugin.getLogger().error("Ошибка при удалении участников региона: " + e.getMessage());
            return;
        }

        // Добавляем новых участников
        String insertSql = "INSERT INTO region_members (region_key, member_name) VALUES (:regionKey, :memberName)";
        try (Connection connection = database.openConnection()) {
            for (String member : members) {
                connection.createQuery(insertSql)
                    .addParameter("regionKey", regionKey)
                    .addParameter("memberName", member)
                    .executeUpdate();
            }
        } catch (Exception e) {
            plugin.getLogger().error("Ошибка при сохранении участников региона: " + e.getMessage());
        }
    }

    private List<String> loadRegionMembers(String regionKey) {
        List<String> members = new ArrayList<>();

        if (database == null) {
            return members;
        }

        String sql = "SELECT member_name FROM region_members WHERE region_key = :regionKey";

        try (Connection connection = database.openConnection()) {
            List<String> memberList = connection.createQuery(sql)
                .addParameter("regionKey", regionKey)
                .executeScalarList(String.class);
            members.addAll(memberList);
        } catch (Exception e) {
            plugin.getLogger().error("Ошибка при загрузке участников региона: " + e.getMessage());
        }

        return members;
    }

    // Дополнительные методы для работы с блоками
    public List<BlockInfo> getBlocksInWorld(String world) {
        List<BlockInfo> blocks = new ArrayList<>();

        if (database == null) {
            return blocks;
        }

        String sql = "SELECT * FROM blocks WHERE world = :world";

        try (Connection connection = database.openConnection()) {
            List<org.sql2o.data.Row> rows = connection.createQuery(sql)
                .addParameter("world", world)
                .executeAndFetchTable().rows();

            for (org.sql2o.data.Row row : rows) {
                BlockInfo blockInfo = new BlockInfo(
                    row.getInteger("x"),
                    row.getInteger("y"),
                    row.getInteger("z"),
                    row.getString("world"),
                    row.getString("block_id"),
                    row.getInteger("block_data"),
                    row.getString("placed_by"),
                    row.getLong("placed_time")
                );
                blocks.add(blockInfo);
            }
        } catch (Exception e) {
            plugin.getLogger().error("Ошибка при получении блоков в мире: " + e.getMessage());
        }

        return blocks;
    }

    public List<BlockInfo> getBlocksByPlayer(String playerName) {
        List<BlockInfo> blocks = new ArrayList<>();

        if (database == null) {
            return blocks;
        }

        String sql = "SELECT * FROM blocks WHERE placed_by = :placedBy";

        try (Connection connection = database.openConnection()) {
            List<org.sql2o.data.Row> rows = connection.createQuery(sql)
                .addParameter("placedBy", playerName)
                .executeAndFetchTable().rows();

            for (org.sql2o.data.Row row : rows) {
                BlockInfo blockInfo = new BlockInfo(
                    row.getInteger("x"),
                    row.getInteger("y"),
                    row.getInteger("z"),
                    row.getString("world"),
                    row.getString("block_id"),
                    row.getInteger("block_data"),
                    row.getString("placed_by"),
                    row.getLong("placed_time")
                );
                blocks.add(blockInfo);
            }
        } catch (Exception e) {
            plugin.getLogger().error("Ошибка при получении блоков игрока: " + e.getMessage());
        }

        return blocks;
    }

    public int getBlockCountInWorld(String world) {
        if (database == null) {
            return 0;
        }

        String sql = "SELECT COUNT(*) FROM blocks WHERE world = :world";

        try (Connection connection = database.openConnection()) {
            Integer count = connection.createQuery(sql)
                .addParameter("world", world)
                .executeScalar(Integer.class);
            return count != null ? count : 0;
        } catch (Exception e) {
            plugin.getLogger().error("Ошибка при подсчете блоков в мире: " + e.getMessage());
        }

        return 0;
    }

    public int getBlockCountByPlayer(String playerName) {
        if (database == null) {
            return 0;
        }

        String sql = "SELECT COUNT(*) FROM blocks WHERE placed_by = :placedBy";

        try (Connection connection = database.openConnection()) {
            Integer count = connection.createQuery(sql)
                .addParameter("placedBy", playerName)
                .executeScalar(Integer.class);
            return count != null ? count : 0;
        } catch (Exception e) {
            plugin.getLogger().error("Ошибка при подсчете блоков игрока: " + e.getMessage());
        }

        return 0;
    }

    public boolean isSQLiteAvailable() {
        return database != null;
    }

    public void closeConnection() {
        // DataManager автоматически управляет соединениями
    }

    // Класс для хранения информации о блоке
    public static class BlockInfo {
        public final int x, y, z;
        public final String world;
        public final String blockId;
        public final int blockData;
        public final String placedBy;
        public final long placedTime;

        public BlockInfo(int x, int y, int z, String world, String blockId, int blockData, String placedBy, long placedTime) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.world = world;
            this.blockId = blockId;
            this.blockData = blockData;
            this.placedBy = placedBy;
            this.placedTime = placedTime;
        }
    }
}