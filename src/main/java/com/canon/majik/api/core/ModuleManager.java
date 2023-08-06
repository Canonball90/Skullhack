package com.canon.majik.api.core;

import com.canon.majik.api.utils.Globals;
import com.canon.majik.impl.modules.api.Category;
import com.canon.majik.impl.modules.api.Module;
import com.canon.majik.impl.modules.impl.TestModule;
import com.canon.majik.impl.modules.impl.client.ClickGui;
import com.canon.majik.impl.modules.impl.client.HudEditor;
import com.canon.majik.impl.modules.impl.hud.Watermark;
import net.minecraftforge.common.MinecraftForge;
import org.lwjgl.input.Keyboard;

import java.util.ArrayList;
import java.util.Arrays;

public class ModuleManager implements Globals {

    ArrayList<Module> modules;

    public ModuleManager(){
        (modules = new ArrayList<Module>()).clear();
        MinecraftForge.EVENT_BUS.register(this);
        initModule();
    }

    public void initModule(){
        modules.addAll(Arrays.asList(
                new TestModule(),
                new ClickGui("ClickGui", Keyboard.KEY_RSHIFT, Category.CLIENT),
                new HudEditor("HudEditor", Category.CLIENT),
                new Watermark("Watermark", Category.HUD)
        ));
    }

    public ArrayList<Module> getModules() {
        return modules;
    }

}
