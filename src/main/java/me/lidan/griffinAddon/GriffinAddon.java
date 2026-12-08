package me.lidan.griffinAddon;

import fr.skytasul.glowingentities.GlowingEntities;
import lombok.Getter;
import me.lidan.cavecrawlers.CaveCrawlers;
import me.lidan.cavecrawlers.gui.builder.item.ItemBuilder;
import me.lidan.cavecrawlers.index.IndexCategory;
import me.lidan.cavecrawlers.stats.StatType;
import me.lidan.cavecrawlers.utils.MiniMessageUtils;
import me.lidan.griffinAddon.abilities.DashAbility;
import me.lidan.griffinAddon.abilities.PullAbility;
import me.lidan.griffinAddon.abilities.SpadeAbility;
import me.lidan.griffinAddon.griffin.*;
import me.lidan.griffinAddon.listeners.GriffinListener;
import me.lidan.griffinAddon.loaders.GriffinLoader;
import net.md_5.bungee.api.ChatColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.serialization.ConfigurationSerialization;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import revxrsal.commands.bukkit.BukkitLamp;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

public final class GriffinAddon extends JavaPlugin implements Listener {

    public static final int BUFFER_SIZE = 1024;

    public static final StatType GRIFFIN_LUCK = new StatType("Griffin Luck", "☄", ChatColor.GOLD, 0, ChatColor.RED);
    private static final Logger log = LoggerFactory.getLogger(GriffinAddon.class);
    public static IndexCategory GRIFFIN_INDEX_CATEGORY = null;
    @Getter
    private GlowingEntities glowingEntities;

    public static GriffinAddon getInstance() {
        return GriffinAddon.getPlugin(GriffinAddon.class);
    }

    @Override
    public void onEnable() {
        // Plugin startup logic

        glowingEntities = new GlowingEntities(this);

        saveDefaultResources();
        registerSerializers();
        registerAbilities();
        registerGriffin();
        registerCommands();
        registerIndex();
        registerEvents();

        CaveCrawlers.getAPI().getStatsAPI().register("GRIFFIN_LUCK", GRIFFIN_LUCK);

        getLogger().info("GriffinAddon has been enabled!");
    }

    /**
     * Save default resources
     */
    private void saveDefaultResources() {
        if (getDataFolder().exists()) {
            return;
        }
        getLogger().info("Detected first time setup, saving default resources");
        getConfig().options().copyDefaults(true);
        saveDefaultConfig();
        getDataFolder().mkdir();
        saveResource("COMMON.yml", new File(getDataFolder(), "griffin/COMMON.yml"));
    }

    private void registerAbilities() {
        CaveCrawlers.getAPI().getAbilityAPI().registerAbility("SPADE", new SpadeAbility());
        CaveCrawlers.getAPI().getAbilityAPI().registerAbility("PULL", new PullAbility());
        CaveCrawlers.getAPI().getAbilityAPI().registerAbility("DASH", new DashAbility());
    }

    private void registerEvents() {
        registerEvent(this);
        registerEvent(new GriffinListener());
    }

    private void registerCommands() {
        BukkitLamp.builder(this).build().register(new GriffinCommand());
    }

    private void registerSerializers() {
        ConfigurationSerialization.registerClass(GriffinDrop.class);
        ConfigurationSerialization.registerClass(GriffinDrops.class);
    }

    /**
     * Register event
     *
     * @param listener the listener to register
     */
    public void registerEvent(Listener listener) {
        getServer().getPluginManager().registerEvents(listener, this);
    }

    /**
     * Register griffin
     */
    private void registerGriffin() {
        GriffinLoader.getInstance().load();
    }

    private void registerIndex() {
        try {
            GRIFFIN_INDEX_CATEGORY = IndexCategory.register("GRIFFIN", new IndexCategory("Griffin", ItemBuilder.from(Material.SAND).name(MiniMessageUtils.miniMessage("<gold>Griffin")).asGuiItem(event -> new IndexGriffinCategoryMenu((Player) event.getWhoClicked(), "").open())));
        } catch (Exception | NoSuchMethodError error) {
            log.warn("Failed to register index category: {}", error.getMessage());
        }
    }

    @Override
    public void onDisable() {
        // Plugin shutdown logic
        Bukkit.getScheduler().cancelTasks(this);
        GriffinManager.getInstance().cleanup();
        glowingEntities.disable();
    }

    /**
     * Save a resource to a file path
     * Used to save resources to subdirectories in the plugin folder
     *
     * @param resource the resource
     * @param path     the path as a File object
     */
    public void saveResource(String resource, File path) {
        if (!path.exists()) {
            path.getParentFile().mkdirs();
            try (InputStream in = getResource(resource);
                 FileOutputStream out = new FileOutputStream(path)) {
                if (in == null) {
                    getLogger().warning("Resource not found: " + resource);
                    return;
                }
                byte[] buffer = new byte[BUFFER_SIZE];
                int length;
                while ((length = in.read(buffer)) > 0) {
                    out.write(buffer, 0, length);
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }
}
