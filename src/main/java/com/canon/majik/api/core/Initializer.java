package com.canon.majik.api.core;

import com.canon.majik.api.event.eventBus.EventBus;
import com.canon.majik.api.hook.Hooker;
import com.canon.majik.api.hook.TitleHook;
import com.canon.majik.api.utils.Globals;
import com.canon.majik.api.utils.turok.render.font.TurokFont;
import net.minecraftforge.fml.common.ProgressManager;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import org.apache.logging.log4j.Logger;

import java.awt.*;
import java.util.Arrays;
import java.util.List;

public class Initializer implements Globals {

    public static Logger logger;
    public static ModuleManager moduleManager;
    public static ForgeManager forgeManager;
    public static EventBus eventBus;
    public static CommandManager commandManager;
    private List<Hooker> hooks;
    ProgressManager progressManager = new ProgressManager();

    public static TurokFont CFont = new TurokFont(new Font("Verdana", 0, 16), true, true);

    public void preInit(FMLPreInitializationEvent event){
        logger = event.getModLog();
    }

    public void init(){
        logger.info("Init");
        moduleManager = new ModuleManager();
        progressManager.push("Init ModuleManager", 1);
        forgeManager = new ForgeManager();
        progressManager.push("Init ForgeManager", 2);
        eventBus = new EventBus();
        progressManager.push("Init EventBus", 3);
        commandManager = new CommandManager();
        progressManager.push("CommandManager EventBus", 4);
    }

    public void postInit(){
        hooks = Arrays.asList(
                new TitleHook()
        );
        hooks.forEach(Hooker::init);
    }

}
