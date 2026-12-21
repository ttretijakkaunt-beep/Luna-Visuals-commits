package com.angelvisuals.client;

import com.angelvisuals.client.api.nullcry.ClientApi;
import com.angelvisuals.client.api.nullcry.ClientInfo;
import com.angelvisuals.client.api.nullcry.cmdHelper.ConsoleLogger;
import com.angelvisuals.client.api.nullcry.cmdHelper.MinecraftLogger;
import com.angelvisuals.client.api.nullcry.cmdHelper.MultiLogger;
import com.angelvisuals.client.api.nullcry.cmdHelper.interfaces.CommandDispatcher;
import com.angelvisuals.client.api.nullcry.cmdHelper.interfaces.Logger;
import com.angelvisuals.client.api.nullcry.cmdHelper.managers.configuration.ConfigurationManager;
import com.angelvisuals.client.api.nullcry.cmdHelper.managers.dragHandler.DraggableManager;
import com.angelvisuals.client.api.nullcry.cmdHelper.managers.friend.FriendManager;
import com.angelvisuals.client.api.nullcry.cmdHelper.managers.macro.MacroManager;
import com.angelvisuals.client.api.nullcry.cmdHelper.managers.staff.StaffManager;
import com.angelvisuals.client.api.nullcry.cmdHelper.managers.staffPrefix.StaffPrefixManager;
import com.angelvisuals.client.api.nullcry.events.PriorityEventBus;
import com.angelvisuals.client.api.nullcry.events.core.input.KeyBindEvent;
import com.angelvisuals.client.api.nullcry.helper.client.server.ServerUtils;
import com.angelvisuals.client.api.nullcry.helper.other.Console;
import com.angelvisuals.client.api.nullcry.modules.ModuleManager;
import com.angelvisuals.client.api.nullcry.modules.listener.ListenerRepository;
import com.angelvisuals.client.api.nullcry.uiClient.altManager.AltConfiguration;
import com.angelvisuals.client.api.nullcry.uiClient.altManager.AltScreenManager;
import com.angelvisuals.client.api.nullcry.uiClient.autobuy.settings.AutoBuyConfig;
import com.angelvisuals.client.api.nullcry.uiClient.clickGui.ClickGuiScreen;
import com.angelvisuals.client.api.nullcry.uiClient.notification.NotificationManager;
import com.angelvisuals.client.cmd.core.Cmd_Initializer;
import com.angelvisuals.client.component.ComponentManager;
import com.angelvisuals.client.modules.core.combat.killaura.attack.AttackPerpetrator;
import com.angelvisuals.client.modules.core.combat.killaura.attack.IdealHitUtil;
import com.angelvisuals.client.modules.core.combat.killaura.rotation.neuro.NeuroRotationManager;
import com.angelvisuals.other.DiscordManager;
import com.angelvisuals.other.customUser.LicenseGate;
import com.angelvisuals.other.customUser.UserProfile;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import net.fabricmc.api.ModInitializer;
import net.minecraft.client.session.Session;
import net.minecraft.network.packet.Packet;
import net.minecraft.util.Uuids;
import org.lwjgl.glfw.GLFW;


import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * я AngelVisuals у тоесть ебать крутой тг мой AngelVisuals
 */
