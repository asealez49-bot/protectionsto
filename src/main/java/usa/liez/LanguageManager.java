package usa.liez;

import cn.nukkit.plugin.PluginBase;
import cn.nukkit.utils.Config;

public class LanguageManager {
    private final PluginBase plugin;
    private String currentLanguage;

    public LanguageManager(PluginBase plugin) {
        this.plugin = plugin;
        loadLanguage();
    }

    private void loadLanguage() {
        // Получаем язык из основного конфига
        this.currentLanguage = plugin.getConfig().getString("language", "ru");
    }

    public String getMessage(String key) {
        // Получаем сообщение из соответствующей языковой секции
        String messageKey = "messages-" + currentLanguage + "." + key;
        String message = plugin.getConfig().getString(messageKey);
        
        // Если сообщение не найдено, используем русский как fallback
        if (message == null || message.isEmpty()) {
            message = plugin.getConfig().getString("messages-ru." + key, "Message not found: " + key);
        }
        
        return message;
    }

    public String getCurrentLanguage() {
        return currentLanguage;
    }

    public void reloadLanguage() {
        loadLanguage();
    }
} 