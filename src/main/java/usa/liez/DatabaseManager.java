package usa.liez;

import cn.nukkit.plugin.PluginBase;
import org.sql2o.Connection;
import org.sql2o.Sql2o;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class DatabaseManager {
    private final PluginBase plugin;
    private Sql2o sql2o;
    private boolean available = false;

    public DatabaseManager(PluginBase plugin) {
        this.plugin = plugin;
        initializeDatabase();
    }

    private void initializeDatabase() {
        try {
            if (!plugin.getDataFolder().exists()) {
                plugin.getDataFolder().mkdirs();
            }

            File dbFile = new File(plugin.getDataFolder(), "bladeprotect.db");
            plugin.getLogger().info("[BladeProtect] Инициализация БД: " + dbFile.getAbsolutePath());

            // Проверяем, что драйвер SQLite вообще доступен
            try {
                Class.forName("org.sqlite.JDBC");
                plugin.getLogger().info("[BladeProtect] Драйвер SQLite найден.");
            } catch (ClassNotFoundException e) {
                plugin.getLogger().error("[BladeProtect] Драйвер SQLite НЕ найден! Проверь, что sqlite-jdbc в jar'е.");
                return;
            }

            this.sql2o = new Sql2o(
                    "jdbc:sqlite:" + dbFile.getAbsolutePath(),
                    null, null
            );

            boolean ok = createTables();
            if (ok) {
                available = true;
                plugin.getLogger().info("[BladeProtect] База данных успешно инициализирована.");
            } else {
                plugin.getLogger().error("[BladeProtect] Не удалось создать таблицы. Плагин будет работать без сохранения данных.");
            }
        } catch (Exception e) {
            plugin.getLogger().error("[BladeProtect] Ошибка при инициализации базы данных: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private boolean createTables() {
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
                UNIQUE(region_key, member_name)
            )
            """;

        try (Connection connection = sql2o.open()) {
            connection.createQuery(createBlocksTable).executeUpdate();
            plugin.getLogger().info("[BladeProtect] Таблица blocks создана/проверена.");

            connection.createQuery(createRegionsTable).executeUpdate();
            plugin.getLogger().info("[BladeProtect] Таблица regions создана/проверена.");

            connection.createQuery(createRegionMembersTable).executeUpdate();
            plugin.getLogger().info("[BladeProtect] Таблица region_members создана/проверена.");

            return true;
        } catch (Exception e) {
            plugin.getLogger().error("[BladeProtect] Ошибка при создании таблиц: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    // ===== Блоки =====

    public void saveBlock(int x, int y, int z, String world, String blockId, int blockData, String placedBy) {
        if (!available) return;

        String sql = "INSERT OR REPLACE INTO blocks (x, y, z, world, block_id, block_data, placed_by) VALUES (:x, :y, :z, :world, :blockId, :blockData, :placedBy)";

        try (Connection connection = sql2o.open()) {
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
        if (!available) return;

        String sql = "DELETE FROM blocks WHERE x = :x AND y = :y AND z = :z AND world = :world";

        try (Connection connection = sql2o.open()) {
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
        if (!available) return false;

        String sql = "SELECT COUNT(*) FROM blocks WHERE x = :x AND y = :y AND z = :z AND world = :world";

        try (Connection connection = sql2o.open()) {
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
        if (!available) return null;

        String sql = "SELECT placed_by FROM blocks WHERE x = :x AND y = :y AND z = :z AND world = :world";

        try (Connection connection = sql2o.open()) {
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

    // ===== Регионы =====

    public void saveRegion(String regionKey, String owner, int x, int y, int z, String world, int radius) {
        if (!available) return;

        String sql = "INSERT OR REPLACE INTO regions (region_key, owner, x, y, z, world, radius) VALUES (:regionKey, :owner, :x, :y, :z, :world, :radius)";

        try (Connection connection = sql2o.open()) {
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
        if (!available) return;

        try (Connection connection = sql2o.open()) {
            connection.createQuery("DELETE FROM region_members WHERE region_key = :regionKey")
                    .addParameter("regionKey", regionKey)
                    .executeUpdate();

            connection.createQuery("DELETE FROM regions WHERE region_key = :regionKey")
                    .addParameter("regionKey", regionKey)
                    .executeUpdate();
        } catch (Exception e) {
            plugin.getLogger().error("Ошибка при удалении региона: " + e.getMessage());
        }
    }

    public List<Region> loadAllRegions() {
        List<Region> regions = new ArrayList<>();
        if (!available) return regions;

        String sql = "SELECT * FROM regions";

        try (Connection connection = sql2o.open()) {
            List<org.sql2o.data.Row> rows = connection.createQuery(sql).executeAndFetchTable().rows();

            for (org.sql2o.data.Row row : rows) {
                String regionKey = row.getString("region_key");
                String owner = row.getString("owner");
                int x = row.getInteger("x");
                int y = row.getInteger("y");
                int z = row.getInteger("z");
                String world = row.getString("world");
                int radius = row.getInteger("radius");

                List<String> members = loadRegionMembers(regionKey);
                regions.add(new Region(owner, x, y, z, world, radius, members));
            }
        } catch (Exception e) {
            plugin.getLogger().error("Ошибка при загрузке регионов: " + e.getMessage());
        }

        return regions;
    }

    public void saveRegionMembers(String regionKey, List<String> members) {
        if (!available) return;

        try (Connection connection = sql2o.open()) {
            connection.createQuery("DELETE FROM region_members WHERE region_key = :regionKey")
                    .addParameter("regionKey", regionKey)
                    .executeUpdate();

            String insertSql = "INSERT INTO region_members (region_key, member_name) VALUES (:regionKey, :memberName)";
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
        if (!available) return members;

        String sql = "SELECT member_name FROM region_members WHERE region_key = :regionKey";

        try (Connection connection = sql2o.open()) {
            members.addAll(connection.createQuery(sql)
                    .addParameter("regionKey", regionKey)
                    .executeScalarList(String.class));
        } catch (Exception e) {
            plugin.getLogger().error("Ошибка при загрузке участников региона: " + e.getMessage());
        }

        return members;
    }

    // ===== Блоки: доп. методы =====

    public List<BlockInfo> getBlocksInWorld(String world) {
        List<BlockInfo> blocks = new ArrayList<>();
        if (!available) return blocks;

        String sql = "SELECT * FROM blocks WHERE world = :world";

        try (Connection connection = sql2o.open()) {
            List<org.sql2o.data.Row> rows = connection.createQuery(sql)
                    .addParameter("world", world)
                    .executeAndFetchTable().rows();

            for (org.sql2o.data.Row row : rows) {
                blocks.add(new BlockInfo(
                        row.getInteger("x"),
                        row.getInteger("y"),
                        row.getInteger("z"),
                        row.getString("world"),
                        row.getString("block_id"),
                        row.getInteger("block_data"),
                        row.getString("placed_by"),
                        row.getLong("placed_time")
                ));
            }
        } catch (Exception e) {
            plugin.getLogger().error("Ошибка при получении блоков в мире: " + e.getMessage());
        }

        return blocks;
    }

    public List<BlockInfo> getBlocksByPlayer(String playerName) {
        List<BlockInfo> blocks = new ArrayList<>();
        if (!available) return blocks;

        String sql = "SELECT * FROM blocks WHERE placed_by = :placedBy";

        try (Connection connection = sql2o.open()) {
            List<org.sql2o.data.Row> rows = connection.createQuery(sql)
                    .addParameter("placedBy", playerName)
                    .executeAndFetchTable().rows();

            for (org.sql2o.data.Row row : rows) {
                blocks.add(new BlockInfo(
                        row.getInteger("x"),
                        row.getInteger("y"),
                        row.getInteger("z"),
                        row.getString("world"),
                        row.getString("block_id"),
                        row.getInteger("block_data"),
                        row.getString("placed_by"),
                        row.getLong("placed_time")
                ));
            }
        } catch (Exception e) {
            plugin.getLogger().error("Ошибка при получении блоков игрока: " + e.getMessage());
        }

        return blocks;
    }

    public int getBlockCountInWorld(String world) {
        if (!available) return 0;

        String sql = "SELECT COUNT(*) FROM blocks WHERE world = :world";

        try (Connection connection = sql2o.open()) {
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
        if (!available) return 0;

        String sql = "SELECT COUNT(*) FROM blocks WHERE placed_by = :placedBy";

        try (Connection connection = sql2o.open()) {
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
        return available;
    }

    public void closeConnection() {
        // sql2o управляет соединениями сам
    }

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