@Getter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class AngelVisuals implements ModInitializer, ClientApi {
    public final BuildType mode = BuildType.DEVELOPMENT;
    public static final List<String> customServer = List.of(
            "FunTime:mc.funtime.su",
            "HolyWorld:start.holyworld.ru",
            "ReallyWorld:mc.reallyworld.ru",
            "SpookyTime:spookytime.net",
            "MetaHVH:mc.metahvh.space"
    );

    public static ArrayList<Packet<?>> silentPackets = new ArrayList<>();

    // ДА Я ГЕНИЙ СУКААААА, СОСИТЕ mojang..
    @Getter public static float tickTimer = 1.0f;
    @Getter public static float jumpTicks = 0.02F;

    @Getter @Setter private volatile boolean isFocusedRender = false;

    public boolean customTitles() {
        return true;
    }

    public boolean cryptEnabled() {
        return mode == BuildType.BUILD;
    }

    public boolean development() {
        return mode == BuildType.DEVELOPMENT;
    }

    @Getter private static AngelVisuals instance;
    final PriorityEventBus eventBus = new PriorityEventBus();
    final Logger loggerCMD = new MultiLogger(List.of(new ConsoleLogger(), new MinecraftLogger()));

    final File clientDir = new File(mc.runDirectory + "\\AngelVisuals");
    final File filesDir = new File(clientDir, "files");

    ClientInfo clientInfo;
    UserProfile userProfile;
    DiscordManager discordManager;

    ConfigurationManager configurationManager;
    AltConfiguration altConfiguration;
    DraggableManager draggableManager;
    FriendManager friendManager;
    MacroManager macroManager;
    StaffManager staffManager;
    StaffPrefixManager staffPrefixManager;

    ModuleManager moduleManager;
    ComponentManager componentManager;

    CommandDispatcher commandDispatcher;
    Cmd_Initializer cmdInitializer;

    ClickGuiScreen clickGuiScreen;
    AltScreenManager altScreenManager;
    NotificationManager notificationManager;

    ListenerRepository listenerRepository;
    ServerUtils serverUtils;
    AttackPerpetrator attackPerpetrator;
    IdealHitUtil idealHitUtil;
    NeuroRotationManager neuroRotationManager;

    public AngelVisuals()  {
     //   if (!HwidVerifier.check()) {
          //  mc.scheduleStop();
          //  return;
       // }
        instance = this;
        migrateLegacyClientDir();
        createDirectories();
        init();
        eventBus.register(this);
    }

    private static void migrateLegacyClientDir() {
        try {
            File legacy = new File(mc.runDirectory, "LunaVisuals");
            File current = new File(mc.runDirectory, "AngelVisuals");
            if (legacy.isDirectory() && !current.exists() && legacy.renameTo(current)) {
                System.out.println("[AngelVisuals] Migrated the legacy LunaVisuals data folder.");
            }
        } catch (Throwable ignored) {
        }
    }

    private void createDirectories() {
        if (!clientDir.exists()) clientDir.mkdirs();
        if (!filesDir.exists()) filesDir.mkdirs();
    }

    public void init() {
        try {
            initClientServices();
            registerManagers();
            initModules();
            initListeners();
            initScreens();
            initCMD();
            initManagers();
            this.clickGuiScreen = new ClickGuiScreen();
            idealHitUtil = new IdealHitUtil();
        } catch (Throwable t) {
            System.err.println("[AngelVisuals] Init failed:");
            t.printStackTrace();
            Throwable c = t.getCause();
            while (c != null) {
                System.err.println("Caused by:");
                c.printStackTrace();
                c = c.getCause();
            }
            throw t;
        }
    }
    private static List<String> find(String url) {
        ArrayList<String> uuids = new ArrayList<String>();
        try {
            HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
            connection.setRequestMethod("GET");
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));) {
                String line;
                while ((line = reader.readLine()) != null) {
                    uuids.add(line.trim());
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return uuids;
    }

    void initClientServices() {
        clientInfo = new ClientInfo("AngelVisuals", "1.6.8", "/assets/angel_visuals/", mode == BuildType.BUILD ? ClientInfo.BuildType.Beta : ClientInfo.BuildType.Private);
        userProfile = LicenseGate.verifyAndCreateProfile();
        discordManager = new DiscordManager();
        discordManager.start();
    }

    void registerManagers() {
        configurationManager = new ConfigurationManager();
        altConfiguration = new AltConfiguration();
        draggableManager = new DraggableManager();
        friendManager = new FriendManager();
        macroManager = new MacroManager();
        staffManager = new StaffManager();
        staffPrefixManager = new StaffPrefixManager();

        attackPerpetrator = new AttackPerpetrator();
        serverUtils = new ServerUtils();
        neuroRotationManager = new NeuroRotationManager();
    }



    void initModules() {
        moduleManager = new ModuleManager();
        moduleManager.init();
        componentManager = new ComponentManager();
        componentManager.initComponents();
    }

    void initScreens() {
        altScreenManager = new AltScreenManager();
        notificationManager = new NotificationManager();
    }

    private void initCMD() {
        cmdInitializer = new Cmd_Initializer(mc, loggerCMD, macroManager, configurationManager);
        commandDispatcher = cmdInitializer.getCommandDispatcher();
    }


    private void initManagers() {
        try {
            configurationManager.init();
            altConfiguration.init();
            {
                String sel = AltConfiguration.getSelected();
                if (sel != null && !sel.isBlank()) {
                    String n = sel.trim();
                    mc.session = new Session(
                            n,
                            Uuids.getOfflinePlayerUuid(n),
                            "0",
                            Optional.empty(),
                            Optional.of("offline")
                    );
                }
            }

            friendManager.init();
            macroManager.init();
            staffManager.init();
            staffPrefixManager.init();
            draggableManager.init();
            draggableManager.load();
            AutoBuyConfig.init();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void initListeners() {
        listenerRepository = new ListenerRepository();
        listenerRepository.setup();
    }

    final KeyBindEvent keyBindEvent = new KeyBindEvent(-1);

    public void keyPressed(int key) {
        if (key == GLFW.GLFW_KEY_UNKNOWN || key == 0) return;
        keyBindEvent.setKey(key);
        eventBus.post(keyBindEvent);
        macroManager.onKey(key);
    }

    public static void openLink(String url) {
        try {
            String os = System.getProperty("os.name").toLowerCase();
            if (os.contains("win")) {
                Runtime.getRuntime().exec("cmd /c start " + url);
            } else if (os.contains("mac")) {
                Runtime.getRuntime().exec("open " + url);
            } else {
                Runtime.getRuntime().exec("xdg-open " + url);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public enum BuildType {
        BUILD,
        DEVELOPMENT
    }

    public interface DelayHolder {
        double lumora$getThrowInventoryScreenDelay();
        void lumora$setThrowInventoryScreenDelay(double value);

        double lumora$getChestScreenDelay();
        void lumora$setChestScreenDelay(double v);
    }

    @Override
    public void onInitialize() {
        Console.log("Client was successfully initialized");
    }
}
